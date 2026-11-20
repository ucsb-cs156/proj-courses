import React from "react";

import AdminUsersPage from "main/pages/Admin/AdminUsersPage";

import { toast } from "react-toastify";
import { http, HttpResponse } from "msw";
import usersFixtures from "fixtures/usersFixtures";
import { systemInfoFixtures } from "fixtures/systemInfoFixtures";
import { apiCurrentUserFixtures } from "fixtures/currentUserFixtures";

export default {
  title: "pages/Admin/AdminUsersPage",
  component: AdminUsersPage,
};

const Template = () => <AdminUsersPage />;

export const Default = Template.bind({});
Default.parameters = {
  msw: [
    http.get("/api/admin/users", () => {
      return HttpResponse.json(
        {
          content: usersFixtures.threeUsers,
          totalPages: 2,
        },
        {
          status: 200,
        },
      );
    }),
    http.get("/api/admin/users/q", ({ request }) => {
      const searchString = new URL(request.url).searchParams
        .get("searchString")
        .toLowerCase();
      const matches = usersFixtures.threeUsers.filter((user) =>
        `${user.email} ${user.fullName}`.toLowerCase().includes(searchString),
      );
      return HttpResponse.json(
        {
          content: matches,
          totalPages: matches.length === 0 ? 0 : 1,
        },
        {
          status: 200,
        },
      );
    }),
    http.get("/api/systemInfo", () => {
      return HttpResponse.json(systemInfoFixtures.showingBoth, {
        status: 200,
      });
    }),
    http.get("/api/currentUser", () => {
      return HttpResponse.json(apiCurrentUserFixtures.adminUser, {
        status: 200,
      });
    }),
    http.post("/logout", ({ request }) => {
      toast(`Generated: ${request.method} ${request.url}`);
      return HttpResponse.json(
        {},
        {
          status: 200,
        },
      );
    }),
  ],
};
