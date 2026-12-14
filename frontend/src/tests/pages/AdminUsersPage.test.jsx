import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "react-query";
import { MemoryRouter } from "react-router-dom";
import axios from "axios";
import AxiosMockAdapter from "axios-mock-adapter";
import mockConsole from "tests/testutils/mockConsole";

import { apiCurrentUserFixtures } from "fixtures/currentUserFixtures";
import { systemInfoFixtures } from "fixtures/systemInfoFixtures";
import usersFixtures from "fixtures/usersFixtures";
import AdminUsersPage from "main/pages/Admin/AdminUsersPage";

describe("AdminUsersPage tests", () => {
  const axiosMock = new AxiosMockAdapter(axios);

  const testId = "UsersTable";

  beforeEach(() => {
    axiosMock.reset();
    axiosMock.resetHistory();
    axiosMock
      .onGet("/api/currentUser")
      .reply(200, apiCurrentUserFixtures.userOnly);
    axiosMock
      .onGet("/api/systemInfo")
      .reply(200, systemInfoFixtures.showingNeither);
  });

  test("renders without crashing on three users", async () => {
    const queryClient = new QueryClient();
    axiosMock.onGet("/api/admin/users").reply(200, {
      content: usersFixtures.threeUsers,
      totalPages: 2,
    });

    render(
      <QueryClientProvider client={queryClient}>
        <MemoryRouter>
          <AdminUsersPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByText("Users")).toBeInTheDocument();
    expect(
      await screen.findByTestId("UsersTable-cell-row-0-col-id"),
    ).toBeInTheDocument();

    expect(
      screen.getByTestId(`UsersTable-cell-row-0-col-id`),
    ).toHaveTextContent("1");
    expect(
      screen.getByTestId(`UsersTable-cell-row-0-col-givenName`),
    ).toHaveTextContent("Phill");
    expect(
      screen.getByTestId(`UsersTable-cell-row-0-col-familyName`),
    ).toHaveTextContent("Conrad");
    expect(
      screen.getByTestId(`UsersTable-cell-row-0-col-email`),
    ).toHaveTextContent("phtcon@ucsb.edu");
    expect(
      screen.getByTestId(`UsersTable-cell-row-0-col-admin`),
    ).toHaveTextContent("true");

    expect(screen.getByTestId("OurPagination-2")).toBeInTheDocument();

    const usersRequest = axiosMock.history.get.find(
      (request) => request.url === "/api/admin/users",
    );
    expect(usersRequest.params).toEqual({
      page: 0,
      pageSize: "10",
      sortField: "email",
      sortDirection: "ASC",
    });
  });

  test("clicking pagination requests the second page", async () => {
    const queryClient = new QueryClient();
    axiosMock.onGet("/api/admin/users").reply((config) => {
      if (config.params.page === 1) {
        return [
          200,
          {
            content: [usersFixtures.threeUsers[1]],
            totalPages: 2,
          },
        ];
      }

      return [
        200,
        {
          content: [usersFixtures.threeUsers[0]],
          totalPages: 2,
        },
      ];
    });

    render(
      <QueryClientProvider client={queryClient}>
        <MemoryRouter>
          <AdminUsersPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(
      await screen.findByTestId("UsersTable-cell-row-0-col-email"),
    ).toHaveTextContent("phtcon@ucsb.edu");

    fireEvent.click(screen.getByTestId("OurPagination-2"));

    await waitFor(() => {
      expect(
        screen.getByTestId("UsersTable-cell-row-0-col-email"),
      ).toHaveTextContent("pconrad.cis@gmail.com");
    });
    expect(screen.getByTestId("OurPagination-2").parentElement).toHaveClass(
      "active",
    );
    expect(screen.getByTestId("OurPagination-1").parentElement).not.toHaveClass(
      "active",
    );

    const usersRequests = axiosMock.history.get.filter(
      (request) => request.url === "/api/admin/users",
    );
    expect(usersRequests).toHaveLength(2);
    expect(usersRequests[1].params).toEqual({
      page: 1,
      pageSize: "10",
      sortField: "email",
      sortDirection: "ASC",
    });
  });

  test("reads pageSize, sortField, sortDirection from localStorage", async () => {
    const queryClient = new QueryClient();

    localStorage.setItem("UsersSearch.PageSize", "25");
    localStorage.setItem("UsersSearch.SortField", "familyName");
    localStorage.setItem("UsersSearch.SortDirection", "DESC");

    axiosMock.onGet("/api/admin/users").reply(200, {
      content: usersFixtures.threeUsers,
      totalPages: 2,
    });

    render(
      <QueryClientProvider client={queryClient}>
        <MemoryRouter>
          <AdminUsersPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByText("Users")).toBeInTheDocument();

    const usersRequest = axiosMock.history.get.find(
      (request) => request.url === "/api/admin/users",
    );
    expect(usersRequest.params).toEqual({
      page: 0,
      pageSize: "25",
      sortField: "familyName",
      sortDirection: "DESC",
    });

    localStorage.clear();
  });

  test("renders empty table when backend unavailable", async () => {
    const queryClient = new QueryClient();
    axiosMock.onGet("/api/admin/users").timeout();

    const restoreConsole = mockConsole();

    render(
      <QueryClientProvider client={queryClient}>
        <MemoryRouter>
          <AdminUsersPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );

    await waitFor(() => {
      expect(axiosMock.history.get.length).toBeGreaterThanOrEqual(1);
    });

    const errorMessage = console.error.mock.calls[0][0];
    expect(errorMessage).toMatch(
      "Error communicating with backend via GET on /api/admin/users",
    );
    restoreConsole();

    expect(
      screen.queryByTestId(`${testId}-cell-row-0-col-id`),
    ).not.toBeInTheDocument();
    expect(screen.queryByTestId("OurPagination-1")).not.toBeInTheDocument();
  });

  test("typing in the search bar queries the paged search endpoint", async () => {
    const queryClient = new QueryClient();
    axiosMock.onGet("/api/admin/users").reply(200, {
      content: usersFixtures.threeUsers,
      totalPages: 2,
    });
    axiosMock
      .onGet("/api/admin/users/q")
      .reply(200, { content: [usersFixtures.threeUsers[1]], totalPages: 3 });

    render(
      <QueryClientProvider client={queryClient}>
        <MemoryRouter>
          <AdminUsersPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByTestId("OurPagination-2")).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText("Search"), {
      target: { value: "  abc  " },
    });

    await waitFor(() =>
      expect(
        screen.getByTestId(`UsersTable-cell-row-0-col-email`),
      ).toHaveTextContent(usersFixtures.threeUsers[1].email),
    );
    expect(screen.queryByTestId("UsersTable-cell-row-1-col-id")).toBeNull();
    expect(screen.getByTestId("OurPagination-3")).toBeInTheDocument();

    const searchRequest = axiosMock.history.get.find(
      (request) => request.url === "/api/admin/users/q",
    );
    expect(searchRequest.params).toEqual({
      searchString: "abc",
      page: 0,
      pageSize: "10",
      sortField: "email",
      sortDirection: "ASC",
    });
  });

  test("clearing the search bar returns to the paged list", async () => {
    const queryClient = new QueryClient();
    axiosMock.onGet("/api/admin/users").reply(200, {
      content: usersFixtures.threeUsers,
      totalPages: 2,
    });
    axiosMock
      .onGet("/api/admin/users/q")
      .reply(200, { content: [usersFixtures.threeUsers[1]], totalPages: 3 });

    render(
      <QueryClientProvider client={queryClient}>
        <MemoryRouter>
          <AdminUsersPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );

    const search = await screen.findByLabelText("Search");
    fireEvent.change(search, { target: { value: "abc" } });
    await waitFor(() =>
      expect(screen.getByTestId("OurPagination-3")).toBeInTheDocument(),
    );

    fireEvent.change(search, { target: { value: "" } });
    await waitFor(() =>
      expect(screen.queryByTestId("OurPagination-3")).not.toBeInTheDocument(),
    );
    expect(screen.getByTestId("OurPagination-2")).toBeInTheDocument();
    expect(
      await screen.findByTestId("UsersTable-cell-row-2-col-id"),
    ).toBeInTheDocument();
  });

  test("keeps the current rows on screen while the next results load", async () => {
    const queryClient = new QueryClient();
    let sendSearchResults;
    axiosMock.onGet("/api/admin/users").reply(200, {
      content: usersFixtures.threeUsers,
      totalPages: 2,
    });
    axiosMock.onGet("/api/admin/users/q").reply(
      () =>
        new Promise((resolve) => {
          sendSearchResults = () =>
            resolve([
              200,
              { content: [usersFixtures.threeUsers[1]], totalPages: 1 },
            ]);
        }),
    );

    render(
      <QueryClientProvider client={queryClient}>
        <MemoryRouter>
          <AdminUsersPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );
    await screen.findByTestId("UsersTable-cell-row-2-col-id");

    fireEvent.change(screen.getByLabelText("Search"), {
      target: { value: "phillip" },
    });

    await waitFor(() => expect(sendSearchResults).toBeDefined());
    expect(
      screen.getByTestId("UsersTable-cell-row-2-col-id"),
    ).toBeInTheDocument();
    expect(screen.getByTestId("OurPagination-2")).toBeInTheDocument();

    sendSearchResults();

    await waitFor(() =>
      expect(
        screen.queryByTestId("UsersTable-cell-row-2-col-id"),
      ).not.toBeInTheDocument(),
    );
    expect(
      screen.getByTestId("UsersTable-cell-row-0-col-email"),
    ).toHaveTextContent("pconrad.cis@gmail.com");
    expect(screen.queryByTestId("OurPagination-2")).not.toBeInTheDocument();
  });

  test("searching from a later page starts at page 1, and paging works within the results", async () => {
    const queryClient = new QueryClient();
    axiosMock.onGet("/api/admin/users").reply(200, {
      content: usersFixtures.threeUsers,
      totalPages: 4,
    });
    axiosMock
      .onGet("/api/admin/users/q")
      .reply(200, { content: [usersFixtures.threeUsers[1]], totalPages: 3 });
    const lastSearchParams = () =>
      axiosMock.history.get
        .filter((request) => request.url === "/api/admin/users/q")
        .at(-1)?.params;

    render(
      <QueryClientProvider client={queryClient}>
        <MemoryRouter>
          <AdminUsersPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );
    fireEvent.click(await screen.findByTestId("OurPagination-4"));
    fireEvent.change(screen.getByLabelText("Search"), {
      target: { value: "conrad" },
    });

    await waitFor(() =>
      expect(lastSearchParams()).toMatchObject({
        searchString: "conrad",
        page: 0,
      }),
    );
    await waitFor(() =>
      expect(screen.queryByTestId("OurPagination-4")).not.toBeInTheDocument(),
    );

    fireEvent.click(screen.getByTestId("OurPagination-3"));

    await waitFor(() =>
      expect(lastSearchParams()).toMatchObject({
        searchString: "conrad",
        page: 2,
      }),
    );
    expect(screen.getByTestId("OurPagination-3").parentElement).toHaveClass(
      "active",
    );
  });
});
