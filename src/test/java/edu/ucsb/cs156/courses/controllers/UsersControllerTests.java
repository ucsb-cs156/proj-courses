package edu.ucsb.cs156.courses.controllers;

// Tests for UsersController, including paged endpoints with sortField support

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.ucsb.cs156.courses.ControllerTestCase;
import edu.ucsb.cs156.courses.entities.User;
import edu.ucsb.cs156.courses.repositories.UserRepository;
import edu.ucsb.cs156.courses.testconfig.TestConfig;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(controllers = UsersController.class)
@Import(TestConfig.class)
public class UsersControllerTests extends ControllerTestCase {

  @MockBean UserRepository userRepository;

  @Autowired private ObjectMapper objectMapper;

  PageRequest pageRequest_0_5_ASC = PageRequest.of(0, 5, Direction.ASC, "email");
  PageRequest pageRequest_0_5_DESC = PageRequest.of(0, 5, Direction.DESC, "email");

  @Test
  public void users__logged_out() throws Exception {
    mockMvc.perform(get("/api/admin/users")).andExpect(status().is(403));
  }

  @WithMockUser(roles = {"USER"})
  @Test
  public void users__user_logged_in() throws Exception {
    mockMvc.perform(get("/api/admin/users")).andExpect(status().is(403));
  }

  @WithMockUser(roles = {"ADMIN", "USER"})
  @Test
  public void users__admin_logged_in() throws Exception {

    // arrange

    User u1 = User.builder().id(1L).build();
    User u2 = User.builder().id(2L).build();
    User u = currentUserService.getCurrentUser().getUser();

    ArrayList<User> expectedUsers = new ArrayList<>();
    expectedUsers.addAll(Arrays.asList(u1, u2, u));

    when(userRepository.findAll()).thenReturn(expectedUsers);
    String expectedJson = mapper.writeValueAsString(expectedUsers);

    // act

    MvcResult response =
        mockMvc.perform(get("/api/admin/users")).andExpect(status().isOk()).andReturn();

    // assert

    verify(userRepository, times(1)).findAll();
    String responseString = response.getResponse().getContentAsString();
    assertEquals(expectedJson, responseString);
  }

  @WithMockUser(roles = {"ADMIN", "USER"})
  @Test
  public void usersPaged__admin_logged_in_asc() throws Exception {
    // arrange

    User u1 = User.builder().id(1L).build();
    User u2 = User.builder().id(2L).build();
    User u = currentUserService.getCurrentUser().getUser();

    ArrayList<User> expectedUsers = new ArrayList<>();
    expectedUsers.addAll(Arrays.asList(u1, u2, u));

    Page<User> testPage_0_5_ASC = new PageImpl<User>(expectedUsers, pageRequest_0_5_ASC, 3);

    when(userRepository.findAll(pageRequest_0_5_ASC)).thenReturn(testPage_0_5_ASC);
    String expectedJson = objectMapper.writeValueAsString(testPage_0_5_ASC);

    // act

    MvcResult response =
        mockMvc
            .perform(
                get("/api/admin/users")
                    .param("page", "0")
                    .param("pageSize", "5")
                    .param("sortField", "email")
                    .param("sortDirection", "ASC"))
            .andExpect(status().isOk())
            .andReturn();

    // assert

    verify(userRepository, times(1))
        .findAll(
            org.springframework.data.domain.PageRequest.of(
                0, 5, org.springframework.data.domain.Sort.Direction.ASC, "email"));
    String responseString = response.getResponse().getContentAsString();
    assertEquals(expectedJson, responseString);
  }

  @WithMockUser(roles = {"ADMIN", "USER"})
  @Test
  public void usersPaged__admin_logged_in_desc() throws Exception {
    // arrange

    User u1 = User.builder().id(1L).build();
    User u2 = User.builder().id(2L).build();
    User u = currentUserService.getCurrentUser().getUser();

    ArrayList<User> expectedUsers = new ArrayList<>();
    expectedUsers.addAll(Arrays.asList(u1, u2, u));

    Page<User> testPage_0_5_DESC = new PageImpl<User>(expectedUsers, pageRequest_0_5_DESC, 3);

    when(userRepository.findAll(pageRequest_0_5_DESC)).thenReturn(testPage_0_5_DESC);
    String expectedJson = objectMapper.writeValueAsString(testPage_0_5_DESC);
    // act

    MvcResult response =
        mockMvc
            .perform(
                get("/api/admin/users")
                    .param("page", "0")
                    .param("pageSize", "5")
                    .param("sortField", "email")
                    .param("sortDirection", "DESC"))
            .andExpect(status().isOk())
            .andReturn();

    // assert

    verify(userRepository, times(1))
        .findAll(
            org.springframework.data.domain.PageRequest.of(
                0, 5, org.springframework.data.domain.Sort.Direction.DESC, "email"));
    String responseString = response.getResponse().getContentAsString();
    assertEquals(expectedJson, responseString);
  }

