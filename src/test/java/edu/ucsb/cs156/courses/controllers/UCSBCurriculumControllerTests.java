package edu.ucsb.cs156.courses.controllers;

import static org.hamcrest.Matchers.contains;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.ucsb.cs156.courses.ControllerTestCase;
import edu.ucsb.cs156.courses.documents.Course;
import edu.ucsb.cs156.courses.documents.CoursePage;
import edu.ucsb.cs156.courses.documents.CoursePageFixtures;
import edu.ucsb.cs156.courses.documents.Primary;
import edu.ucsb.cs156.courses.documents.Section;
import edu.ucsb.cs156.courses.repositories.UserRepository;
import edu.ucsb.cs156.courses.services.UCSBCurriculumService;
import edu.ucsb.cs156.courses.services.UpdateCoursesService;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(value = UCSBCurriculumController.class)
public class UCSBCurriculumControllerTests extends ControllerTestCase {

  @MockBean UserRepository userRepository;

  @Autowired private MockMvc mockMvc;

  @MockBean private UCSBCurriculumService ucsbCurriculumService;

  @MockBean private UpdateCoursesService updateCoursesService;

  @Test
  public void test_search() throws Exception {

    String expectedResult = "{expectedJSONResult}";
    String urlTemplate = "/api/public/basicsearch?qtr=%s&dept=%s&level=%s";
    String url = String.format(urlTemplate, "20204", "CMPSC", "L");
    when(ucsbCurriculumService.getJSON(any(String.class), any(String.class), any(String.class)))
        .thenReturn(expectedResult);

    MvcResult response =
        mockMvc
            .perform(get(url).contentType("application/json"))
            .andExpect(status().isOk())
            .andReturn();
    String responseString = response.getResponse().getContentAsString();

    assertEquals(expectedResult, responseString);
  }

  // Tests for the final exam information controller
  @Test
  public void test_finalsInfo() throws Exception {
    String expectedResult = "{expectedJSONResult}";
    String urlTemplate = "/api/public/finalsInfo?quarterYYYYQ=%s&enrollCd=%s";
    String url = String.format(urlTemplate, "20251", "67421");
    when(ucsbCurriculumService.getFinalsInfo(any(String.class), any(String.class)))
        .thenReturn(expectedResult);

    MvcResult response =
        mockMvc
            .perform(get(url).contentType("application/json"))
            .andExpect(status().isOk())
            .andReturn();
    String responseString = response.getResponse().getContentAsString();

    assertEquals(expectedResult, responseString);
  }

  /** GET /api/public/generalEducationInfo → raw JSON from service */
  @Test
  public void test_generalEducationInfo_noCollegeCode() throws Exception {
    // ← use the real “English Reading & Composition” (all ASCII) instead of “…”
    String expectedJson =
        "["
            + "{\"requirementCode\":\"A1\","
            + "\"requirementTranslation\":\"English Reading & Composition\","
            + "\"collegeCode\":\"ENGR\","
            + "\"objCode\":\"BS\","
            + "\"courseCount\":1,"
            + "\"units\":4,"
            + "\"inactive\":false}"
            + "]";

    when(ucsbCurriculumService.getGeneralEducationInfo()).thenReturn(expectedJson);

    mockMvc
        .perform(get("/api/public/generalEducationInfo").contentType("application/json"))
        .andExpect(status().isOk())
        .andExpect(content().json(expectedJson));
  }

  /** GET /api/public/generalEducationInfo?collegeCode=ENGR → List<String> of codes */
  @Test
  public void test_generalEducationInfo_withCollegeCode() throws Exception {
    // our controller will call getRequirementCodesByCollege("ENGR")
    List<String> fakeCodes = List.of("A1", "A2");
    when(ucsbCurriculumService.getRequirementCodesByCollege("ENGR")).thenReturn(fakeCodes);

    MvcResult response =
        mockMvc
            .perform(
                get("/api/public/generalEducationInfo")
                    .param("collegeCode", "ENGR")
                    .contentType("application/json"))
            .andExpect(status().isOk())
            .andReturn();

    String body = response.getResponse().getContentAsString();
    // JSON representation of ["A1","A2"]
    assertEquals("[\"A1\",\"A2\"]", body);
  }

