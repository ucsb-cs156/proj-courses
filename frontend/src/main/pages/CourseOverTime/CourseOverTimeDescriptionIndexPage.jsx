import { useState } from "react";
import BasicLayout from "main/layouts/BasicLayout/BasicLayout";
import CourseOverTimeDescriptionSearchForm from "main/components/BasicCourseSearch/CourseOverTimeDescriptionSearchForm";
import SectionsTable from "main/components/Sections/SectionsTable";
import { useCourseSearchMutation } from "main/utils/useCourseSearchMutation";
import CourseDataWarnings from "main/components/Common/CourseDataWarnings";

export default function CourseOverTimeDescriptionIndexPage() {
  const [courseJSON, setCourseJSON] = useState([]);
  const [hasSearched, setHasSearched] = useState(false);

  const objectToAxiosParams = (query) => ({
    url: "/api/public/description/search",
    params: {
      startQtr: query.startQuarter,
      endQtr: query.endQuarter,
      searchTerms: query.searchTerms,
      lectureOnly: query.lectureOnly,
    },
  });

  const onSuccess = (courses) => {
    setCourseJSON(courses);
    setHasSearched(true);
  };

  const mutation = useCourseSearchMutation(
    objectToAxiosParams,
    { onSuccess },
    [],
  );

  async function fetchCourseOverTimeJSON(_event, query) {
    mutation.mutate(query);
  }

  return (
    <BasicLayout>
      <div className="pt-2">
        <CourseDataWarnings availability={mutation.availability} />
        <h5>UCSB Course Description Search</h5>
        <p>
          Search for courses by entering terms that will be searched in the
          course title and description across a range of quarters.
        </p>
        <CourseOverTimeDescriptionSearchForm
          fetchJSON={fetchCourseOverTimeJSON}
        />
        {mutation.isLoading && (
          <div className="text-center">Loading courses...</div>
        )}
        {!mutation.isLoading && hasSearched && courseJSON.length === 0 && (
          <div className="text-center mt-3">
            <p>No courses were found with the specified criteria.</p>
          </div>
        )}
        {!mutation.isLoading && courseJSON.length > 0 && (
          <SectionsTable sections={courseJSON} schedules={[]} showSession />
        )}
      </div>
    </BasicLayout>
  );
}
