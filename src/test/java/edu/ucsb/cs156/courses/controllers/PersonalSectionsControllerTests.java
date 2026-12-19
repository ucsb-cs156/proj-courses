package edu.ucsb.cs156.courses.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.ucsb.cs156.courses.ControllerTestCase;
import edu.ucsb.cs156.courses.documents.Course;
import edu.ucsb.cs156.courses.documents.PersonalSectionsFixtures;
import edu.ucsb.cs156.courses.entities.PSCourse;
import edu.ucsb.cs156.courses.entities.PersonalSchedule;
import edu.ucsb.cs156.courses.entities.User;
import edu.ucsb.cs156.courses.repositories.PSCourseRepository;
import edu.ucsb.cs156.courses.repositories.PersonalScheduleRepository;
import edu.ucsb.cs156.courses.repositories.UserRepository;
import edu.ucsb.cs156.courses.services.UCSBCurriculumService;
import edu.ucsb.cs156.courses.testconfig.TestConfig;
import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(controllers = {PersonalSectionsController.class})
@Import(TestConfig.class)
public class PersonalSectionsControllerTests extends ControllerTestCase {

  @MockBean PersonalScheduleRepository personalscheduleRepository;

  @MockBean UserRepository userRepository;

  @MockBean PSCourseRepository coursesRepository;

  @MockBean private UCSBCurriculumService ucsbCurriculumService;

  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  // Authorization tests for /api/personalschedules/admin/psid/sections/all

  @Test
  public void api_psid_sections__logged_out__returns_403() throws Exception {
    mockMvc.perform(get("/api/personalSections/all?psId=1")).andExpect(status().is(403));
  }

  @WithMockUser(roles = {"USER"})
  @Test
  public void api_psid_sections__user_logged_in__no_personal_schedule() throws Exception {

    MvcResult response =
        mockMvc
            .perform(get("/api/personalSections/all?psId=13"))
            .andExpect(status().is(404))
            .andReturn();
    String actual = response.getResponse().getContentAsString();
    boolean correct = actual.contains("EntityNotFoundException");
    assertEquals(correct, true);
  }

  @WithMockUser(roles = {"USER"})
  @Test
  public void api_psid_sections__user_logged_in__returns_existing_course() throws Exception {
    // arrange
    User u = currentUserService.getCurrentUser().getUser();
    PersonalSchedule ps =
        PersonalSchedule.builder()
            .name("Name 1")
            .description("Description 1")
            .quarter("20221")
            .user(u)
            .id(13L)
            .build();
    PSCourse course1 = PSCourse.builder().id(1L).user(u).enrollCd("59501").psId(13L).build();
    Course course = objectMapper.readValue(PersonalSectionsFixtures.ONE_COURSE, Course.class);
    ArrayList<PSCourse> crs = new ArrayList<PSCourse>();
    crs.add(course1);

    when(personalscheduleRepository.findByIdAndUser(eq(13L), eq(u))).thenReturn(Optional.of(ps));
    when((coursesRepository.findAllByPsId(eq(13L)))).thenReturn(crs);
    when(ucsbCurriculumService.getJSONbyQtrEnrollCd(eq("20221"), eq("59501")))
        .thenReturn(PersonalSectionsFixtures.ONE_COURSE);

    // act
    MvcResult response =
        mockMvc
            .perform(get("/api/personalSections/all?psId=13"))
            .andExpect(status().isOk())
            .andReturn();

    // assert
    verify(coursesRepository, times(1)).findAllByPsId(13L);
    verify(ucsbCurriculumService, times(1)).getJSONbyQtrEnrollCd("20221", "59501");
    String expectedJson = mapper.writeValueAsString(course);
    expectedJson = "[" + expectedJson + "]";
    String responseString = response.getResponse().getContentAsString();
    assertEquals(expectedJson, responseString);
  }

  /** JSON for a course with one section, as the UCSB API returns it for an enroll code */
  private static String courseJson(String courseId, String section) {
    return String.format(
        "{\"courseId\": \"%s\", \"classSections\": [{\"section\": \"%s\"}]}", courseId, section);
  }

  @WithMockUser(roles = {"USER"})
  @Test
  public void api_psid_sections__returns_courses_sorted_by_course_id_then_section()
      throws Exception {
    // arrange
    User u = currentUserService.getCurrentUser().getUser();
    PersonalSchedule ps = PersonalSchedule.builder().quarter("20261").user(u).id(13L).build();
    when(personalscheduleRepository.findByIdAndUser(eq(13L), eq(u))).thenReturn(Optional.of(ps));

    // In the order they are saved: each discussion section is saved before its lecture.
    // The UCSB API may also send a course without a section, or no course at all.
    List<String> responses =
        List.of(
            "null",
            "{\"courseId\": \"ANTH      2  \", \"classSections\": []}",
            "{\"courseId\": \"ART       1A \"}",
            courseJson("CMPSC   130A ", "0102"),
            courseJson("CMPSC   130A ", "0100"),
            courseJson("CMPSC     8  ", "0201"),
            courseJson("CMPSC     8  ", "0200"));
    List<PSCourse> psCourses = new ArrayList<>();
    for (int i = 0; i < responses.size(); i++) {
      String enrollCd = "0000" + i;
      psCourses.add(PSCourse.builder().user(u).enrollCd(enrollCd).psId(13L).build());
      when(ucsbCurriculumService.getJSONbyQtrEnrollCd("20261", enrollCd))
          .thenReturn(responses.get(i));
    }
    when(coursesRepository.findAllByPsId(13L)).thenReturn(psCourses);

    // act
    MvcResult response =
        mockMvc
            .perform(get("/api/personalSections/all?psId=13"))
            .andExpect(status().isOk())
            .andReturn();

    // assert
    List<Course> expected = new ArrayList<>();
    for (int i : new int[] {6, 5, 4, 3, 0, 1, 2}) {
      expected.add(objectMapper.readValue(responses.get(i), Course.class));
    }
    assertEquals(mapper.writeValueAsString(expected), response.getResponse().getContentAsString());
  }
}
