# Missing MongoDB course data

The four course-history search pages (course, instructor, building/classroom,
and title/description) and both CSV download filters check availability when
submitted. Live UCSB API searches are unchanged.

The UI sends a CSRF-protected `POST /api/public/course-data/ensure` with
`startQtr`, `endQtr`, and optional `subjectArea` independently of the original
search or download. Existing search response bodies and CSV files are unchanged.
CSV downloads wait for the availability request to settle before navigating. If
the request fails, the page reports the failure and still downloads existing data.
The availability response is a JSON array of user-facing warnings. A failed
availability request does not discard search results or promise that a load was
scheduled.

`CourseDataAvailabilityService` lists the requested quarters and subjects.
Quarters outside the range that the app offers (`START_QTR` through the end
quarter) are ignored. Without a subject filter, it uses the subject catalog,
including inactive subjects that may have historical courses. An unavailable
catalog is an error, not evidence of complete coverage.

`UpdateService.getLoadedSubjects` finds everything that has been loaded for
those quarters in one MongoDB query. Any recorded load, even an old one or one
with zero courses, counts as available. Empty search results never trigger jobs
by themselves. Data that front-page searches save in MongoDB does not count as
a load, because it covers only part of a subject.

The user sees at most two warnings per search: one for the quarters that are
being loaded, and one for any that could not be scheduled.

## One job per quarter

For each quarter with missing data, `CourseDataLoadService` starts one job that
loads the missing subjects, all levels. The job is named
`Load missing course data: CMPSC 20221` if one subject is missing, or
`Load missing course data: all subjects 20221` if more are.

There is one job per quarter, not one per subject, because a search with no
subject filter defaults to every quarter. On a server with little data loaded,
that is well over a thousand subject/quarter pairs, and the job queue holds 500
(`app.jobs.queue-capacity`). Front-page searches use the same queue to save
their results, and return an error when it is full.

A short READ_COMMITTED SQL transaction locks the subject rows with `FOR UPDATE`,
checks the job table and the update records again, and submits the job. The
library commits the queued row before asynchronous dispatch returns, so the next
lock holder can see it, including on another application instance. Subjects that
another of these jobs is already loading are left out. Completed, failed, and
cancelled jobs allow another attempt if data is still missing. If the job cannot
be queued, its row is marked `error` and the user gets a failure warning. No new
database tables or migrations are needed.

The duplicate guard covers these automatic requests. Administrative and
scheduled bulk update jobs may overlap with them; saving a section that already
exists updates it. Five minutes is an invitation to recheck, not a completion
guarantee: a search that is missing many quarters can take much longer.

The building-search form has a Refresh classrooms button. After a missing-data
update finishes, users can refresh the room options without changing their quarter,
building, or room selection or submitting another course search. This is an explicit
refresh, not background polling. Production startup and scheduled jobs are unchanged.

## Manual verification

1. With a populated subject catalog, search a known unloaded subject/quarter.
   Confirm that the warning identifies both, says to check back in 5 minutes,
   and that the jobs page shows a load for that subject and quarter.
2. Repeat from two browser sessions while the job is queued/running. Confirm
   that only one automatic job is created. For a search without a subject
   filter, check that there is one job for each quarter with missing data.
3. After successful completion, repeat the search. Confirm that results appear
   and the missing-data warning disappears. Search for a nonexistent course
   in this loaded pair and confirm that zero matches do not schedule a job.
4. Test a CSV download with the same filters. The download should retain its
   existing format while the page shows the availability warning.
5. Simulate an availability HTTP/network failure. Search results should still
   render, and the warning should say that checking/scheduling failed, without
   claiming that an update was scheduled.
6. On building search, submit an unloaded quarter, wait for the update, and click
   Refresh classrooms. Confirm newly loaded rooms appear with the filters intact.
