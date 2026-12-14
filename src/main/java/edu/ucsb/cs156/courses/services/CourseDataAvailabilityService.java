package edu.ucsb.cs156.courses.services;

import edu.ucsb.cs156.courses.models.Quarter;
import edu.ucsb.cs156.courses.repositories.UCSBSubjectRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class CourseDataAvailabilityService {
  private final UCSBSubjectRepository subjects;
  private final UpdateService updates;
  private final UCSBAPIQuarterService quarterService;
  private final CourseDataLoadService loader;

  /**
   * Check whether the course data for a search has been loaded, and start loading what is missing.
   * Missing metadata, not empty search results, triggers a load.
   *
   * @param start first quarter in yyyyq format
   * @param end last quarter in yyyyq format; quarters the app does not offer are ignored
   * @param subject a subject code, or null for a search of all subjects
   * @return warnings to show the user; empty if all of the data has been loaded
   */
  public List<String> warnings(String start, String end, String subject) throws Exception {
    List<Quarter> searchedQuarters = searchedQuarters(start, end);
    List<String> searchedSubjects = searchedSubjects(subject);
    Map<String, Set<String>> loaded = updates.getLoadedSubjects(start, end);

    List<Quarter> loading = new ArrayList<>();
    List<Quarter> failed = new ArrayList<>();
    for (Quarter quarter : searchedQuarters) {
      String yyyyq = quarter.getYYYYQ();
      Set<String> loadedSubjects = loaded.getOrDefault(yyyyq, Set.of());
      List<String> missing =
          searchedSubjects.stream().filter(s -> !loadedSubjects.contains(s)).toList();
      if (missing.isEmpty()) {
        continue;
      }
      try {
        loader.load(missing, yyyyq);
        loading.add(quarter);
      } catch (Exception e) {
        log.error("Unable to schedule missing course data for {} {}", missing, yyyyq, e);
        failed.add(quarter);
      }
    }

    String subjectDescription = subject == null ? "some subjects" : searchedSubjects.get(0);
    List<String> warnings = new ArrayList<>();
    if (!loading.isEmpty()) {
      warnings.add(
          describe(subjectDescription, loading)
              + " has not been loaded. A background update is scheduled or already running. Please check back in 5 minutes.");
    }
    if (!failed.isEmpty()) {
      warnings.add(
          describe(subjectDescription, failed)
              + " could not be loaded or scheduled. Please try searching again later.");
    }
    return warnings;
  }

  private List<String> searchedSubjects(String subject) {
    if (subject != null) {
      return List.of(subject.strip().toUpperCase(Locale.ROOT));
    }
    List<String> codes = new ArrayList<>();
    subjects.findAll().forEach(s -> codes.add(s.getSubjectCode()));
    if (codes.isEmpty()) {
      throw new IllegalStateException("Subject catalog is unavailable");
    }
    return codes;
  }

  // Anyone can send these parameters, so only start jobs for quarters that the app offers.
  private List<Quarter> searchedQuarters(String start, String end) throws Exception {
    int first = Quarter.yyyyqToInt(start);
    int last = Quarter.yyyyqToInt(end);
    return Quarter.quarterList(quarterService.getStartQtrYYYYQ(), quarterService.getEndQtrYYYYQ())
        .stream()
        .filter(q -> q.getValue() >= first && q.getValue() <= last)
        .toList();
  }

  // Uses the same form as the quarter dropdowns, e.g. "quarters S22, M22"
  private static String describe(String subjectDescription, List<Quarter> quarters) {
    return "Course data for "
        + subjectDescription
        + (quarters.size() == 1 ? " in quarter " : " in quarters ")
        + quarters.stream().map(Quarter::toString).collect(Collectors.joining(", "));
  }
}