  @WithMockUser(roles = {"ADMIN", "USER"})
  @Test
  public void usersPaged__fails_when_invalid_sortField() throws Exception {

    MvcResult response =
        mockMvc
            .perform(
                get("/api/admin/users")
                    .param("page", "0")
                    .param("pageSize", "5")
                    .param("sortField", "INVALID")
                    .param("sortDirection", "ASC"))
            .andExpect(status().isBadRequest())
            .andReturn();

    Map<String, String> expectedResponse =
        Map.of(
            "message",
            "INVALID is not a valid sort field.  Valid values are [givenName, familyName, email]",
            "type",
            "IllegalArgumentException");

    // assert

    String expectedResponseAsJson = objectMapper.writeValueAsString(expectedResponse);
    String actualResponse = response.getResponse().getContentAsString();
    assertEquals(expectedResponseAsJson, actualResponse);
  }

  @WithMockUser(roles = {"ADMIN", "USER"})
  @Test
  public void usersPaged__fails_when_invalid_sortDirection() throws Exception {

    MvcResult response =
        mockMvc
            .perform(
                get("/api/admin/users")
                    .param("page", "0")
                    .param("pageSize", "5")
                    .param("sortField", "email")
                    .param("sortDirection", "INVALID"))
            .andExpect(status().isBadRequest())
            .andReturn();

    Map<String, String> expectedResponse =
        Map.of(
            "message",
            "INVALID is not a valid sort direction.  Valid values are [ASC, DESC]",
            "type",
            "IllegalArgumentException");

    // assert

    String expectedResponseAsJson = objectMapper.writeValueAsString(expectedResponse);
    String actualResponse = response.getResponse().getContentAsString();
    assertEquals(expectedResponseAsJson, actualResponse);
  }

  @Test
  public void autocomplete__logged_out() throws Exception {
    mockMvc
        .perform(get("/api/admin/users/autocomplete").param("q", "ph"))
        .andExpect(status().is(403));
    verify(userRepository, never())
        .findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(any(), any(), any());
  }

  @WithMockUser(roles = {"USER"})
  @Test
  public void autocomplete__user_logged_in() throws Exception {
    mockMvc
        .perform(get("/api/admin/users/autocomplete").param("q", "ph"))
        .andExpect(status().is(403));
    verify(userRepository, never())
        .findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(any(), any(), any());
  }

  @WithMockUser(roles = {"ADMIN", "USER"})
  @Test
  public void autocomplete__admin_gets_matches_with_trimmed_query_and_limit() throws Exception {
    User u1 = User.builder().id(1L).fullName("Phill Conrad").email("phtcon@ucsb.edu").build();
    User u2 = User.builder().id(2L).fullName("Chris Gaucho").email("cgaucho@ucsb.edu").build();
    List<User> expected = List.of(u1, u2);
    PageRequest limit = PageRequest.of(0, 11);
    when(userRepository.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
            "ph", "ph", limit))
        .thenReturn(expected);

    MvcResult response =
        mockMvc
            .perform(get("/api/admin/users/autocomplete").param("q", "  ph "))
            .andExpect(status().isOk())
            .andReturn();

