import EnrollmentHistoryIndexPage from "main/pages/EnrollmentHistory/EnrollmentHistoryIndexPage";
import { enrollmentDataPointFixtures } from "fixtures/enrollmentDataPointFixtures";
import { systemInfoFixtures } from "fixtures/systemInfoFixtures";
import { ucsbSubjectsFixtures } from "fixtures/ucsbSubjectsFixtures";
import { http, HttpResponse } from "msw";
import { userEvent, within } from "storybook/test";

export default {
  title: "pages/EnrollmentHistory/EnrollmentHistoryIndexPage",
  component: EnrollmentHistoryIndexPage,
};

const Template = () => <EnrollmentHistoryIndexPage />;

const sharedHandlers = [
  http.get("/api/systemInfo", () =>
    HttpResponse.json({
      ...systemInfoFixtures.showingBoth,
      startQtrYYYYQ: "20221",
      endQtrYYYYQ: "20262",
    }),
  ),
  http.get("/api/currentUser", () => new HttpResponse(null, { status: 403 })),
  http.get("/api/UCSBSubjects/all", () =>
    HttpResponse.json([
      {
        ...ucsbSubjectsFixtures.oneSubject,
        subjectCode: "CMPSC",
        subjectTranslation: "Computer Science",
        deptCode: "CMPSC",
        collegeCode: "ENGR",
      },
      ...ucsbSubjectsFixtures.threeSubjects,
    ]),
  ),
];

// One lecture in each of three quarters; the latest also has two sections.
const enrollmentHistory = [
  ...enrollmentDataPointFixtures.cmpsc130aMultipleQuarters.slice(0, 2),
  ...enrollmentDataPointFixtures.cmpsc130aMultipleSectionsOverTime,
];

// The fields of /api/public/courseovertime/search that the page uses
const courseHistory = [
  ["20254", "LEE A", 70],
  ["20261", "PATEL B", 60],
  ["20262", "LEE A", 50],
].map(([quarter, instructor, maxEnroll]) => ({
  quarter,
  courseId: "CMPSC   130A -1",
  title: "DATA STRUCT ALGOR I",
  primary: {
    section: "0100",
    instructors: [{ instructor, functionCode: "Teaching and in charge" }],
    maxEnroll,
  },
}));

// Searches for CMPSC 130A, from F25 to S26
const submitSearch = async ({ canvasElement }) => {
  const canvas = within(canvasElement);
  await canvas.findByRole("option", { name: "CMPSC - Computer Science" });
  await canvas.findAllByRole("option", { name: "S26" });
  await userEvent.selectOptions(canvas.getByLabelText("Start Quarter"), "F25");
  await userEvent.selectOptions(canvas.getByLabelText("End Quarter"), "S26");
  await userEvent.type(canvas.getByLabelText("Course Number"), "130A");
  await userEvent.click(canvas.getByRole("button", { name: "Submit" }));
};

const handlersWithResults = [
  ...sharedHandlers,
  http.get("/api/enrollment/search", () =>
    HttpResponse.json(enrollmentHistory),
  ),
  http.get("/api/public/courseovertime/search", () =>
    HttpResponse.json(courseHistory),
  ),
];

// The search form, before any search; any search finds the same enrollment history
export const Default = Template.bind({});
Default.parameters = {
  msw: handlersWithResults,
};

// After a search that finds enrollment history: one graph per quarter and lecture
export const SearchResults = Template.bind({});
SearchResults.parameters = {
  msw: handlersWithResults,
};
SearchResults.play = async (context) => {
  await submitSearch(context);
  const canvas = within(context.canvasElement);
  await canvas.findByText("Lecture capacity: 50");
};

// After a search that finds no enrollment history
export const NoResults = Template.bind({});
NoResults.parameters = {
  msw: [
    ...sharedHandlers,
    http.get("/api/enrollment/search", () => HttpResponse.json([])),
  ],
};
NoResults.play = async (context) => {
  await submitSearch(context);
  const canvas = within(context.canvasElement);
  await canvas.findByText(/No matching enrollment history/);
};
