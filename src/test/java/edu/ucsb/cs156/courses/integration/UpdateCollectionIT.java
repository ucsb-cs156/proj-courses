package edu.ucsb.cs156.courses.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

import de.flapdoodle.embed.mongo.spring.autoconfigure.EmbeddedMongoAutoConfiguration;
import edu.ucsb.cs156.courses.collections.UpdateCollection;
import edu.ucsb.cs156.courses.documents.Update;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * Runs the aggregation in UpdateCollection on a real MongoDB; a mock could not show that it works.
 *
 * <p>The embedded MongoDB has to be asked for here, because the app only starts it in development.
 * The test also sticks to quarters that do not exist, and deletes only those.
 */
@DataMongoTest
@ActiveProfiles("integration")
@ImportAutoConfiguration(EmbeddedMongoAutoConfiguration.class)
public class UpdateCollectionIT {

  @Autowired UpdateCollection updateCollection;

  @Autowired MongoTemplate mongoTemplate;

  @AfterEach
  void deleteTestUpdates() {
    mongoTemplate.remove(
        query(where("quarter").in("99991", "99992", "99993", "99994")), Update.class);
  }

  Update update(String subjectArea, String quarter) {
    return Update.builder().subjectArea(subjectArea).quarter(quarter).build();
  }

  @Test
  void findLoadedSubjectsAndQuarters_returns_each_pair_in_the_range_once() {
    for (String quarter : List.of("99991", "99992", "99993", "99994")) {
      updateCollection.save(update("MATH", quarter));
    }
    updateCollection.save(update("MATH", "99992"));
    updateCollection.save(update("CMPSC", "99992"));

    List<Update> pairs =
        updateCollection.findLoadedSubjectsAndQuarters("99992", "99993").stream()
            .sorted(Comparator.comparing(Update::getQuarter).thenComparing(Update::getSubjectArea))
            .toList();

    assertEquals(
        List.of(update("CMPSC", "99992"), update("MATH", "99992"), update("MATH", "99993")), pairs);
  }
}
