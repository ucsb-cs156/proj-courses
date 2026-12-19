package edu.ucsb.cs156.courses.utilities;

import java.util.Comparator;
import java.util.function.Function;

/** static utility methods for dealing with courses */
public class CourseUtilities {

  /** Length of a course id without its lecture number: subject (8), number (3), suffix (2). */
  private static final int COURSE_ID_LENGTH = 13;

  // Utility class; this allows jacoco to be satisified that constructors are
  // covered.
  private CourseUtilities() {}

  /**
   * Given a subject area and course number, return a course id that is formatted similarly to the
   * precise way that course numbers are formatted in UCSB's GOLD system.
   *
   * <p>That format has the subject area left justified in an 8 character field, followed by the
   * course number right justified in a 3 character field, followed by the suffix (if any) left
   * justified in a 2 character field.
   *
   * <p>However, we use this function to query rtora's CSV files with grade data, at
   * https://github.com/rtora/UCSB_Grades/ in which this course id is trimmed, such that there are
   * never ending spaces.
   *
   * <p>Therefore, we intentionally also trim the result course id in this function to properly
   * query the CSV files. For example, CMPSC 130A would typically be written:
   *
   * <p>"CMPSC 130A "
   *
   * <p>but we return "CMPSC 130A" to query the CSV file.
   *
   * @param subjectArea subject area, such as CMPSC
   * @param courseNumber course number, such as 130A
   * @return formatted course number
   */
  public static String makeFormattedCourseId(String subjectArea, String courseNumber) {
    String[] nums = courseNumber.split("[a-zA-Z]+");
    String[] suffs = courseNumber.split("[0-9]+");
    String result = "";
    if (suffs.length < 2) { // no suffix
      result =
          String.format("%-8s", subjectArea) // 'CMPSC '
              + String.format("%3s", nums[0]) // ' 8'
      ;
    } else {
      result =
          String.format("%-8s", subjectArea) // 'CMPSC '
              + String.format("%3s", nums[0]) // ' 8'
              + String.format("%-2s", suffs[1]) // 'A '
      ;
    }
    return result.trim();
  }

  /**
   * Convert a quarter string (e.g., "Winter", "Spring") to its corresponding digit.
   *
   * @param quarter the quarter string (e.g., "Winter", "Spring")
   * @return the digit representing the quarter (1-4), or 0 if invalid
   */
  public static String quarterToDigit(String quarter) {
    return switch (quarter) {
      case "Winter" -> "1";
      case "Spring" -> "2";
      case "Summer" -> "3";
      case "Fall" -> "4";
      default -> "0";
    };
  }

  /**
   * Remove the lecture number, if any, from the end of a course id. An id without a lecture number
   * is unchanged. For example:
   *
   * <pre>
   * "WRIT      2  -10" becomes "WRIT      2  "
   * "ES   1-  17  -1"  becomes "ES   1-  17  "
   * </pre>
   *
   * <p>The second example is course 17 of subject area "ES 1-". Because a subject area can contain
   * a hyphen, this cuts at a fixed length, not at the first hyphen.
   *
   * @param courseId course id as formatted by the UCSB API, or null
   * @return the course id without its lecture number, or null if courseId is null
   */
  static String withoutLectureNumber(String courseId) {
    return courseId == null
        ? null
        : courseId.substring(0, Math.min(COURSE_ID_LENGTH, courseId.length()));
  }

  /**
   * Order by course id, then by section number, with nulls last. The section number (e.g. 0200,
   * 1000) puts lecture 2 before lecture 10, which comparing the ids "...-2" and "...-10" as text
   * would not.
   *
   * @param <T> the type of object to sort
   * @param courseId gets the course id, as formatted by the UCSB API, from an object
   * @param section gets the section number, such as 0100, from an object
   * @return a comparator that sorts by course id, then by section number
   */
  public static <T> Comparator<T> byCourseIdAndSection(
      Function<T, String> courseId, Function<T, String> section) {
    Comparator<String> nullsLast = Comparator.nullsLast(Comparator.naturalOrder());
    return Comparator.comparing((T t) -> withoutLectureNumber(courseId.apply(t)), nullsLast)
        .thenComparing(section, nullsLast);
  }
}
