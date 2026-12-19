package edu.ucsb.cs156.courses.controllers;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.opencsv.bean.StatefulBeanToCsv;
import com.opencsv.exceptions.CsvDataTypeMismatchException;
import edu.ucsb.cs156.courses.entities.EnrollmentDataPoint;
import edu.ucsb.cs156.courses.models.EnrollmentCSV;
import edu.ucsb.cs156.courses.repositories.EnrollmentDataPointRepository;
import edu.ucsb.cs156.courses.services.EnrollmentCSVService;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

public class EnrollmentControllerTests {

  @Mock private EnrollmentDataPointRepository enrollmentDataPointRepository;

  @Mock private EnrollmentCSVService enrollmentCSVService;

  @Mock private StatefulBeanToCsv<EnrollmentCSV> mockWriter;

  @InjectMocks private EnrollmentController enrollmentController;

  @BeforeEach
  public void setUp() {
    MockitoAnnotations.openMocks(this);
  }

  @Test
  public void testCsvForQuarter_success() throws Exception {
    String yyyyq = "20252";

    EnrollmentDataPoint dataPoint =
        EnrollmentDataPoint.builder()
            .id(1L)
            .yyyyq(yyyyq)
            .courseId("CMPSC 156")
            .section("0100")
            .enrollCd("12345")
            .enrollment(96)
            .dateCreated(LocalDateTime.parse("2022-03-05T15:50:10"))
            .build();

    when(enrollmentDataPointRepository.findByYyyyq(yyyyq)).thenReturn(List.of(dataPoint));
    when(enrollmentCSVService.getStatefulBeanToCSV(any())).thenReturn(mockWriter);

    ResponseEntity<StreamingResponseBody> response = enrollmentController.csvForQuarter(yyyyq);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals("text/csv;charset=UTF-8", response.getHeaders().getContentType().toString());

    String expectedFilename = "attachment;filename=enrollment_" + yyyyq + ".csv";
    assertEquals(
        expectedFilename, response.getHeaders().get(HttpHeaders.CONTENT_DISPOSITION).get(0));

    StreamingResponseBody body = response.getBody();
    assertNotNull(body);

    // Execute stream
    OutputStream outputStream = new ByteArrayOutputStream();
    body.writeTo(outputStream);

    verify(mockWriter, atLeastOnce()).write(any(List.class));
  }

  @Test
  public void testCsvForQuarter_emptyResults() throws Exception {
    String yyyyq = "20252";

    when(enrollmentDataPointRepository.findByYyyyq(yyyyq)).thenReturn(List.of());
    when(enrollmentCSVService.getStatefulBeanToCSV(any())).thenReturn(mockWriter);

    ResponseEntity<StreamingResponseBody> response = enrollmentController.csvForQuarter(yyyyq);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());

    OutputStream outputStream = new ByteArrayOutputStream();
    response.getBody().writeTo(outputStream);

