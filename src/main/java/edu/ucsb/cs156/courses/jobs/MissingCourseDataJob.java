package edu.ucsb.cs156.courses.jobs;

import edu.ucsb.cs156.jobs.services.JobContext;
import edu.ucsb.cs156.jobs.services.JobContextConsumer;

/** A stable name lets concurrent searches recognize the same subject/quarter load. */
public record MissingCourseDataJob(String jobName, JobContextConsumer delegate)
    implements JobContextConsumer {

  /** The name of a job that loads one subject for a quarter. */
  public static String nameForSubject(String subject, String quarter) {
    return "Load missing course data: " + subject + " " + quarter;
  }

  /** The name of a job that loads every missing subject for a quarter. */
  public static String nameForAllSubjects(String quarter) {
    return nameForSubject("all subjects", quarter);
  }

  @Override
  public String getJobName() {
    return jobName;
  }

  @Override
  public void accept(JobContext context) throws Exception {
    delegate.accept(context);
  }
}
