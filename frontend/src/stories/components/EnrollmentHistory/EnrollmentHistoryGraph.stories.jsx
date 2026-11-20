import React from "react";

import EnrollmentHistoryGraph from "main/components/EnrollmentHistory/EnrollmentHistoryGraph";
import { enrollmentDataPointFixtures } from "fixtures/enrollmentDataPointFixtures";

export default {
  title: "components/EnrollmentHistory/EnrollmentHistoryGraph",
  component: EnrollmentHistoryGraph,
  argTypes: {
    lectureCapacity: { control: { type: "number", min: 0, step: 1 } },
  },
};

const Template = (args) => {
  return <EnrollmentHistoryGraph {...args} />;
};

export const OneLectureOverTime = Template.bind({});
OneLectureOverTime.args = {
  data: enrollmentDataPointFixtures.cmpsc130aLectureOverTime,
  lectureCapacity: 60,
  title: "CMPSC 130A Lecture Enrollment Over Time",
};

export const MultipleSectionsOverTime = Template.bind({});
MultipleSectionsOverTime.args = {
  data: enrollmentDataPointFixtures.cmpsc130aMultipleSectionsOverTime,
  lectureCapacity: 50,
  title: "CMPSC 130A Section Enrollment Over Time",
  includeTotalEnrollment: true,
};

export const MultipleQuarters = Template.bind({});
MultipleQuarters.args = {
  data: enrollmentDataPointFixtures.cmpsc130aMultipleQuarters,
  lectureCapacity: 65,
  title: "CMPSC 130A Enrollment Across Quarters",
};
