import { vi } from "vitest";
import { render, screen, waitFor } from "@testing-library/react";
import { enrollmentDataPointFixtures } from "fixtures/enrollmentDataPointFixtures";
import EnrollmentHistoryGraph from "main/components/EnrollmentHistory/EnrollmentHistoryGraph";
import {
  createEnrollmentHistoryChartData,
  formatDateCreated,
  formatEnrollmentTooltip,
  getEnrollmentSeriesKey,
  getEnrollmentSeriesLabel,
} from "main/components/EnrollmentHistory/EnrollmentHistoryHelper";

class ResizeObserver {
  constructor(callback) {
    this.callback = callback;
  }
  observe() {
    // Mock implementation of the observe method
  }
  unobserve() {
    // Mock implementation of the unobserve method
  }
  disconnect() {
    // Mock implementation of the disconnect method
  }
}

global.ResizeObserver = ResizeObserver;

const { recordYAxis } = vi.hoisted(() => ({ recordYAxis: vi.fn() }));

vi.mock("recharts", async () => {
  const OriginalModule = await vi.importActual("recharts");

  return {
    ...OriginalModule,
    YAxis: (props) => {
      recordYAxis(props);
      return <OriginalModule.YAxis {...props} />;
    },
    ResponsiveContainer: ({ height, children }) => (
      <OriginalModule.ResponsiveContainer width={800} height={height}>
        {children}
      </OriginalModule.ResponsiveContainer>
    ),
  };
});

