package edu.ucsb.cs156.courses.services;

import edu.ucsb.cs156.courses.collections.UpdateCollection;
import edu.ucsb.cs156.courses.documents.Update;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.stereotype.Service;

@Service("UpdateService")
@ConfigurationProperties
public class UpdateService {
  /**
   * Get the last update for a given subject area and quarter
   *
   * @param updateCollection
   * @param subjectArea
   * @param quarterYYYYQ
   * @return the last update
   * @throws Exception
   */
  @Autowired private UpdateCollection updateCollection;

  public Optional<LocalDateTime> getLastUpdate(String subjectArea, String quarterYYYYQ)
      throws Exception {

    PageRequest pageRequest_0_1_DESC_lastUpdate =
        PageRequest.of(0, 1, Direction.DESC, "lastUpdate");

    Page<Update> updatePage =
        updateCollection.findBySubjectAreaAndQuarter(
            subjectArea, quarterYYYYQ, pageRequest_0_1_DESC_lastUpdate);
    if (updatePage.getTotalElements() == 0) {
      return Optional.empty();
    }
    Update update = updatePage.getContent().get(0);
    return Optional.of(update.getLastUpdate());
  }

  /**
   * Find the subject areas that have been loaded at least once, for each quarter in a range.
   *
   * @param startQuarterYYYYQ first quarter in the range
   * @param endQuarterYYYYQ last quarter in the range
   * @return a map from quarter to subject areas; a quarter with nothing loaded is not in the map
   */
  public Map<String, Set<String>> getLoadedSubjects(
      String startQuarterYYYYQ, String endQuarterYYYYQ) {
    return updateCollection
        .findLoadedSubjectsAndQuarters(startQuarterYYYYQ, endQuarterYYYYQ)
        .stream()
        .collect(
            Collectors.groupingBy(
                Update::getQuarter,
                Collectors.mapping(Update::getSubjectArea, Collectors.toSet())));
  }
}
