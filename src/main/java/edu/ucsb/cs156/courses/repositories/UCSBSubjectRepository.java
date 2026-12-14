package edu.ucsb.cs156.courses.repositories;

import edu.ucsb.cs156.courses.entities.UCSBSubject;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface UCSBSubjectRepository extends CrudRepository<UCSBSubject, String> {
  /**
   * Lock the rows of the given subjects until the current transaction ends. The rows are locked in
   * order, so that two requests for overlapping subjects wait for each other instead of
   * deadlocking.
   *
   * <p>Explicit FOR UPDATE works with PostgreSQL and the development H2 database, even when
   * development uses PostgreSQLDialect (whose generated FOR NO KEY UPDATE is unsupported by H2).
   *
   * @return the subject codes that exist
   */
  @Query(
      value =
          "select subject_code from ucsb_subjects where subject_code in (:subjects)"
              + " order by subject_code for update",
      nativeQuery = true)
  List<String> lockSubjects(@Param("subjects") Collection<String> subjects);
}