  @Test
  public void test_getPrimaries() throws Exception {
    ObjectMapper objectMapper = new ObjectMapper();
    String subjectArea = "MATH";
    String quarter = "20222";
    String level = "L";
    String expectedCoursePageJSON = CoursePageFixtures.COURSE_PAGE_JSON_MATH3B;
    CoursePage expectedCoursePage =
        objectMapper.readValue(expectedCoursePageJSON, CoursePage.class);
    List<Primary> expectedConvertedPrimaries = expectedCoursePage.getPrimaries();

    when(ucsbCurriculumService.getCoursePage(subjectArea, quarter, level))
        .thenReturn(expectedCoursePage);
    MvcResult response =
        mockMvc
            .perform(
                get("/api/public/primaries")
                    .param("dept", subjectArea)
                    .param("qtr", quarter)
                    .param("level", level)
                    .contentType("application/json"))
            .andExpect(status().isOk())
            .andExpect(content().json(objectMapper.writeValueAsString(expectedConvertedPrimaries)))
            .andReturn();

    String body = response.getResponse().getContentAsString();
    assertEquals(objectMapper.writeValueAsString(expectedConvertedPrimaries), body);

    // the same parsed page is also written through to MongoDB
    verify(updateCoursesService, times(1))
        .upsertAsync(eq(expectedCoursePage.convertedSections()), eq(quarter), eq(subjectArea));
  }

  @Test
  public void test_getPrimariesGE() throws Exception {
    ObjectMapper objectMapper = new ObjectMapper();
    String quarter = "20251";
    String area = "A1";
    // fixture classes don't technically match input GE area/quarter,
    // but that relies on underlying UCSB API, so no need to test in this controller
    String expectedCoursePageJSON = CoursePageFixtures.COURSE_PAGE_JSON;
    CoursePage expectedCoursePage =
        objectMapper.readValue(expectedCoursePageJSON, CoursePage.class);
    List<Primary> expectedConvertedPrimaries = expectedCoursePage.getPrimaries();

    when(ucsbCurriculumService.getCoursePageByGE(quarter, area)).thenReturn(expectedCoursePage);
    MvcResult response =
        mockMvc
            .perform(
                get("/api/public/primariesge")
                    .param("qtr", quarter)
                    .param("area", area)
                    .contentType("application/json"))
            .andExpect(status().isOk())
            .andExpect(content().json(objectMapper.writeValueAsString(expectedConvertedPrimaries)))
            .andReturn();

    String body = response.getResponse().getContentAsString();
    assertEquals(objectMapper.writeValueAsString(expectedConvertedPrimaries), body);

    // the same parsed page is also written through to MongoDB
    verify(updateCoursesService, times(1))
        .upsertAsync(eq(expectedCoursePage.convertedSections()), eq(quarter), eq(area));
  }

  /** A page of courses that are not in order, as the UCSB API sometimes sends them */
  private static CoursePage unsortedCoursePage() {
    List<Section> sections = List.of(Section.builder().section("0100").build());
    CoursePage coursePage = new CoursePage();
    coursePage.setClasses(
        Stream.of("PSTAT     5LS", "PSY     106  ", "PHIL    183  ")
            .map(id -> Course.builder().courseId(id).classSections(sections).build())
            .toList());
    return coursePage;
  }

  @Test
  public void test_getPrimaries_returns_courses_in_order() throws Exception {
    when(ucsbCurriculumService.getCoursePage("PSTAT", "20261", "U"))
        .thenReturn(unsortedCoursePage());

    mockMvc
        .perform(
            get("/api/public/primaries")
                .param("dept", "PSTAT")
                .param("qtr", "20261")
                .param("level", "U"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$[*].courseId", contains("PHIL    183  ", "PSTAT     5LS", "PSY     106  ")));
  }

  @Test
  public void test_getPrimariesGE_returns_courses_in_order() throws Exception {
    when(ucsbCurriculumService.getCoursePageByGE("20261", "C")).thenReturn(unsortedCoursePage());

    mockMvc
        .perform(get("/api/public/primariesge").param("qtr", "20261").param("area", "C"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$[*].courseId", contains("PHIL    183  ", "PSTAT     5LS", "PSY     106  ")));
  }
}
