import {
  formatCourseId,
  stripLectureSuffix,
} from "main/components/EnrollmentHistory/EnrollmentHistoryHelper";

describe("stripLectureSuffix tests", () => {
  test("removes a lecture suffix preceded by a space", () => {
    expect(stripLectureSuffix("CMPSC   130A -1")).toBe("CMPSC   130A");
  });

  test("removes a lecture suffix with no space before it", () => {
    expect(stripLectureSuffix("CMPSC   130A-1")).toBe("CMPSC   130A");
  });

  test("removes a lecture suffix preceded by several spaces", () => {
    expect(stripLectureSuffix("CMPSC   130A  -1")).toBe("CMPSC   130A");
  });

  test("removes a multi-digit lecture suffix", () => {
    expect(stripLectureSuffix("CMPSC   130A -12")).toBe("CMPSC   130A");
  });

  test("removes a lecture suffix followed by whitespace", () => {
    expect(stripLectureSuffix("CMPSC   130A -1 ")).toBe("CMPSC   130A");
  });

  test("leaves a course id without a lecture suffix unchanged", () => {
    expect(stripLectureSuffix("CMPSC   130A ")).toBe("CMPSC   130A ");
  });

  test("only removes the suffix at the end of the course id", () => {
    expect(stripLectureSuffix("CMPSC   130A -1B")).toBe("CMPSC   130A -1B");
  });

  test("returns undefined when there is no course id", () => {
    expect(stripLectureSuffix(undefined)).toBeUndefined();
  });
});

describe("formatCourseId tests", () => {
  test("removes the lecture suffix and the padding between subject and number", () => {
    expect(formatCourseId("CMPSC   130A -1")).toBe("CMPSC 130A");
  });

  test("removes spaces at either end of a course id with no lecture suffix", () => {
    expect(formatCourseId(" MATH      2A ")).toBe("MATH 2A");
  });

  test("returns undefined when there is no course id", () => {
    expect(formatCourseId(undefined)).toBeUndefined();
  });
});