describe("EnrollmentHistoryGraph tests", () => {
  test("formats data point series details", () => {
    const dataPoint = enrollmentDataPointFixtures.cmpsc130aLectureOverTime[0];

    expect(getEnrollmentSeriesKey(dataPoint)).toBe("07609-0100");
    expect(getEnrollmentSeriesLabel(dataPoint)).toBe("07609 - Section 0100");
  });

  test("formats chart labels and tooltip values", () => {
    expect(formatDateCreated("2026-04-06T08:15:00.000000")).toBe("2026-04-06");
    expect(formatEnrollmentTooltip(32, "07609 - Section 0100")).toEqual([
      "Enrollment: 32",
      "07609 - Section 0100",
    ]);
  });

  test("creates empty chart data when called with no argument", () => {
    const expectedEmptyChartData = {
      chartData: [],
      series: [],
    };

    expect(createEnrollmentHistoryChartData()).toEqual(expectedEmptyChartData);
    expect(createEnrollmentHistoryChartData()).toEqual(
      createEnrollmentHistoryChartData([]),
    );
  });

  test("creates chart data for multiple sections over time", () => {
    const { chartData, series } = createEnrollmentHistoryChartData(
      enrollmentDataPointFixtures.cmpsc130aMultipleSectionsOverTime,
    );

    expect(series).toEqual([
      { dataKey: "series0", name: "07609 - Section 0100" },
      { dataKey: "series1", name: "07617 - Section 0101" },
      { dataKey: "series2", name: "07625 - Section 0102" },
    ]);
    expect(chartData).toEqual([
      {
        dateCreated: "2026-04-13",
        series0: 41,
        series1: 18,
        series2: 21,
      },
      {
        dateCreated: "2026-05-26",
        series0: 48,
        series1: 24,
        series2: 27,
      },
    ]);
  });

  test("puts sections recorded moments apart on the same date", () => {
    const { chartData } = createEnrollmentHistoryChartData(
      enrollmentDataPointFixtures.cmpsc130aMultipleLecturesOverTime,
      { includeTotalEnrollment: true },
    );

    expect(chartData).toEqual([
      {
        dateCreated: "2026-04-06",
        series0: 32,
        series1: 28,
        series2: 30,
        totalEnrollment: 90,
      },
      {
        dateCreated: "2026-04-13",
        series0: 41,
        series1: 39,
        series2: 40,
        totalEnrollment: 120,
      },
      {
        dateCreated: "2026-04-20",
        series0: 48,
        series1: 50,
        series2: 52,
        totalEnrollment: 150,
      },
    ]);
  });

  test("shows the latest enrollment when a section was recorded twice in one day", () => {
    const { chartData, series } = createEnrollmentHistoryChartData(
      enrollmentDataPointFixtures.cmpsc130aMultipleLecturesSameDay,
      { includeTotalEnrollment: true },
    );

    expect(series.map(({ name }) => name)).toEqual([
      "07609 - Section 0100",
      "07633 - Section 0200",
      "07617 - Section 0101",
      "Total Enrollment",
    ]);
    // 48 is the 12:00 value of section 0100; the total has only the lectures
    expect(chartData).toEqual([
      {
        dateCreated: "2026-04-13",
        series0: 48,
        series1: 30,
        series2: 20,
        totalEnrollment: 78,
      },
    ]);
  });

  test("adds a total from primary sections and carries values across missing dates", () => {
    const data = [
      {
        enrollCd: "10000",
        section: "0100",
        enrollment: 40,
        dateCreated: "2026-04-13T08:15:00.000000",
      },
      {
        enrollCd: "10001",
        section: "0101",
        enrollment: 18,
        dateCreated: "2026-04-13T08:15:00.000000",
      },
      {
        enrollCd: "10002",
        section: "0200",
        enrollment: 10,
        dateCreated: "2026-04-20T08:15:00.000000",
      },
      {
        enrollCd: "10000",
        section: "0100",
        enrollment: 45,
        dateCreated: "2026-04-27T08:15:00.000000",
      },
    ];

    const { chartData, series } = createEnrollmentHistoryChartData(data, {
      includeTotalEnrollment: true,
    });

    expect(series.map(({ name }) => name)).toEqual([
      "10000 - Section 0100",
      "10001 - Section 0101",
      "10002 - Section 0200",
      "Total Enrollment",
    ]);
    expect(
      chartData.map(({ dateCreated, totalEnrollment }) => [
        dateCreated,
        totalEnrollment,
      ]),
    ).toEqual([
      ["2026-04-13", null],
      ["2026-04-20", 50],
      ["2026-04-27", 55],
    ]);
  });

  test("calculates total enrollment for a single primary section", () => {
    const { chartData, series } = createEnrollmentHistoryChartData(
      enrollmentDataPointFixtures.cmpsc130aLectureOverTime,
      { includeTotalEnrollment: true },
    );

    expect(series[series.length - 1]).toEqual({
      dataKey: "totalEnrollment",
      name: "Total Enrollment",
    });
    expect(chartData.map(({ totalEnrollment }) => totalEnrollment)).toEqual([
      32, 41, 48,
    ]);
  });

  test("does not add a total when there are no primary sections", () => {
    const data = [
      {
        enrollCd: "10001",
        section: "0101",
        enrollment: 18,
        dateCreated: "2026-04-13T08:15:00.000000",
      },
    ];

    const { series } = createEnrollmentHistoryChartData(data, {
      includeTotalEnrollment: true,
    });

    expect(series).toEqual([
      { dataKey: "series0", name: "10001 - Section 0101" },
    ]);
  });

  test("only adds a total for section numbers made entirely of digits ending in 00", () => {
    const data = [
      {
        enrollCd: "10001",
        section: "X0100",
        enrollment: 18,
        dateCreated: "2026-04-13T08:15:00.000000",
      },
      {
        enrollCd: "10002",
        section: "0100X",
        enrollment: 20,
        dateCreated: "2026-04-13T08:15:00.000000",
      },
    ];

    const { series } = createEnrollmentHistoryChartData(data, {
      includeTotalEnrollment: true,
    });

    expect(series.map(({ name }) => name)).toEqual([
      "10001 - Section X0100",
      "10002 - Section 0100X",
    ]);
  });

  test("sorts chart data chronologically by date created", () => {
    const unsortedEnrollmentData = [
      {
        id: 1,
        yyyyq: "20262",
        enrollCd: "07609",
        courseId: "CMPSC   130A -1",
        section: "0100",
        enrollment: 30,
        dateCreated: "2026-05-03T08:15:00.000000",
      },
      {
        id: 2,
        yyyyq: "20262",
        enrollCd: "07609",
        courseId: "CMPSC   130A -1",
        section: "0100",
        enrollment: 10,
        dateCreated: "2026-05-01T08:15:00.000000",
      },
      {
        id: 3,
        yyyyq: "20262",
        enrollCd: "07609",
        courseId: "CMPSC   130A -1",
        section: "0100",
        enrollment: 20,
        dateCreated: "2026-05-02T08:15:00.000000",
      },
    ];

    const { chartData } = createEnrollmentHistoryChartData(
      unsortedEnrollmentData,
    );

    expect(
      chartData.map((dataPoint) => formatDateCreated(dataPoint.dateCreated)),
    ).toEqual(["2026-05-01", "2026-05-02", "2026-05-03"]);
    expect(chartData.map((dataPoint) => dataPoint.series0)).toEqual([
      10, 20, 30,
    ]);
  });

  test("creates one series across multiple quarters", () => {
    const { chartData, series } = createEnrollmentHistoryChartData(
      enrollmentDataPointFixtures.cmpsc130aMultipleQuarters,
    );

    expect(series).toEqual([
      { dataKey: "series0", name: "07609 - Section 0100" },
    ]);
    expect(chartData.map((dataPoint) => dataPoint.series0)).toEqual([
      62, 54, 48,
    ]);
  });

  test.each([0, 500])(
    "renders a solid gray lecture capacity line at %i",
    (capacity) => {
      const { container } = render(
        <EnrollmentHistoryGraph
          data={enrollmentDataPointFixtures.cmpsc130aLectureOverTime.slice(
            0,
            1,
          )}
          lectureCapacity={capacity}
        />,
      );

      expect(
        screen.getByText(`Lecture capacity: ${capacity}`),
      ).toBeInTheDocument();
      const line = container.querySelector(".recharts-reference-line-line");
      expect(line).toHaveAttribute("stroke", "#808080");
      expect(line).not.toHaveAttribute("stroke-dasharray");
      expect(line.getAttribute("y1")).toBe(line.getAttribute("y2"));
      expect(Number(line.getAttribute("y1"))).toBeGreaterThanOrEqual(24);
    },
  );

  test("renders with the default title and no data", () => {
    const { container } = render(<EnrollmentHistoryGraph />);

    expect(screen.getByTestId("enrollment-history-graph")).toBeInTheDocument();
    expect(
      screen.getByRole("heading", { name: "Enrollment History", level: 3 }),
    ).not.toHaveAttribute("class");
    expect(
      screen.queryByText("undefined - Section undefined"),
    ).not.toBeInTheDocument();
    expect(container.querySelectorAll(".recharts-line")).toHaveLength(0);
  });

  test("renders the title with the given class name", () => {
    render(<EnrollmentHistoryGraph title="SPRING 2026" titleClassName="h5" />);

    expect(
      screen.getByRole("heading", { name: "SPRING 2026", level: 3 }),
    ).toHaveClass("h5", { exact: true });
  });

  test.each([
    [[], 60],
    [enrollmentDataPointFixtures.cmpsc130aLectureOverTime, undefined],
  ])(
    "omits the capacity line and its padding when snapshots or capacity are unavailable",
    (data, lectureCapacity) => {
      recordYAxis.mockClear();
      const { container } = render(
        <EnrollmentHistoryGraph
          data={data}
          lectureCapacity={lectureCapacity}
        />,
      );

      expect(
        container.querySelector(".recharts-reference-line-line"),
      ).not.toBeInTheDocument();
      expect(recordYAxis).toHaveBeenLastCalledWith(
        expect.objectContaining({ padding: undefined }),
      );
    },
  );

  test("does not include total enrollment by default", async () => {
    render(
      <EnrollmentHistoryGraph
        data={enrollmentDataPointFixtures.cmpsc130aLectureOverTime}
      />,
    );

    expect(await screen.findByText("07609 - Section 0100")).toBeInTheDocument();
    expect(screen.queryByText("Total Enrollment")).not.toBeInTheDocument();
  });

  test("draws the markers of all sections at the same horizontal positions", () => {
    const { container } = render(
      <EnrollmentHistoryGraph
        data={enrollmentDataPointFixtures.cmpsc130aMultipleLecturesOverTime}
        includeTotalEnrollment
      />,
    );

    const markerPositions = Array.from(
      container.querySelectorAll(".recharts-line-dots"),
    ).map((line) =>
      Array.from(line.querySelectorAll(".recharts-line-dot")).map((dot) =>
        dot.getAttribute("cx"),
      ),
    );
    expect(markerPositions).toHaveLength(4); // three lectures and the total
    expect(new Set(markerPositions[0]).size).toBe(3); // three dates
    markerPositions.forEach((positions) =>
      expect(positions).toEqual(markerPositions[0]),
    );
  });

  test("renders multiple section lines and legend labels", async () => {
    const { container } = render(
      <EnrollmentHistoryGraph
        data={enrollmentDataPointFixtures.cmpsc130aMultipleSectionsOverTime}
        title="CMPSC 130A Section Enrollment Over Time"
        includeTotalEnrollment
      />,
    );

    expect(
      screen.getByText("CMPSC 130A Section Enrollment Over Time"),
    ).toBeInTheDocument();

    await waitFor(() => {
      expect(screen.getByText("07609 - Section 0100")).toBeInTheDocument();
      expect(screen.getByText("07617 - Section 0101")).toBeInTheDocument();
      expect(screen.getByText("07625 - Section 0102")).toBeInTheDocument();
      expect(screen.getByText("Total Enrollment")).toBeInTheDocument();
      expect(screen.queryByText(/Lecture capacity/)).not.toBeInTheDocument();
      expect(container.querySelectorAll(".recharts-line-curve")).toHaveLength(
        4,
      );
    });

    expect(
      container.querySelectorAll(".recharts-line-curve")[3],
    ).toHaveAttribute("stroke", "#dc3545");
  });
});
