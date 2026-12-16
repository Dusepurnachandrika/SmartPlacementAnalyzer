import React from "react";
import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { describe, expect, it } from "vitest";
import AdminApplicationsPage from "./AdminApplicationsPage.jsx";

describe("admin application review guidance", () => {
  it("states that both pending and applied applications are reviewable", () => {
    globalThis.React = React;
    const markup = renderToStaticMarkup(createElement(AdminApplicationsPage));

    expect(markup).toContain("PENDING or APPLIED applications can be changed");
    expect(markup).not.toContain("Only PENDING applications can be changed");
  });
});
