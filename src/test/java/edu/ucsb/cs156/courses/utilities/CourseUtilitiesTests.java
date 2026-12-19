package edu.ucsb.cs156.courses.utilities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class CourseUtilitiesTests {

  @Test
  void test_makeFormattedCourseId_CMPSC_130A() {
    String actual = CourseUtilities.makeFormattedCourseId("CMPSC", "130A");
    String expected = "CMPSC   130A";
    assertEquals(expected, actual);
  }

  @Test
  void test_makeFormattedCourseId_CMPSC_24() {
    String actual = CourseUtilities.makeFormattedCourseId("CMPSC", "24");
    String expected = "CMPSC    24";
    assertEquals(expected, actual);
  }

  @Test
  void test_makeFormattedCourseId_CMPSC_5JA() {
    String actual = CourseUtilities.makeFormattedCourseId("CMPSC", "5JA");
    String expected = "CMPSC     5JA";
    assertEquals(expected, actual);
  }

  @Test
  void test_makeFormattedCourseId_CMPSC_5A() {
    String actual = CourseUtilities.makeFormattedCourseId("CMPSC", "5A");
    String expected = "CMPSC     5A";
    assertEquals(expected, actual);
  }

  @Test
  public void testConstructorIsPrivate()
      throws NoSuchMethodException,
          IllegalAccessException,
          InvocationTargetException,
          InstantiationException {
    Constructor<CourseUtilities> constructor = CourseUtilities.class.getDeclaredConstructor();
    assertTrue(Modifier.isPrivate(constructor.getModifiers()));
    constructor.setAccessible(true);
    constructor.newInstance();
  }

  @Test
  void test_quarterToDigit() {
    assertEquals("1", CourseUtilities.quarterToDigit("Winter"));
    assertEquals("2", CourseUtilities.quarterToDigit("Spring"));
    assertEquals("3", CourseUtilities.quarterToDigit("Summer"));
    assertEquals("4", CourseUtilities.quarterToDigit("Fall"));
    assertEquals("0", CourseUtilities.quarterToDigit("Invalid"));
  }

  @Test
  void test_withoutLectureNumber_removes_lecture_number() {
    assertEquals("WRIT      2  ", CourseUtilities.withoutLectureNumber("WRIT      2  -1"));
    assertEquals("WRIT      2  ", CourseUtilities.withoutLectureNumber("WRIT      2  -10"));
    assertEquals("CMPSC   130A ", CourseUtilities.withoutLectureNumber("CMPSC   130A -1"));
  }

  @Test
  void test_withoutLectureNumber_keeps_hyphen_in_subject_area() {
    assertEquals("ES   1-  17  ", CourseUtilities.withoutLectureNumber("ES   1-  17  -1"));
  }

  @Test
  void test_withoutLectureNumber_id_without_lecture_number_is_unchanged() {
    assertEquals("CMPSC   130A ", CourseUtilities.withoutLectureNumber("CMPSC   130A "));
    assertEquals("CMPSC    24", CourseUtilities.withoutLectureNumber("CMPSC    24"));
    assertEquals("", CourseUtilities.withoutLectureNumber(""));
  }

  @Test
  void test_withoutLectureNumber_null() {
    assertNull(CourseUtilities.withoutLectureNumber(null));
  }

  /** Any type can be sorted by byCourseIdAndSection; this is a simple one to test with. */
  private record CourseAndSection(String courseId, String section) {}

  /** Check that the given items are sorted into the order in which they are given. */
  private static void assertSortsInThisOrder(CourseAndSection... expected) {
    List<CourseAndSection> actual = new ArrayList<>(List.of(expected));
    Collections.reverse(actual);
    actual.sort(
        CourseUtilities.byCourseIdAndSection(
            CourseAndSection::courseId, CourseAndSection::section));
    assertEquals(List.of(expected), actual);
  }

  @Test
  void test_byCourseIdAndSection_sorts_by_course_number_then_suffix() {
    assertSortsInThisOrder(
        new CourseAndSection("CMPSC     5A ", "0100"),
        new CourseAndSection("CMPSC     8  ", "0100"),
        new CourseAndSection("CMPSC    16  ", "0100"),
        new CourseAndSection("CMPSC    24  ", "0100"),
        new CourseAndSection("CMPSC   130A ", "0100"),
        new CourseAndSection("CMPSC   130B ", "0100"),
        new CourseAndSection("CMPSC   138  ", "0100"),
        new CourseAndSection("CMPSC   291  ", "0100"),
        new CourseAndSection("CMPSC   596  ", "0100"));
  }

  @Test
  void test_byCourseIdAndSection_course_id_comes_before_section() {
    assertSortsInThisOrder(
        new CourseAndSection("CMPSC   130A -1", "0100"),
        new CourseAndSection("CMPSC   130A -2", "0200"),
        new CourseAndSection("CMPSC   130B -1", "0100"),
        new CourseAndSection("CMPSC   130B -1", "0101"));
  }

  @Test
  void test_byCourseIdAndSection_lecture_2_comes_before_lecture_10() {
    assertSortsInThisOrder(
        new CourseAndSection("WRIT      2  -1", "0100"),
        new CourseAndSection("WRIT      2  -2", "0200"),
        new CourseAndSection("WRIT      2  -10", "1000"),
        new CourseAndSection("WRIT      2  -11", "1100"));
  }

  @Test
  void test_byCourseIdAndSection_subject_area_with_hyphen() {
    // All three are in subject area "ES   1-", so the course number must be compared
    // before the section number.
    assertSortsInThisOrder(
        new CourseAndSection("ES   1-   5  -3", "0300"),
        new CourseAndSection("ES   1-  17  -1", "0100"),
        new CourseAndSection("ES   1-  17  -2", "0200"));
  }

  @Test
  void test_byCourseIdAndSection_nulls_sort_last() {
    assertSortsInThisOrder(
        new CourseAndSection("CMPSC   130A ", "0100"),
        new CourseAndSection("CMPSC   130A ", null),
        new CourseAndSection("CMPSC   130B ", "0100"),
        new CourseAndSection(null, "0100"),
        new CourseAndSection(null, null));
  }
}
