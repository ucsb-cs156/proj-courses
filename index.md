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
  padding: 2px;
  border-collapse: collapse;
}
tbody tr:nth-child(even) {background-color: #f2f2f2;}
</style>

* Source Repo: <https://github.com/{{site.repo}}>
  * gh-pages branch: <https://github.com/{{site.repo}}/tree/gh-pages>
* Github Actions: <https://github.com/{{site.repo}}/actions>

## Documentation

<table>
<thead>
<tr>
<th colspan="1" style="text-align:center">Backend</th>
<th colspan="2" style="text-align:center">Frontend (Storybook/Chromatic)</th>
</tr>
</thead>
<tbody>
<tr>
<td><a href="javadoc">javadoc</a></td>
<td><a href="chromatic">storybook</a></td>
<td><a href="chromatic/build.html">build info</a></td>
</tr>
</tbody>
</table>

## Test Coverage

<table>
<thead>
<tr>
<th colspan="2" style="text-align:center">Backend</th>
<th colspan="3" style="text-align:center">Frontend</th>
</tr>
<tr>
<th>Jacoco</th>
<th>Pitest</th>
<th>Coverage</th>
<th>Stryker</th>
<th>Storybook Coverage</th>
</tr>
</thead>
<tbody>
<tr>
<td><a href="jacoco">jacoco</a></td>
<td><a href="pitest">pitest</a></td>
<td><a href="coverage">coverage</a></td>
<td><a href="stryker/mutation.html">stryker</a></td>
<td><a href="storybook-coverage">Storybook Coverage</a></td>
</tr>
</tbody>
</table>

## Open Pull Requests

{% comment %}
  Which reports are actually published?  site.static_files lists every file on
  the gh-pages branch, and GitHub Pages rebuilds this page on every push to it,
  so this is always in step with what is there.  We collect the entry pages of
  the reports once; each table cell (see _includes/report-cell.html) then does
  a cheap substring test.  Every path is enclosed in "|" so that a test cannot
  match part of a longer path.
{% endcomment %}
{% assign index_pages = site.static_files | where: "name", "index.html" | map: "path" | join: "|" %}
{% assign mutation_pages = site.static_files | where: "name", "mutation.html" | map: "path" | join: "|" %}
{% assign build_pages = site.static_files | where: "name", "build.html" | map: "path" | join: "|" %}
{% assign published_reports = "|" | append: index_pages | append: "|" | append: mutation_pages | append: "|" | append: build_pages | append: "|" %}

In these tables, **unchanged** means that the pull request does not touch that
part of the code, so no report was made for it; the link goes to the report for
the main branch. **N/A** (not available) means that a report is expected but has not
been published: the workflow may still be running, or it may have failed. (For
the Storybook links it can also mean that no story is affected by the pull request.)

### Documentation for PRs

<table>
<thead>
<tr>
<th colspan="3" style="text-align:center">Pull Request</th>
<th colspan="1" style="text-align:center">Backend</th>
<th colspan="2" style="text-align:center">Frontend (Storybook/Chromatic)</th>
</tr>
<tr>
<th>PR</th>
<th>Branch</th>
<th>Author</th>
<th>Javadoc</th>
<th>storybook</th>
<th>build info</th>
</tr>
</thead>
<tbody>
{% for pr in site.pull_requests %}
<tr>
<td><a href="{{pr.url}}">PR {{pr.number}}</a></td>
<td>{{pr.headRefName}}</td>
<td>{{pr.author.login}}</td>
<td>{% include report-cell.html pr=pr file="javadoc/index.html" href="javadoc" label="javadoc" main="javadoc" part="backend" touched=pr.backend %}</td>
<td>{% include report-cell.html pr=pr file="chromatic/index.html" href="chromatic" label="chromatic sb" main="chromatic" part="frontend" touched=pr.frontend %}</td>
<td>{% include report-cell.html pr=pr file="chromatic/build.html" href="chromatic/build.html" label="build info" main="chromatic/build.html" part="frontend" touched=pr.frontend %}</td>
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
<th colspan="3" style="text-align:center">Frontend</th>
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
</tr>
</thead>
<tbody>
{% for pr in site.pull_requests %}
<tr>
<td><a href="{{pr.url}}">PR {{pr.number}}</a></td>
<td>{{pr.headRefName}}</td>
<td>{{pr.author.login}}</td>
<td>{% include report-cell.html pr=pr file="jacoco/index.html" href="jacoco" label="jacoco" main="jacoco" part="backend" touched=pr.backend %}</td>
<td>{% include report-cell.html pr=pr file="pitest/index.html" href="pitest" label="pitest" main="pitest" part="backend" touched=pr.backend %}</td>
<td>{% include report-cell.html pr=pr file="coverage/index.html" href="coverage" label="coverage" main="coverage" part="frontend" touched=pr.frontend %}</td>
<td>{% include report-cell.html pr=pr file="stryker/mutation.html" href="stryker/mutation.html" label="stryker" main="stryker/mutation.html" part="frontend source code (frontend/src)" touched=pr.frontendSrc %}</td>
<td>{% include report-cell.html pr=pr file="storybook-coverage/index.html" href="storybook-coverage" label="Storybook Coverage" main="storybook-coverage" part="frontend source code (frontend/src)" touched=pr.frontendSrc %}</td>
</tr>
{% endfor %}
</tbody>
</table>

## Notes

* If a cell in the PR tables says "N/A" when you expect a report, check that the appropriate [Github Actions](https://github.com/{{site.repo}}/actions) workflow completed successfully.
* You can also check the contents of the [gh-pages branch of this repo](https://github.com/{{site.repo}}/tree/gh-pages) to see whether it has the appropriate directory.
* A report that is linked for a PR may come from an earlier commit of that PR, if later commits did not touch that part of the code.
* Note that the pitest runs that are triggered by PRs and by workflow 2 compute
  incremental pitest results based on stored history.  It is rare, but this may
  occasionally be different from the results when doing a full pitest run from
  scratch, which is done every time a push is made to the main branch (for example,
  when merging a PR).
