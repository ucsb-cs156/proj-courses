package edu.ucsb.cs156.courses.collections;

import edu.ucsb.cs156.courses.documents.Update;
import java.util.List;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.Aggregation;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UpdateCollection extends PagingAndSortingRepository<Update, ObjectId> {
  Update save(Update update);

  Page<Update> findBySubjectAreaAndQuarter(String subjectArea, String quarter, Pageable pageable);

  Page<Update> findByQuarter(String quarter, Pageable pageable);

  Page<Update> findBySubjectArea(String subjectArea, Pageable pageable);

  Page<Update> findAll(Pageable pageable);

  /**
   * Find every subject area and quarter that has been loaded at least once, in one query.
   *
   * @param startQuarter first quarter in yyyyq format
   * @param endQuarter last quarter in yyyyq format
   * @return one Update for each pair, with only subjectArea and quarter filled in
   */
  @Aggregation(
      pipeline = {
        "{ $match: { quarter: { $gte: ?0, $lte: ?1 } } }",
        "{ $group: { _id: { subjectArea: '$subjectArea', quarter: '$quarter' } } }",
        "{ $project: { _id: 0, subjectArea: '$_id.subjectArea', quarter: '$_id.quarter' } }"
      })
  List<Update> findLoadedSubjectsAndQuarters(String startQuarter, String endQuarter);
}
