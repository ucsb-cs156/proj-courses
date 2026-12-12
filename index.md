{% comment %}
  The index page of every project repository's GitHub Pages site.  This is the
  only copy: workflows 01 and 04 of ucsb-cs156/workflows publish this folder
  (docs-index) to the gh-pages branch of the repository that calls them, so a
  change here reaches every site the next time workflow 01 runs there.
  125-test-docs-index-page.yml renders the page and checks its tables.
{% endcomment %}
<!-- markdownlint-disable MD033 MD041 -->
<!-- disabling MD033 allows inline html -->
<!-- disabling MD041 allows starting with something other than an H1 -->

<style>
table, th, td {
  border: 1px solid black;
  text-align: center;
  padding: 2px;
  border-collapse: collapse;
}
tbody tr:nth-child(even) {background-color: #f2f2f2;}
.badges img {vertical-align: middle;}
ul.badges {list-style: none; padding-left: 0;}
ul.badges li {margin: 4px 0;}
.closed-prs td:nth-child(1), .closed-prs td:nth-child(5) {white-space: nowrap;}
</style>

{% comment %}
  site.time is the time of the GitHub Pages build, which follows the push of
  workflow 01 or 04 to gh-pages within a minute or two (ucsb-cs156/workflows#92).
  Its time zone is the one in _config.yml.
{% endcomment %}
<p>Published {{ site.time | date: "%a %-d %b %Y, %H:%M %Z" }}. The badges on this page are live; everything else is as of that time.</p>

* Source Repo: <https://github.com/{{site.repo}}>
  * gh-pages branch: <https://github.com/{{site.repo}}/tree/gh-pages>
* Github Actions: <https://github.com/{{site.repo}}/actions>

{% comment %}
  How did the run behind each report end?  A workflow that publishes a report
  can put a file named report-result.json into the report's folder, with a
  short YAML header:

      ---
      report_result: passed       (or failed)
      report_written: true        (false: the run failed before it wrote a report)
      ---

  Because of that header, Jekyll treats the file as a page and reads the header,
  so the result is here in site.pages; it is the one thing about a report that
  this page can read, since of other files it only knows the names.  The file is
  published by the same commit as its report, and always under the same name,
  so a new result replaces the old one.  See ucsb-cs156/workflows#77.

  We collect the results once, as "|<folder>=<result>|", for example
  "|/prs/867/stryker/=passed|" or "|/stryker/=failed-no-report|".  The cells
  (see _includes) then do a cheap substring test.

  The header can also have the report's main number, report_score: 99.5 (a
  percentage; ucsb-cs156/workflows#96).  Those are collected the same way, as
  "|<folder>=<score>|", in report_scores; see _includes/result-mark.html.
{% endcomment %}
{%- assign report_results = "|" -%}
{%- assign report_scores = "|" -%}
{%- for p in site.pages -%}
  {%- if p.report_result -%}
    {%- capture report_results -%}{{ report_results }}{{ p.dir }}={{ p.report_result }}{%- if p.report_written == false -%}-no-report{%- endif -%}|{%- endcapture -%}
    {%- if p.report_score -%}
      {%- capture report_scores -%}{{ report_scores }}{{ p.dir }}={{ p.report_score }}|{%- endcapture -%}
    {%- endif -%}
  {%- endif -%}
{%- endfor %}

{% comment %}
  Which reports are actually published?  site.static_files lists every file on
  the gh-pages branch, and GitHub Pages rebuilds this page on every push to it,
  so this is always in step with what is there.  We collect the entry pages of
  the reports once; each table cell (see _includes/report-cell.html) then does
  a cheap substring test.  Every path is enclosed in "|" so that a test cannot
  match part of a longer path.
{% endcomment -%}
{%- assign index_pages = site.static_files | where: "name", "index.html" | map: "path" | join: "|" -%}
{%- assign mutation_pages = site.static_files | where: "name", "mutation.html" | map: "path" | join: "|" -%}
{%- assign build_pages = site.static_files | where: "name", "build.html" | map: "path" | join: "|" -%}
{%- assign published_reports = "|" | append: index_pages | append: "|" | append: mutation_pages | append: "|" | append: build_pages | append: "|" %}

{% comment %}
  The Storybooks that the site hosts itself (workflows 52 and 54,
  ucsb-cs156/workflows#119) have a column once the site has one: in the table for
  main when main has one, in the table for the pull requests when main or any pull
  request has one.

  A project gets those two workflows in the same change that makes Chromatic
  (workflow 55) start only by hand on a pull request.  So a site with such a
  Storybook says "not run yet" where a pull request has no Chromatic build, and
  any other site says "N/A", as before.
{% endcomment %}
{%- assign storybook_main = false -%}
{%- if published_reports contains "|/storybook/index.html|" -%}{%- assign storybook_main = true -%}{%- endif -%}
{%- assign storybook_prs = false -%}
{%- if published_reports contains "/storybook/index.html|" -%}{%- assign storybook_prs = true -%}{%- endif %}

## Status of main

{% comment %}
  Badges, which the reader's browser fetches each time the page is opened
  (ucsb-cs156/workflows#93).  The first four come from shields.io; check-runs
  counts the check runs of the newest commit on main, including those of
  GitHub Actions (github/checks-status does not see those, so it is not used).
  The list below them has GitHub's own badge for each workflow that runs on
  pushes to main: workflows 01 and 04 put that list into _config.yml as
  main_workflows (python/main_workflows.py).
{% endcomment %}
{%- assign gh = "https://github.com/" | append: site.repo -%}
{%- assign shields = "https://img.shields.io/github" %}
<p class="badges">
<a href="{{ gh }}/commits/main"><img alt="Checks of the newest commit on main" src="{{ shields }}/check-runs/{{ site.repo }}/main?label=main"></a>
<a href="{{ gh }}/commits/main"><img alt="Last commit to main" src="{{ shields }}/last-commit/{{ site.repo }}/main"></a>
<a href="{{ gh }}/pulls"><img alt="Number of open pull requests" src="{{ shields }}/issues-pr/{{ site.repo }}?label=open%20PRs"></a>
<a href="{{ gh }}/graphs/commit-activity"><img alt="Commits per week" src="{{ shields }}/commit-activity/w/{{ site.repo }}?label=commits"></a>
</p>

The first badge counts only the checks of the newest commit on main. A workflow
that did not run for that commit, because the commit did not touch its files,
is not counted, so the list below shows the last run of each workflow on main.

{% if site.main_workflows.size > 0 -%}
<details>
<summary>Last run of each workflow on main ({{ site.main_workflows.size }})</summary>
<ul class="badges">
{%- for wf in site.main_workflows %}
<li><a href="{{ gh }}/actions/workflows/{{ wf.file }}?query=branch%3Amain+event%3Apush"><img alt="Last run of {{ wf.name | escape }} on main" src="{{ gh }}/actions/workflows/{{ wf.file }}/badge.svg?branch=main&amp;event=push"></a></li>
{%- endfor %}
</ul>
</details>
{%- endif %}

## Documentation

<table>
<thead>
<tr>
<th colspan="1" style="text-align:center">Backend</th>
<th colspan="{% if storybook_main %}3{% else %}2{% endif %}" style="text-align:center">Frontend (Storybook/Chromatic)</th>
</tr>
</thead>
<tbody>
<tr>
{% include main-report-cell.html folder="javadoc" href="javadoc" label="javadoc" %}
{%- if storybook_main %}
{% include main-report-cell.html folder="storybook" href="storybook" label="storybook" %}
{% include main-report-cell.html folder="chromatic" href="chromatic" label="chromatic sb" %}
{%- else %}
{% include main-report-cell.html folder="chromatic" href="chromatic" label="storybook" %}
{%- endif %}
{% include main-report-cell.html folder="chromatic" href="chromatic/build.html" label="build info" %}
</tr>
</tbody>
</table>

{% comment %}
  The Accessibility column (ucsb-cs156/workflows#120) is only there when the
  site has a result of workflow 38: in the table for main when main has one, in
  the table for the pull requests when main or any pull request has one.  A
  project that does not run workflow 38 does not get a column of N/A.
{% endcomment %}
{%- assign accessibility_main = false -%}
{%- if report_results contains "|/accessibility/=" -%}{%- assign accessibility_main = true -%}{%- endif -%}
{%- assign accessibility_prs = false -%}
{%- if report_results contains "/accessibility/=" -%}{%- assign accessibility_prs = true -%}{%- endif %}

## Test Coverage

<table>
<thead>
<tr>
<th colspan="2" style="text-align:center">Backend</th>
<th colspan="{% if accessibility_main %}4{% else %}3{% endif %}" style="text-align:center">Frontend</th>
</tr>
<tr>
<th>Jacoco</th>
<th>Pitest</th>
<th>Coverage</th>
<th>Stryker</th>
<th>Storybook Coverage</th>
{%- if accessibility_main %}
<th>Accessibility</th>
{%- endif %}
</tr>
</thead>
<tbody>
<tr>
{% include main-report-cell.html folder="jacoco" href="jacoco" label="jacoco" %}
{% include main-report-cell.html folder="pitest" href="pitest" label="pitest" %}
{% include main-report-cell.html folder="coverage" href="coverage" label="coverage" %}
{% include main-report-cell.html folder="stryker" href="stryker/mutation.html" label="stryker" %}
{% include main-report-cell.html folder="storybook-coverage" href="storybook-coverage" label="Storybook Coverage" %}
{%- if accessibility_main %}
{% include main-report-cell.html folder="accessibility" href="accessibility" label="accessibility" %}
{%- endif %}
</tr>
</tbody>
</table>

## Open Pull Requests

### Status of pull requests

{% comment %}
  Live badges from shields.io for each open pull request (ucsb-cs156/workflows#94).
  label= (empty) leaves only the value; the column heading says what it is.
  Checks is by the head commit (headRefOid), which is the commit of the newest
  reports, since the page is published again on every push to a pull request.
  Behind main and Beyond main compare the branch with main both ways: the
  commits on main that the branch does not have, and the commits on the
  branch that main does not have (ucsb-cs156/workflows#112).  They need the
  branch to be in this repository, so a pull request from a fork gets a
  hyphen in both.
{% endcomment %}
{%- assign shields = "https://img.shields.io/github" %}
<table>
<thead>
<tr>
<th>PR</th>
<th>Title</th>
<th>Branch</th>
<th>Author</th>
<th>State</th>
<th>Checks</th>
<th>Behind main</th>
<th>Beyond main</th>
<th>Updated</th>
</tr>
</thead>
<tbody>
{% for pr in site.pull_requests %}
<tr>
<td><a href="{{pr.url}}">PR {{pr.number}}</a></td>
<td>{{pr.title | escape}}</td>
<td>{{pr.headRefName}}</td>
<td>{{pr.author.login}}</td>
<td><a href="{{pr.url}}"><img alt="State of PR {{pr.number}}" src="{{ shields }}/pulls/detail/state/{{ site.repo }}/{{ pr.number }}?label="></a></td>
<td><a href="{{pr.url}}/checks"><img alt="Checks of PR {{pr.number}}" src="{{ shields }}/check-runs/{{ site.repo }}/{{ pr.headRefOid }}?label="></a></td>
{% if pr.isCrossRepository -%}
<td title="The branch of this PR is in a fork, so this page cannot compare it with main.">-</td>
<td title="The branch of this PR is in a fork, so this page cannot compare it with main.">-</td>
{%- else -%}
<td><a href="https://github.com/{{ site.repo }}/compare/{{ pr.headRefName | uri_escape }}...main"><img alt="Commits on main that PR {{pr.number}} does not have" src="{{ shields }}/commits-difference/{{ site.repo }}?base={{ pr.headRefName | url_encode }}&amp;head=main&amp;label="></a></td>
<td><a href="https://github.com/{{ site.repo }}/compare/main...{{ pr.headRefName | uri_escape }}"><img alt="Commits in PR {{pr.number}} ({{ pr.headRefName | escape }}) that main does not have" src="{{ shields }}/commits-difference/{{ site.repo }}?base=main&amp;head={{ pr.headRefName | url_encode }}&amp;label="></a></td>
{%- endif %}
<td><a href="{{pr.url}}"><img alt="Last update of PR {{pr.number}}" src="{{ shields }}/pulls/detail/last-update/{{ site.repo }}/{{ pr.number }}?label="></a></td>
</tr>
{% endfor %}
</tbody>
</table>

State, Checks, Behind main, Beyond main and Updated are live, so they can be newer than the
rest of this page: a pull request merged since the page was published is still
listed, but its State already says merged.

In the two report tables below, a hyphen (**-**) means that the pull request does not touch that
part of the code, so no new report was generated for it; the report for the main
branch, in the tables above, still applies. **N/A** (not available) means that a
report is expected but has not been published: the workflow may still be running,
or it may have failed. {% if storybook_prs %}**Not run yet** means that Chromatic has not run on the
pull request: someone starts it by hand when the pull request is ready for code review
(see the notes at the end of this page).{% else %}(For the Storybook links it can also mean that no story is
affected by the pull request.){% endif %} Hovering over such a cell shows the same explanation.
For ✅ and ❌, see the notes at the end of this page.

### Documentation for PRs

<table>
<thead>
<tr>
<th colspan="3" style="text-align:center">Pull Request</th>
<th colspan="1" style="text-align:center">Backend</th>
<th colspan="{% if storybook_prs %}3{% else %}2{% endif %}" style="text-align:center">Frontend (Storybook/Chromatic)</th>
</tr>
<tr>
<th>PR</th>
<th>Branch</th>
<th>Author</th>
<th>Javadoc</th>
{%- if storybook_prs %}
<th>Storybook</th>
<th>Chromatic Storybook</th>
<th>Chromatic build info</th>
{%- else %}
<th>storybook</th>
<th>build info</th>
{%- endif %}
</tr>
</thead>
<tbody>
{% for pr in site.pull_requests %}
<tr>
<td><a href="{{pr.url}}">PR {{pr.number}}</a></td>
<td>{{pr.headRefName}}</td>
<td>{{pr.author.login}}</td>
{% include report-cell.html pr=pr file="javadoc/index.html" href="javadoc" label="javadoc" part="backend" touched=pr.backend %}
{%- if storybook_prs %}
{% include report-cell.html pr=pr file="storybook/index.html" href="storybook" label="storybook" part="frontend" touched=pr.frontend %}
{%- endif %}
{% include report-cell.html pr=pr file="chromatic/index.html" href="chromatic" label="chromatic sb" part="frontend" touched=pr.frontend by_hand=storybook_prs %}
{% include report-cell.html pr=pr file="chromatic/build.html" href="chromatic/build.html" label="build info" part="frontend" touched=pr.frontend by_hand=storybook_prs %}
</tr>
{% endfor %}
</tbody>
</table>

### Test Coverage for PRs

<table>
<thead>
<tr>
<th colspan="3" style="text-align:center">Pull Request</th>
<th colspan="2" style="text-align:center">Backend</th>
<th colspan="{% if accessibility_prs %}4{% else %}3{% endif %}" style="text-align:center">Frontend</th>
</tr>
<tr>
<th>PR</th>
<th>Branch</th>
<th>Author</th>
<th>Jacoco</th>
<th>Pitest</th>
<th>Coverage</th>
<th>Stryker</th>
<th>Storybook Coverage</th>
{%- if accessibility_prs %}
<th>Accessibility</th>
{%- endif %}
</tr>
</thead>
<tbody>
{% for pr in site.pull_requests %}
<tr>
<td><a href="{{pr.url}}">PR {{pr.number}}</a></td>
<td>{{pr.headRefName}}</td>
<td>{{pr.author.login}}</td>
{% include report-cell.html pr=pr file="jacoco/index.html" href="jacoco" label="jacoco" part="backend" touched=pr.backend %}
{% include report-cell.html pr=pr file="pitest/index.html" href="pitest" label="pitest" part="backend" touched=pr.backend %}
{% include report-cell.html pr=pr file="coverage/index.html" href="coverage" label="coverage" part="frontend" touched=pr.frontend %}
{% include report-cell.html pr=pr file="stryker/mutation.html" href="stryker/mutation.html" label="stryker" part="frontend source code (frontend/src)" touched=pr.frontendSrc %}
{% include report-cell.html pr=pr file="storybook-coverage/index.html" href="storybook-coverage" label="Storybook Coverage" part="frontend source code (frontend/src)" touched=pr.frontendSrc %}
{%- if accessibility_prs %}
{% include report-cell.html pr=pr file="accessibility/index.html" href="accessibility" label="accessibility" part="frontend" touched=pr.frontend %}
{%- endif %}
</tr>
{% endfor %}
</tbody>
</table>

## Recently Closed Pull Requests

{% comment %}
  The pull requests closed or merged in the last closed_pull_requests_days
  days whose reports are still on the site (ucsb-cs156/workflows#95).  Workflows
  01 and 04 put them into _config.yml as closed_pull_requests, newest first.
  Workflow 01 removes the folder prs/<number>/ of a pull request that many days
  after it was closed; once the folder is gone, the pull request is left out
  here by itself, since published_reports no longer has anything under it.
{% endcomment %}
{%- assign closed_shown = 0 -%}
{%- for pr in site.closed_pull_requests -%}
  {%- capture pr_folder -%}|/prs/{{ pr.number }}/{%- endcapture -%}
  {%- if published_reports contains pr_folder -%}{%- assign closed_shown = closed_shown | plus: 1 -%}{%- endif -%}
{%- endfor %}
{% if closed_shown > 0 -%}
The pull requests closed in the last {{ site.closed_pull_requests_days }} days whose
reports are still on this site.

<table class="closed-prs">
<thead>
<tr>
<th>PR</th>
<th>Title</th>
<th>Author</th>
<th>State</th>
<th>Closed</th>
<th>Reports still on this site</th>
</tr>
</thead>
<tbody>
{%- for pr in site.closed_pull_requests -%}
{%- capture pr_folder -%}|/prs/{{ pr.number }}/{%- endcapture -%}
{%- if published_reports contains pr_folder %}
<tr>
<td><a href="{{pr.url}}">PR {{pr.number}}</a></td>
<td>{{pr.title | escape}}</td>
<td>{{pr.author.login}}</td>
<td><a href="{{pr.url}}"><img alt="State of PR {{pr.number}}" src="https://img.shields.io/github/pulls/detail/state/{{ site.repo }}/{{ pr.number }}?label="></a></td>
<td>{{ pr.closedAt | date: "%a %-d %b %Y" }}</td>
<td>{% include closed-pr-reports.html number=pr.number %}</td>
</tr>
{%- endif -%}
{%- endfor %}
</tbody>
</table>
{%- else -%}
No pull request closed in the last {{ site.closed_pull_requests_days | default: 7 }} days has reports on this site.
{%- endif %}

## Notes

* The badges come from [shields.io](https://shields.io) and, for the workflows on main, from GitHub. Your browser fetches them each time the page is opened, so they are current, but a change can take a few minutes to show: each badge is cached for a short while.
* The **Checks** badge of a pull request is about the checks of its newest commit. A ✅ or ❌ after a report is about the run that made that report, which can be older, or part of a rebuild of the whole site, so the two can disagree.
* A ✅ or a ❌ after a link, in any of the tables, shows whether the run that made that report passed or failed. The number before it is the report's main figure: instruction coverage for jacoco, mutation coverage for pitest, statement coverage for coverage, the mutation score for stryker, and the share of components that have a story for Storybook Coverage. It is rounded to one decimal (for Storybook Coverage, to a whole percent), but never up to 100%. Storybook Coverage fails when it is below the minimum that the repository sets, if any. **N/A ❌** means that the latest run failed before it wrote a report. A link without a mark is a report whose workflow did not record how its run ended.
{%- if accessibility_prs %}
* The number for **Accessibility** is the share of the stories in this project's Storybook in which automated checks (axe-core) found no violation of [WCAG 2.1](https://www.w3.org/TR/WCAG21/), Levels A and AA, as a whole percent. The check fails when that is below the minimum that the repository sets, if any; so a ✅ can come with violations, which the report lists. Neither ✅ nor 100% shows that the application conforms to WCAG: automated checks find only some kinds of problems, and only in what has a story.
{%- endif %}
{%- if storybook_prs %}
* **Storybook** is the project's Storybook, built on every push and hosted on this site. **Chromatic** also compares a picture of each story with the previous one. It is billed by the picture, so on a pull request it runs only when someone starts it: when the pull request is ready for code review, and again if the frontend changes after that. To start it, open [workflow 55](https://github.com/{{site.repo}}/actions/workflows/55-chromatic-pr.yml), press **Run workflow**, choose **the branch of the pull request** (not main), and press the green button. The pull request then gets the label "Chromatic Has Run", and keeps it when more commits are pushed.
{%- endif %}
* If a cell in the PR tables says "N/A" when you expect a report, check that the appropriate [Github Actions](https://github.com/{{site.repo}}/actions) workflow completed successfully.
* You can also check the contents of the [gh-pages branch of this repo](https://github.com/{{site.repo}}/tree/gh-pages) to see whether it has the appropriate directory.
* A report that is linked for a PR may come from an earlier commit of that PR, if later commits did not touch that part of the code.
* Note that the pitest runs that are triggered by PRs and by workflow 2 compute
  incremental pitest results based on stored history.  It is rare, but this may
  occasionally be different from the results when doing a full pitest run from
  scratch, which is done every time a push is made to the main branch (for example,
  when merging a PR).
