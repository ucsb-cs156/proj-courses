package edu.ucsb.cs156.courses.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import edu.ucsb.cs156.courses.entities.UCSBSubject;
import edu.ucsb.cs156.courses.repositories.UCSBSubjectRepository;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CourseDataAvailabilityServiceTests {
  UCSBSubjectRepository subjects = mock(UCSBSubjectRepository.class);
  UpdateService updates = mock(UpdateService.class);
  UCSBAPIQuarterService quarterService = mock(UCSBAPIQuarterService.class);
  CourseDataLoadService loader = mock(CourseDataLoadService.class);
  CourseDataAvailabilityService service =
      new CourseDataAvailabilityService(subjects, updates, quarterService, loader);

  static final String SCHEDULED =
      " has not been loaded. A background update is scheduled or already running. Please check back in 5 minutes.";
  static final String FAILED =
      " could not be loaded or scheduled. Please try searching again later.";

  @BeforeEach
  void setUp() throws Exception {
    when(quarterService.getStartQtrYYYYQ()).thenReturn("20221");
    when(quarterService.getEndQtrYYYYQ()).thenReturn("20232");
  }

  void catalog(String... codes) {
    when(subjects.findAll())
        .thenReturn(
            List.of(codes).stream()
                .map(code -> UCSBSubject.builder().subjectCode(code).build())
                .toList());
  }

  @Test
  void subjectSearchChecksEveryQuarterAndNormalizesSubject() throws Exception {
    when(updates.getLoadedSubjects("20224", "20231"))
        .thenReturn(Map.of("20224", Set.of("MATH"), "20231", Set.of("CMPSC")));
    assertEquals(
        List.of("Course data for MATH in quarter W23" + SCHEDULED),
        service.warnings("20224", "20231", " math "));
    verify(loader).load(List.of("MATH"), "20231");
    verifyNoMoreInteractions(loader);
    verifyNoInteractions(subjects);
  }

  @Test
  void crossSubjectSearchLoadsAllMissingSubjectsOfAQuarterTogether() throws Exception {
    catalog("MATH", "CMPSC", "ANTH");
    when(updates.getLoadedSubjects("20222", "20224"))
        .thenReturn(
            Map.of("20222", Set.of("CMPSC"), "20223", Set.of("MATH", "CMPSC", "ANTH", "OLD")));
    assertEquals(
        List.of("Course data for some subjects in quarters S22, F22" + SCHEDULED),
        service.warnings("20222", "20224", null));
    verify(loader).load(List.of("MATH", "ANTH"), "20222");
    verify(loader).load(List.of("MATH", "CMPSC", "ANTH"), "20224");
    verifyNoMoreInteractions(loader);
  }

  @Test
  void submissionFailureWarnsHonestlyAndOtherMissingQuartersStillSchedule() throws Exception {
    doThrow(new IllegalStateException("rejected")).when(loader).load(List.of("MATH"), "20222");
    assertEquals(
        List.of(
            "Course data for MATH in quarter M22" + SCHEDULED,
            "Course data for MATH in quarter S22" + FAILED),
        service.warnings("20222", "20223", "MATH"));
  }

  @Test
  void loadedDataNeedsNoWarning() throws Exception {
    when(updates.getLoadedSubjects("20222", "20222")).thenReturn(Map.of("20222", Set.of("MATH")));
    assertEquals(List.of(), service.warnings("20222", "20222", "MATH"));
    verifyNoInteractions(loader);
  }

  @Test
  void onlyQuartersTheAppOffersAreLoaded() throws Exception {
    assertEquals(
        List.of("Course data for MATH in quarters W22, S22" + SCHEDULED),
        service.warnings("20001", "20222", "MATH"));
    verify(loader).load(List.of("MATH"), "20221");
    verify(loader).load(List.of("MATH"), "20222");

    assertEquals(
        List.of("Course data for MATH in quarters W23, S23" + SCHEDULED),
        service.warnings("20231", "99994", "MATH"));
    verify(loader).load(List.of("MATH"), "20231");
    verify(loader).load(List.of("MATH"), "20232");
    verifyNoMoreInteractions(loader);
  }

  @Test
  void aQuarterThatIsNotValidIsRejected() {
    assertThrows(IllegalArgumentException.class, () -> service.warnings("20225", "20231", "MATH"));
    assertThrows(
        IllegalArgumentException.class, () -> service.warnings("20221", "garbage", "MATH"));
    verifyNoInteractions(loader, updates);
  }

  @Test
  void missingSubjectCatalogCannotBeTreatedAsCompleteCoverage() {
    catalog();
    assertThrows(IllegalStateException.class, () -> service.warnings("20222", "20222", null));
    verifyNoInteractions(loader);
  }
}
