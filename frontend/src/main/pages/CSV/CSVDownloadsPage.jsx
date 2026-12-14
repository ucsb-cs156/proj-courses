import React, { useState } from "react";
import axios from "axios";
import BasicLayout from "main/layouts/BasicLayout/BasicLayout";
import { Accordion, Alert, Form, Button } from "react-bootstrap";
import SingleQuarterDropdown from "main/components/Quarters/SingleQuarterDropdown";
import SingleSubjectDropdown from "main/components/Subjects/SingleSubjectDropdown";
import SingleLevelDropdown from "main/components/Levels/SingleLevelDropdown";
import { useBackend } from "main/utils/useBackend";
import { useCourseDataAvailability } from "main/utils/useCourseSearchMutation";
import CourseDataWarnings from "main/components/Common/CourseDataWarnings";
import { useSystemInfo } from "main/utils/systemInfo";
import { quarterRange } from "main/utils/quarterUtilities";

// Stryker disable all : testing specific hard-coded dropdown options is just writing the code twice
const csvLevels = [
  ["U", "Undergraduate"],
  ["G", "Graduate"],
  ["A", "All"],
];
// Stryker restore all

const enrollmentQuarterControlId = "CSVDownloads.EnrollmentQuarter";

export default function CSVDownloadsPage({
  browserLocation = window.location,
}) {
  const { data: systemInfo, isPlaceholderData } = useSystemInfo();
  const availability = useCourseDataAvailability();

  // Stryker disable OptionalChaining
  const startQtr = systemInfo?.startQtrYYYYQ || "20211";
  const endQtr = systemInfo?.endQtrYYYYQ || "20214";
  // Stryker restore OptionalChaining
  const quarters = quarterRange(startQtr, endQtr);

  // Stryker disable all : hard to test internal React Query caching/configuration
  const {
    data: subjects,
    error: _error,
    status: _status,
  } = useBackend(
    ["/api/UCSBSubjects/all"],
    { method: "GET", url: "/api/UCSBSubjects/all" },
    [],
  );
  // Stryker restore all

  const [quarter, setQuarter] = useState(quarters[0].yyyyq);
  const [subjectArea, setSubjectArea] = useState(
    subjects[0]?.subjectCode || "ANTH",
  );
  const [level, setLevel] = useState("U");
  const [omitSections, setOmitSections] = useState(true);
  const [withTimeLocations, setWithTimeLocations] = useState(true);
  // Start from the quarter saved in localStorage (if any), so the selection
  // is restored after a page reload.
  const [enrollmentQuarter, setEnrollmentQuarter] = useState(
    () => localStorage.getItem(enrollmentQuarterControlId) || quarters[0].yyyyq,
  );
  const [isEnrollmentDownloading, setIsEnrollmentDownloading] = useState(false);
  const [enrollmentDownloadError, setEnrollmentDownloadError] = useState(null);

  // If the quarter isn't offered in the dropdown, use the first one that is.
  // Wait for the real range first: the placeholder range is short, and would
  // discard the saved quarter.
  if (
    !isPlaceholderData &&
    !quarters.some(({ yyyyq }) => yyyyq === enrollmentQuarter)
  ) {
    setEnrollmentQuarter(quarters[0].yyyyq);
  }

  const byQuarterUrl = `/api/courses/csv/quarter?yyyyq=${encodeURIComponent(quarter)}`;
  const byQuarterAndSubjectUrl =
    `/api/courses/csv/byQuarterAndSubjectArea?yyyyq=${encodeURIComponent(quarter)}` +
    `&subjectArea=${encodeURIComponent(subjectArea)}` +
    `&level=${encodeURIComponent(level)}` +
    `&omitSections=${omitSections}` +
    `&withTimeLocations=${withTimeLocations}`;

  const downloadCsv = (url) => {
    browserLocation.assign(url);
  };

  const ensureThenDownload = async (query, url) => {
    try {
      await availability.mutateAsync(query);
    } catch {
      // The availability alert reports failure; existing CSV data can still be downloaded.
    }
    downloadCsv(url);
  };

  const handleQuarterSubmit = (e) => {
    e.preventDefault();
    return ensureThenDownload(
      { startQtr: quarter, endQtr: quarter },
      byQuarterUrl,
    );
  };

  const handleQuarterSubjectSubmit = (e) => {
    e.preventDefault();
    return ensureThenDownload(
      { startQtr: quarter, endQtr: quarter, subjectArea },
      byQuarterAndSubjectUrl,
    );
  };

  const handleEnrollmentQuarterChange = (yyyyq) => {
    setEnrollmentQuarter(yyyyq);
    setEnrollmentDownloadError(null); // the message was about the previous quarter
  };

  const handleEnrollmentSubmit = async (e) => {
    e.preventDefault();
    setIsEnrollmentDownloading(true);
    setEnrollmentDownloadError(null);

    try {
      const { data, headers } = await axios.get("/api/enrollment/csv/quarter", {
        params: { yyyyq: enrollmentQuarter },
        responseType: "blob",
      });
      const mediaType = String(headers.get("content-type"))
        .split(";")[0]
        .trim()
        .toLowerCase();
      if (mediaType !== "text/csv") {
        throw new Error();
      }
      if (data.size === 0) {
        setEnrollmentDownloadError(
          "No enrollment data is available for the selected quarter.",
        );
        return;
      }

      const link = document.createElement("a");
      const objectUrl = URL.createObjectURL(data);
      try {
        link.href = objectUrl;
        link.download = `enrollment_${enrollmentQuarter}.csv`;
        document.body.appendChild(link);
        link.click();
      } finally {
        link.remove();
        URL.revokeObjectURL(objectUrl);
      }
    } catch {
      setEnrollmentDownloadError(
        "Unable to download enrollment CSV. Please try again.",
      );
    } finally {
      setIsEnrollmentDownloading(false);
    }
  };

  return (
    <BasicLayout>
      <div className="container mt-3">
        <h1>CSV Downloads</h1>
        <CourseDataWarnings availability={availability} />

        <Accordion defaultActiveKey="by-quarter" className="mt-3">
          {/* Download by Quarter */}
          <Accordion.Item eventKey="by-quarter">
            <Accordion.Header>
              Download all UCSB classes by Quarter
            </Accordion.Header>
            <Accordion.Body>
              <Form onSubmit={handleQuarterSubmit}>
                <div className="mb-3">
                  <SingleQuarterDropdown
                    quarters={quarters}
                    quarter={quarter}
                    setQuarter={setQuarter}
                    controlId="CSVDownloads.Quarter"
                  />
                </div>

                <Button
                  type="submit"
                  variant="primary"
                  disabled={availability.isLoading}
                >
                  Download CSV
                </Button>
              </Form>
            </Accordion.Body>
          </Accordion.Item>

          {/* Download by Quarter + Subject Area */}
          <Accordion.Item eventKey="by-quarter-and-subject-area">
            <Accordion.Header>
              Download all UCSB classes by Quarter and Subject Area
            </Accordion.Header>
            <Accordion.Body>
              <Form onSubmit={handleQuarterSubjectSubmit}>
                <div className="mb-3">
                  <SingleQuarterDropdown
                    quarters={quarters}
                    quarter={quarter}
                    setQuarter={setQuarter}
                    controlId="CSVDownloads.SubjectQuarter"
                  />
                </div>

                <div className="mb-3">
                  <SingleSubjectDropdown
                    subjects={subjects}
                    subject={subjectArea}
                    setSubject={setSubjectArea}
                    controlId="CSVDownloads.Subject"
                  />
                </div>

                <div className="mb-3">
                  <SingleLevelDropdown
                    levels={csvLevels}
                    level={level}
                    setLevel={setLevel}
                    controlId="CSVDownloads.Level"
                  />
                </div>

                <Form.Group
                  className="mb-3"
                  controlId="CSVDownloads.OmitSections"
                >
                  <Form.Check
                    type="checkbox"
                    label="Omit sections"
                    checked={omitSections}
                    onChange={(e) => setOmitSections(e.target.checked)}
                  />
                </Form.Group>

                <Form.Group
                  className="mb-3"
                  controlId="CSVDownloads.WithTimeLocations"
                >
                  <Form.Check
                    type="checkbox"
                    label="Only include courses with times or locations"
                    checked={withTimeLocations}
                    onChange={(e) => setWithTimeLocations(e.target.checked)}
                  />
                </Form.Group>

                <Button
                  type="submit"
                  variant="primary"
                  disabled={availability.isLoading}
                >
                  Download CSV
                </Button>
              </Form>
            </Accordion.Body>
          </Accordion.Item>

          {/* Download Enrollment Data by Quarter */}
          <Accordion.Item eventKey="enrollment-by-quarter">
            <Accordion.Header>
              Download enrollment data by Quarter
            </Accordion.Header>
            <Accordion.Body>
              <p>
                Download enrollment data for all UCSB sections in a quarter.
              </p>
              <Form
                onSubmit={handleEnrollmentSubmit}
                data-testid="CSVDownloads.EnrollmentForm"
              >
                <div className="mb-3">
                  <SingleQuarterDropdown
                    key={`${startQtr}-${endQtr}`}
                    quarters={quarters}
                    quarter={enrollmentQuarter}
                    setQuarter={handleEnrollmentQuarterChange}
                    controlId={enrollmentQuarterControlId}
                  />
                </div>
                <Button
                  type="submit"
                  variant="primary"
                  disabled={isEnrollmentDownloading}
                >
                  {isEnrollmentDownloading ? "Downloading..." : "Download CSV"}
                </Button>
              </Form>
              {enrollmentDownloadError && (
                <Alert variant="danger" className="mt-3 mb-0">
                  {enrollmentDownloadError}
                </Alert>
              )}
            </Accordion.Body>
          </Accordion.Item>
        </Accordion>
      </div>
    </BasicLayout>
  );
}