    verify(userRepository, times(1))
        .findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase("ph", "ph", limit);
    assertEquals(
        objectMapper.writeValueAsString(expected), response.getResponse().getContentAsString());
  }

  @WithMockUser(roles = {"ADMIN", "USER"})
  @Test
  public void autocomplete__exactly_min_chars_queries_repository() throws Exception {
    when(userRepository.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
            "ab", "ab", PageRequest.of(0, 11)))
        .thenReturn(List.of());

    mockMvc
        .perform(get("/api/admin/users/autocomplete").param("q", "ab"))
        .andExpect(status().isOk());

    verify(userRepository, times(1))
        .findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
            "ab", "ab", PageRequest.of(0, 11));
  }

  @WithMockUser(roles = {"ADMIN", "USER"})
  @Test
  public void autocomplete__too_short_returns_empty_without_querying() throws Exception {
    for (String q : List.of("", "a", "   ", " a ")) {
      MvcResult response =
          mockMvc
              .perform(get("/api/admin/users/autocomplete").param("q", q))
              .andExpect(status().isOk())
              .andReturn();
      assertEquals("[]", response.getResponse().getContentAsString());
    }
    verify(userRepository, never())
        .findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(any(), any(), any());
  }

  @WithMockUser(roles = {"ADMIN", "USER"})
  @Test
  public void autocomplete__missing_q_is_bad_request() throws Exception {
    mockMvc.perform(get("/api/admin/users/autocomplete")).andExpect(status().isBadRequest());
  }

  private MockHttpServletRequestBuilder searchRequest(String searchString) {
    return get("/api/admin/users/q")
        .param("searchString", searchString)
        .param("page", "0")
        .param("pageSize", "5")
        .param("sortField", "email")
        .param("sortDirection", "ASC");
  }

  @Test
  public void users_by_name_and_email__logged_out() throws Exception {
    mockMvc.perform(searchRequest("abc")).andExpect(status().is(403));
  }

  @WithMockUser(roles = {"USER"})
  @Test
  public void users_by_name_and_email__user_logged_in() throws Exception {
    mockMvc.perform(searchRequest("abc")).andExpect(status().is(403));
  }

  @WithMockUser(roles = {"ADMIN", "USER"})
  @Test
  public void users_by_name_and_email__returns_page_of_matches() throws Exception {
    User u = User.builder().id(1L).email("cgaucho@ucsb.edu").fullName("Chris Gaucho").build();
    Page<User> expectedPage = new PageImpl<User>(List.of(u), pageRequest_0_5_ASC, 1);
    when(userRepository
            .findByEmailContainingIgnoreCaseOrGivenNameContainingIgnoreCaseOrFamilyNameContainingIgnoreCaseOrFullNameContainingIgnoreCase(
                "gaucho", "gaucho", "gaucho", "gaucho", pageRequest_0_5_ASC))
        .thenReturn(expectedPage);
    String expectedJson = objectMapper.writeValueAsString(expectedPage);

    MvcResult response =
        mockMvc.perform(searchRequest("gaucho")).andExpect(status().isOk()).andReturn();

    verify(userRepository, times(1))
        .findByEmailContainingIgnoreCaseOrGivenNameContainingIgnoreCaseOrFamilyNameContainingIgnoreCaseOrFullNameContainingIgnoreCase(
            "gaucho", "gaucho", "gaucho", "gaucho", pageRequest_0_5_ASC);
    assertEquals(expectedJson, response.getResponse().getContentAsString());
  }

  @WithMockUser(roles = {"ADMIN", "USER"})
  @Test
  public void users_by_name_and_email__uses_requested_page_and_sort_direction() throws Exception {
    PageRequest expectedRequest = PageRequest.of(2, 10, Direction.DESC, "familyName");
    Page<User> emptyPage = new PageImpl<User>(List.of(), expectedRequest, 0);
    when(userRepository
            .findByEmailContainingIgnoreCaseOrGivenNameContainingIgnoreCaseOrFamilyNameContainingIgnoreCaseOrFullNameContainingIgnoreCase(
                "x", "x", "x", "x", expectedRequest))
        .thenReturn(emptyPage);

    mockMvc
        .perform(
            get("/api/admin/users/q")
                .param("searchString", "x")
                .param("page", "2")
                .param("pageSize", "10")
                .param("sortField", "familyName")
                .param("sortDirection", "DESC"))
        .andExpect(status().isOk());

    verify(userRepository, times(1))
        .findByEmailContainingIgnoreCaseOrGivenNameContainingIgnoreCaseOrFamilyNameContainingIgnoreCaseOrFullNameContainingIgnoreCase(
            "x", "x", "x", "x", expectedRequest);
  }

  @WithMockUser(roles = {"ADMIN", "USER"})
  @Test
  public void users_by_name_and_email__fails_when_invalid_sortField() throws Exception {
    mockMvc
        .perform(
            get("/api/admin/users/q")
                .param("searchString", "x")
                .param("page", "0")
                .param("pageSize", "5")
                .param("sortField", "INVALID")
                .param("sortDirection", "ASC"))
        .andExpect(status().isBadRequest());
  }

  @WithMockUser(roles = {"ADMIN", "USER"})
  @Test
  public void users_by_name_and_email__fails_when_invalid_sortDirection() throws Exception {
    mockMvc
        .perform(
            get("/api/admin/users/q")
                .param("searchString", "x")
                .param("page", "0")
                .param("pageSize", "5")
                .param("sortField", "email")
                .param("sortDirection", "INVALID"))
        .andExpect(status().isBadRequest());
  }

  @WithMockUser(roles = {"ADMIN", "USER"})
  @Test
  public void users_by_name_and_email__missing_search_string_returns_400() throws Exception {
    mockMvc
        .perform(
            get("/api/admin/users/q")
                .param("page", "0")
                .param("pageSize", "5")
                .param("sortField", "email")
                .param("sortDirection", "ASC"))
        .andExpect(status().isBadRequest());
  }
}
