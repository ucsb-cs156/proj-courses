import { render, screen } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "react-query";
import { MemoryRouter } from "react-router-dom";
import axios from "axios";
import AxiosMockAdapter from "axios-mock-adapter";

import DeveloperPage from "main/pages/DeveloperPage";
import { systemInfoFixtures } from "fixtures/systemInfoFixtures";
import { apiCurrentUserFixtures } from "fixtures/currentUserFixtures";

describe("DeveloperPage tests", () => {
  let queryClient;
  const axiosMock = new AxiosMockAdapter(axios);

  beforeEach(() => {
    queryClient = new QueryClient();
    axiosMock.reset();
    axiosMock.resetHistory();
    axiosMock
      .onGet("/api/currentUser")
      .reply(200, apiCurrentUserFixtures.userOnly);
    axiosMock
      .onGet("/api/systemInfo")
      .reply(200, systemInfoFixtures.showingNeither);
  });

  test("renders without crashing", async () => {
    render(
      <QueryClientProvider client={queryClient}>
        <MemoryRouter>
          <DeveloperPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );
    expect(
      await screen.findByText("Developer Information"),
    ).toBeInTheDocument();
    expect(
      await screen.findByText("Current Deployed Branch"),
    ).toBeInTheDocument();
    expect(await screen.findByText("Backend Endpoints")).toBeInTheDocument();
    expect(await screen.findByText("System Info")).toBeInTheDocument();
    expect(await screen.findByText("mocklink")).toBeInTheDocument();
    expect(await screen.findByText("abc123")).toBeInTheDocument();
    expect(
      await screen.findByText("This is a mock commit message"),
    ).toBeInTheDocument();
    expect(
      screen.getByText(
        /dokku config:set my-deployment SOURCE_REPO=https:\/\/github\.com\/ucsb-cs156-s26\/proj-courses-s26-17/,
      ),
    ).toBeInTheDocument();

    // The Swagger link is always shown, even when showSwaggerUILink is false (as it is by
    // default in production).  The H2 console link is shown only when the console is enabled.
    expect(screen.getByTestId("developer-swagger-link")).toHaveAttribute(
      "href",
      "/swagger-ui/index.html",
    );
    expect(
      screen.queryByTestId("developer-h2-console-link"),
    ).not.toBeInTheDocument();
  });

  test("renders the h2 console link when it is enabled", async () => {
    axiosMock
      .onGet("/api/systemInfo")
      .reply(200, systemInfoFixtures.showingBoth);
    render(
      <QueryClientProvider client={queryClient}>
        <MemoryRouter>
          <DeveloperPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );
    expect(
      await screen.findByTestId("developer-h2-console-link"),
    ).toBeInTheDocument();
    expect(screen.getByTestId("developer-swagger-link")).toBeInTheDocument();
  });
});