    verify(mockWriter, atLeastOnce()).write(any(List.class));
  }

  @Test
  public void testCsvForQuarter_writerThrowsException() throws Exception {
    String yyyyq = "20252";

    EnrollmentDataPoint dataPoint =
        EnrollmentDataPoint.builder()
            .id(1L)
            .yyyyq(yyyyq)
            .courseId("CMPSC 156")
            .section("0100")
            .enrollCd("12345")
            .enrollment(96)
            .dateCreated(LocalDateTime.now())
            .build();

    when(enrollmentDataPointRepository.findByYyyyq(yyyyq)).thenReturn(List.of(dataPoint));

    // Mock CSV service to throw exception when writer writes
    doThrow(new RuntimeException("CSV write failed")).when(mockWriter).write(any(List.class));
    when(enrollmentCSVService.getStatefulBeanToCSV(any())).thenReturn(mockWriter);

    StreamingResponseBody body = enrollmentController.csvForQuarter(yyyyq).getBody();
    assertNotNull(body);

    // When writing, RuntimeException will propagate
    assertThrows(RuntimeException.class, () -> body.writeTo(new ByteArrayOutputStream()));

    verify(mockWriter, atLeastOnce()).write(any(List.class));
  }

  @Test
  public void testCsvForQuarter_csvExceptionsThrown() throws Exception {
    String yyyyq = "20252";

    EnrollmentDataPoint dataPoint =
        EnrollmentDataPoint.builder()
            .id(1L)
            .yyyyq(yyyyq)
            .courseId("CMPSC 156")
            .section("0100")
            .enrollCd("12345")
            .enrollment(96)
            .dateCreated(LocalDateTime.now())
            .build();

    when(enrollmentDataPointRepository.findByYyyyq(yyyyq)).thenReturn(List.of(dataPoint));

    // Mock CSV writer to throw CsvDataTypeMismatchException
    doThrow(new CsvDataTypeMismatchException("bad data")).when(mockWriter).write(any(List.class));

    when(enrollmentCSVService.getStatefulBeanToCSV(any())).thenReturn(mockWriter);

    StreamingResponseBody body = enrollmentController.csvForQuarter(yyyyq).getBody();

    IOException ex =
        assertThrows(IOException.class, () -> body.writeTo(new ByteArrayOutputStream()));
    assertTrue(ex.getMessage().contains("Error writing CSV file"));
  }

  @Test
  public void testCsvForQuarter_mappingProducesNonNullValues() throws Exception {
    String yyyyq = "20252";

    EnrollmentDataPoint dp =
        EnrollmentDataPoint.builder()
            .id(1L)
            .yyyyq(yyyyq)
            .courseId("CMPSC 156")
            .section("0100")
            .enrollCd("12345")
            .enrollment(42)
            .dateCreated(LocalDateTime.now())
            .build();

    when(enrollmentDataPointRepository.findByYyyyq(yyyyq)).thenReturn(List.of(dp));
    when(enrollmentCSVService.getStatefulBeanToCSV(any())).thenReturn(mockWriter);

    // Run controller
    StreamingResponseBody body = enrollmentController.csvForQuarter(yyyyq).getBody();
    body.writeTo(new ByteArrayOutputStream());

    // Capture list passed to writer
    ArgumentCaptor<List<EnrollmentCSV>> captor = ArgumentCaptor.forClass(List.class);
    verify(mockWriter).write(captor.capture());

    List<EnrollmentCSV> rows = captor.getValue();

    assertEquals(1, rows.size());
    assertNotNull(rows.get(0), "CSV row must not be null"); // <-- kills null return mutation
    assertEquals("CMPSC 156", rows.get(0).getCourseId());
    assertEquals("0100", rows.get(0).getSection());
    assertEquals("12345", rows.get(0).getEnrollCd());
  }

  private static EnrollmentDataPoint makeDataPoint(
      Long id, String courseId, String section, String dateCreated) {
    return EnrollmentDataPoint.builder()
        .id(id)
        .yyyyq("20261")
        .courseId(courseId)
        .section(section)
        .dateCreated(dateCreated == null ? null : LocalDateTime.parse(dateCreated))
        .build();
  }

  @Test
  public void testCsvForQuarter_sorted_by_course_id_then_section_then_date() throws Exception {
    String day1 = "2025-11-10T20:38:48";
    String day2 = "2025-11-11T20:38:48";
    // The ids are in the order that the rows should have in the file
    List<EnrollmentDataPoint> unsorted =
        List.of(
            makeDataPoint(9L, "WRIT      2  -10", "1000", day1),
            makeDataPoint(5L, "CMPSC   130A -1", "0100", null),
            makeDataPoint(4L, "CMPSC   130A -1", "0100", day2),
            makeDataPoint(7L, "CMPSC   130A -1", "0101", day2),
            makeDataPoint(2L, "CMPSC    16  -1", "0100", day2),
            makeDataPoint(8L, "WRIT      2  -2", "0200", day2),
            makeDataPoint(6L, "CMPSC   130A -1", "0101", day1),
            makeDataPoint(3L, "CMPSC   130A -1", "0100", day1),
            makeDataPoint(1L, "ANTH      2  -1", "0100", day2));

    when(enrollmentDataPointRepository.findByYyyyq("20261")).thenReturn(unsorted);
    when(enrollmentCSVService.getStatefulBeanToCSV(any())).thenReturn(mockWriter);

    enrollmentController.csvForQuarter("20261").getBody().writeTo(new ByteArrayOutputStream());

    ArgumentCaptor<List<EnrollmentCSV>> captor = ArgumentCaptor.forClass(List.class);
    verify(mockWriter).write(captor.capture());
    assertEquals(
        List.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L),
        captor.getValue().stream().map(EnrollmentCSV::getId).toList());
  }
}
