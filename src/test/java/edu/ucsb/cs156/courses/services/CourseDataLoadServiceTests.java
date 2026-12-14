package edu.ucsb.cs156.courses.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import edu.ucsb.cs156.courses.controllers.JobsController;
import edu.ucsb.cs156.courses.entities.User;
import edu.ucsb.cs156.courses.jobs.MissingCourseDataJob;
import edu.ucsb.cs156.courses.jobs.UpdateCourseDataJob;
import edu.ucsb.cs156.courses.jobs.UpdateCourseDataJobFactory;
import edu.ucsb.cs156.courses.repositories.CourseDataJobsRepository;
import edu.ucsb.cs156.courses.repositories.UCSBSubjectRepository;
import edu.ucsb.cs156.courses.repositories.UserRepository;
import edu.ucsb.cs156.jobs.entities.Job;
import edu.ucsb.cs156.jobs.services.JobContext;
import edu.ucsb.cs156.jobs.services.JobService;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.util.ReflectionTestUtils;

class CourseDataLoadServiceTests {
  UCSBSubjectRepository subjects = mock(UCSBSubjectRepository.class);
  UpdateService updates = mock(UpdateService.class);
  CourseDataJobsRepository jobs = mock(CourseDataJobsRepository.class);
  UpdateCourseDataJobFactory factory = mock(UpdateCourseDataJobFactory.class);
  JobService jobService = mock(JobService.class);
  CourseDataLoadService loader =
      new CourseDataLoadService(subjects, updates, jobs, factory, jobService);
  String name = "Load missing course data: MATH 20222";
  String allSubjectsName = "Load missing course data: all subjects 20222";

