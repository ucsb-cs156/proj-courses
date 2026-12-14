package edu.ucsb.cs156.courses.services;

import edu.ucsb.cs156.courses.jobs.MissingCourseDataJob;
import edu.ucsb.cs156.courses.jobs.UpdateCourseDataJobFactory;
import edu.ucsb.cs156.courses.repositories.CourseDataJobsRepository;
import edu.ucsb.cs156.courses.repositories.UCSBSubjectRepository;
import edu.ucsb.cs156.jobs.services.JobService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CourseDataLoadService {
  private final UCSBSubjectRepository subjects;
  private final UpdateService updates;
  private final CourseDataJobsRepository jobs;
  private final UpdateCourseDataJobFactory factory;
  private final JobService jobService;

  /**
   * Start one background job that loads the given subjects for a quarter. Subjects that were loaded
   * in the meantime, or that another of these jobs is already loading, are left out; if none
   * remain, no job is started.
   *
   * <p>One job per quarter, not per subject: a search without a subject can be missing every
   * subject in every quarter, and the job queue (app.jobs.queue-capacity) is shared with the
   * home-page searches, which fail when it is full.
   *
   * <p>Locking the subject rows serializes the short check/submit step across app instances.
   * JobService commits its queued row in a separate transaction before returning. READ_COMMITTED
   * ensures the next lock holder sees that job. No course retrieval happens in this transaction.
   * Terminal jobs do not suppress retries, and an old update still counts as loaded data.
   */
  @Transactional(isolation = Isolation.READ_COMMITTED, noRollbackFor = Exception.class)
  public void load(List<String> requestedSubjects, String quarter) {
    List<String> knownSubjects = subjects.lockSubjects(requestedSubjects);
    if (knownSubjects.isEmpty()) {
      throw new IllegalArgumentException("Unknown subject");
    }

    String allSubjectsName = MissingCourseDataJob.nameForAllSubjects(quarter);
    List<String> names = new ArrayList<>(List.of(allSubjectsName));
    knownSubjects.forEach(s -> names.add(MissingCourseDataJob.nameForSubject(s, quarter)));
    List<String> activeNames = jobs.findActiveJobNames(names);
    if (activeNames.contains(allSubjectsName)) {
      return;
    }

    Set<String> loaded =
        updates.getLoadedSubjects(quarter, quarter).getOrDefault(quarter, Set.of());
    List<String> missing =
        knownSubjects.stream()
            .filter(s -> !loaded.contains(s))
            .filter(s -> !activeNames.contains(MissingCourseDataJob.nameForSubject(s, quarter)))
            .toList();
    if (missing.isEmpty()) {
      return;
    }

    String name =
        missing.size() == 1
            ? MissingCourseDataJob.nameForSubject(missing.get(0), quarter)
            : allSubjectsName;
    submit(
        new MissingCourseDataJob(
            name, factory.createForSubjectsAndQuarter(missing, quarter, true)));
  }

  private void submit(MissingCourseDataJob job) {
    var originalContext = SecurityContextHolder.getContext();
    try {
      // Shared cache fills are system jobs; user attribution must not require an OAuth lookup.
      SecurityContextHolder.setContext(SecurityContextHolder.createEmptyContext());
      jobService.runAsJob(job);
    } catch (RuntimeException e) {
      // The library commits the queued row before dispatching to its executor. If dispatch
      // fails, do not leave a queued row that would suppress every future retry.
      jobs.failQueuedSubmission(job.getJobName());
      throw e;
    } finally {
      SecurityContextHolder.setContext(originalContext);
    }
  }
}
