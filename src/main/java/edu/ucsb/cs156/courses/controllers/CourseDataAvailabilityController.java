package edu.ucsb.cs156.courses.controllers;

import edu.ucsb.cs156.courses.services.CourseDataAvailabilityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Separate from search results so availability failures cannot discard otherwise valid matches. */
@Tag(name = "CourseDataAvailabilityController")
@RestController
@RequestMapping("/api/public/course-data")
@RequiredArgsConstructor
public class CourseDataAvailabilityController extends ApiController {
  private final CourseDataAvailabilityService availability;

  @Operation(
      summary =
          "Start loading any course data that a search needs but has not been loaded; returns warnings to show the user")
  @PostMapping("/ensure")
  public List<String> ensure(
      @Parameter(description = "First quarter in yyyyq format", example = "20222") @RequestParam
          String startQtr,
      @Parameter(description = "Last quarter in yyyyq format", example = "20224") @RequestParam
          String endQtr,
      @Parameter(description = "Subject code, e.g. CMPSC; leave out for all subjects")
          @RequestParam(required = false)
          String subjectArea)
      throws Exception {
    return availability.warnings(startQtr, endQtr, subjectArea);
  }
}