  @BeforeEach
  void setUp() {
    when(subjects.lockSubjects(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
  }

  /** The job that was submitted, after checking that there was exactly one. */
  private MissingCourseDataJob submittedJob() {
    var captured = ArgumentCaptor.forClass(MissingCourseDataJob.class);
    verify(jobService).runAsJob(captured.capture());
    return captured.getValue();
  }

  @AfterEach
  void clearSecurityContext() {
    SecurityContextHolder.clearContext();
  }

  private SecurityContext requestContext(boolean authenticated) {
    var context = SecurityContextHolder.createEmptyContext();
    if (authenticated) {
      var authorities = List.of(new SimpleGrantedAuthority("ROLE_ADMIN"));
      var principal =
          new DefaultOAuth2User(
              authorities,
              Map.of("sub", "google-subject", "email", "user@ucsb.edu", "email_verified", true),
              "sub");
      context.setAuthentication(new OAuth2AuthenticationToken(principal, authorities, "google"));
    }
    SecurityContextHolder.setContext(context);
    return context;
  }

  private JobUserProviderImpl userProvider(UserRepository users) {
    var currentUser = new CurrentUserServiceImpl();
    ReflectionTestUtils.setField(currentUser, "userRepository", users);
    var provider = new JobUserProviderImpl();
    ReflectionTestUtils.setField(provider, "currentUserService", currentUser);
    return provider;
  }

  @ParameterizedTest
  @CsvSource({"false,false", "true,false", "false,true", "true,true"})
  void automaticSubmissionUsesFreshSystemContextAndRestoresRequest(
      boolean authenticated, boolean rejected) throws Exception {
    var original = requestContext(authenticated);
    var authentication = original.getAuthentication();
    var users = mock(UserRepository.class);
    when(users.findByEmail("user@ucsb.edu"))
        .thenThrow(new IncorrectResultSizeDataAccessException(1, 2));
    var provider = userProvider(users);
    var rejection = new IllegalStateException("executor rejected job");
    when(jobService.runAsJob(any()))
        .thenAnswer(
            invocation -> {
              var system = SecurityContextHolder.getContext();
              assertNotSame(original, system);
              assertNull(system.getAuthentication());
              assertNull(provider.getCurrentUserId());
              assertNull(provider.getCurrentUserEmail());
              if (rejected) {
                throw rejection;
              }
              return Job.builder().build();
            });

    if (rejected) {
      assertSame(
          rejection,
          assertThrows(IllegalStateException.class, () -> loader.load(List.of("MATH"), "20222")));
      verify(jobs).failQueuedSubmission(name);
    } else {
      loader.load(List.of("MATH"), "20222");
      verify(jobs, never()).failQueuedSubmission(anyString());
    }
    assertSame(original, SecurityContextHolder.getContext());
    assertSame(authentication, original.getAuthentication());
    verifyNoInteractions(users);
    verify(jobService).runAsJob(any());
  }

  @Test
  void failedSubmissionCleanupStillRestoresAuthenticatedContext() {
    var original = requestContext(true);
    when(jobService.runAsJob(any())).thenThrow(new IllegalStateException("rejected"));
    var cleanupFailure = new IllegalStateException("database unavailable");
    doThrow(cleanupFailure).when(jobs).failQueuedSubmission(name);

    assertSame(
        cleanupFailure,
        assertThrows(IllegalStateException.class, () -> loader.load(List.of("MATH"), "20222")));
    assertSame(original, SecurityContextHolder.getContext());
    assertNotNull(original.getAuthentication());
  }

  @Test
  void manualSubmissionAfterAutomaticLoadRetainsUserAttribution() throws Exception {
    var original = requestContext(true);
    var users = mock(UserRepository.class);
    when(users.findByEmail("user@ucsb.edu"))
        .thenReturn(Optional.of(User.builder().id(42L).email("user@ucsb.edu").build()));
    var provider = userProvider(users);
    when(jobService.runAsJob(any()))
        .thenAnswer(
            invocation ->
                Job.builder()
                    .createdById(provider.getCurrentUserId())
                    .createdByEmail(provider.getCurrentUserEmail())
                    .build());

    loader.load(List.of("MATH"), "20222");
    verifyNoInteractions(users);
    assertSame(original, SecurityContextHolder.getContext());
    var controller = new JobsController();
    ReflectionTestUtils.setField(controller, "jobService", jobService);
    ReflectionTestUtils.setField(controller, "updateCourseDataJobFactory", factory);

    Job manual = controller.launchUpdateCourseDataJob("20222", "MATH", true);

    assertEquals(42L, manual.getCreatedById());
    assertEquals("user@ucsb.edu", manual.getCreatedByEmail());
    assertSame(original, SecurityContextHolder.getContext());
    verify(jobService, times(2)).runAsJob(any());
  }

  @Test
  void missingSubjectSubmitsItsOwnJobAndDelegatesExecution() throws Exception {
    UpdateCourseDataJob delegate = mock(UpdateCourseDataJob.class);
    when(factory.createForSubjectsAndQuarter(List.of("MATH"), "20222", true)).thenReturn(delegate);

    loader.load(List.of("MATH"), "20222");

    MissingCourseDataJob job = submittedJob();
    assertEquals(name, job.getJobName());
    verify(jobs).findActiveJobNames(List.of(allSubjectsName, name));
    JobContext context = mock(JobContext.class);
    job.accept(context);
    verify(delegate).accept(context);
  }

  @Test
  void severalMissingSubjectsShareOneJob() {
    UpdateCourseDataJob delegate = mock(UpdateCourseDataJob.class);
    when(factory.createForSubjectsAndQuarter(List.of("CMPSC", "MATH"), "20222", true))
        .thenReturn(delegate);

    loader.load(List.of("CMPSC", "MATH"), "20222");

    assertEquals(new MissingCourseDataJob(allSubjectsName, delegate), submittedJob());
  }

  @Test
  void subjectsThatAreLoadedOrAlreadyLoadingAreLeftOut() {
    UpdateCourseDataJob delegate = mock(UpdateCourseDataJob.class);
    when(updates.getLoadedSubjects("20222", "20222")).thenReturn(Map.of("20222", Set.of("ANTH")));
    when(jobs.findActiveJobNames(anyList())).thenReturn(List.of(name));
    when(factory.createForSubjectsAndQuarter(List.of("CMPSC"), "20222", true)).thenReturn(delegate);

    loader.load(List.of("ANTH", "CMPSC", "MATH"), "20222");

    assertEquals(
        new MissingCourseDataJob("Load missing course data: CMPSC 20222", delegate),
        submittedJob());
  }

  @Test
  void nothingIsSubmittedWhenTheDataWasLoadedWhileWaitingForTheLock() {
    when(updates.getLoadedSubjects("20222", "20222")).thenReturn(Map.of("20222", Set.of("MATH")));
    loader.load(List.of("MATH"), "20222");
    var inOrder = inOrder(subjects, updates);
    inOrder.verify(subjects).lockSubjects(List.of("MATH"));
    inOrder.verify(updates).getLoadedSubjects("20222", "20222");
    verifyNoInteractions(factory, jobService);
  }

  @Test
  void nothingIsSubmittedWhileAJobForTheSubjectIsActive() {
    when(jobs.findActiveJobNames(anyList())).thenReturn(List.of(name));
    loader.load(List.of("MATH"), "20222");
    verifyNoInteractions(factory, jobService);
  }

  @Test
  void nothingIsSubmittedWhileAJobForAllSubjectsIsActive() {
    when(jobs.findActiveJobNames(anyList())).thenReturn(List.of(allSubjectsName));
    loader.load(List.of("MATH"), "20222");
    loader.load(List.of("CMPSC", "MATH"), "20222");
    verifyNoInteractions(factory, jobService);
  }

  @Test
  void rejectedSubmissionIsReportedAndQueuedRowDoesNotSuppressRetries() {
    var failure = new IllegalStateException("executor rejected job");
    when(jobService.runAsJob(any())).thenThrow(failure);
    assertSame(
        failure,
        assertThrows(IllegalStateException.class, () -> loader.load(List.of("MATH"), "20222")));
    verify(jobs).failQueuedSubmission(name);
    doReturn(null).when(jobService).runAsJob(any());
    loader.load(List.of("MATH"), "20222");
    verify(jobService, times(2)).runAsJob(any());
  }

  @Test
  void unknownSubjectCannotLaunchJob() {
    when(subjects.lockSubjects(anyList())).thenReturn(List.of());
    assertThrows(IllegalArgumentException.class, () -> loader.load(List.of("NOPE"), "20222"));
    verifyNoInteractions(updates, jobs, factory, jobService);
  }

  @Test
  void metadataFailureDoesNotSubmitJob() {
    when(updates.getLoadedSubjects("20222", "20222"))
        .thenThrow(new IllegalStateException("Mongo unavailable"));
    assertThrows(IllegalStateException.class, () -> loader.load(List.of("MATH"), "20222"));
    verifyNoInteractions(factory, jobService);
  }
}
