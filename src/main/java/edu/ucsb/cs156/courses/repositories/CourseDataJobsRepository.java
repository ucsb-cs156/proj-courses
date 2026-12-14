package edu.ucsb.cs156.courses.repositories;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Queries the job library's existing table without adding another entity or schema migration. */
@Repository
@RequiredArgsConstructor
public class CourseDataJobsRepository {
  private final NamedParameterJdbcTemplate jdbc;

  /** Which of these job names belong to a job that has not finished? */
  public List<String> findActiveJobNames(Collection<String> jobNames) {
    return jdbc.queryForList(
        "select job_name from jobs where job_name in (:names)"
            + " and status in ('queued', 'running', 'cancelling')",
        Map.of("names", jobNames),
        String.class);
  }

  public void failQueuedSubmission(String name) {
    jdbc.update(
        "update jobs set status = 'error' where job_name = :name and status = 'queued'",
        Map.of("name", name));
  }
}
