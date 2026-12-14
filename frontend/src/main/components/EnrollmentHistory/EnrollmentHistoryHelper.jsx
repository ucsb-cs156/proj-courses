// Stryker disable all: color choices are visual styling for chart series
export const lineColors = [
  "#8884d8",
  "#82ca9d",
  "#ffc658",
  "#ff7300",
  "#0088fe",
  "#00c49f",
];
// Stryker restore all

export const getEnrollmentSeriesKey = (dataPoint) =>
  `${dataPoint.enrollCd}-${dataPoint.section}`;

export const getEnrollmentSeriesLabel = (dataPoint) =>
  `${dataPoint.enrollCd} - Section ${dataPoint.section}`;

const isPrimarySection = (section) => /^\d+00$/.test(section);

// Course ids of lectures end with the lecture number (e.g. "CMPSC   130A -1")
export const stripLectureSuffix = (courseId) =>
  courseId?.replace(/\s*-\d+\s*$/, "");

// Formats a course id for display, e.g. "CMPSC   130A -1" as "CMPSC 130A"
export const formatCourseId = (courseId) =>
  stripLectureSuffix(courseId)?.replace(/\s+/g, " ").trim();

export const formatDateCreated = (dateCreated) => dateCreated.slice(0, 10);

export const formatEnrollmentTooltip = (value, name) => [
  `Enrollment: ${value}`,
  name,
];

export const createEnrollmentHistoryChartData = (
  data = [],
  { includeTotalEnrollment = false } = {},
) => {
  const sortedData = [...data].sort((a, b) =>
    a.dateCreated.localeCompare(b.dateCreated),
  );
  const seriesByKey = new Map();
  const primarySeries = [];
  const chartDataByDate = new Map();

  sortedData.forEach((dataPoint) => {
    const seriesKey = getEnrollmentSeriesKey(dataPoint);

    if (!seriesByKey.has(seriesKey)) {
      seriesByKey.set(seriesKey, {
        dataKey: `series${seriesByKey.size}`,
        name: getEnrollmentSeriesLabel(dataPoint),
      });
      if (isPrimarySection(dataPoint.section)) {
        primarySeries.push(seriesByKey.get(seriesKey));
      }
    }

    // One row per day: the job that records enrollment saves the sections one
    // after another, so their timestamps differ slightly. If a section has
    // several points on one day, the last one is shown (the data is sorted).
    const date = formatDateCreated(dataPoint.dateCreated);
    if (!chartDataByDate.has(date)) {
      chartDataByDate.set(date, { dateCreated: date });
    }

    const chartRow = chartDataByDate.get(date);
    chartRow[seriesByKey.get(seriesKey).dataKey] = dataPoint.enrollment;
  });

  if (includeTotalEnrollment && primarySeries.length > 0) {
    const latestEnrollmentBySeries = new Map();
    const totalSeries = {
      dataKey: "totalEnrollment",
      name: "Total Enrollment",
    };

    chartDataByDate.forEach((chartRow) => {
      primarySeries.forEach(({ dataKey }) => {
        if (chartRow[dataKey] !== undefined) {
          latestEnrollmentBySeries.set(dataKey, chartRow[dataKey]);
        }
      });

      chartRow[totalSeries.dataKey] =
        latestEnrollmentBySeries.size === primarySeries.length
          ? Array.from(latestEnrollmentBySeries.values()).reduce(
              (total, enrollment) => total + enrollment,
              0,
            )
          : null;
    });

    seriesByKey.set(totalSeries.dataKey, totalSeries);
  }

  return {
    chartData: Array.from(chartDataByDate.values()),
    series: Array.from(seriesByKey.values()),
  };
};
