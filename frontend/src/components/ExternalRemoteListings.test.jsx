import React from "react";
import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { describe, expect, it, vi } from "vitest";
import ExternalRemoteListings from "./ExternalRemoteListings.jsx";

function renderListings(props = {}) {
  globalThis.React = React;
  return renderToStaticMarkup(createElement(ExternalRemoteListings, {
    canSearch: true,
    isLoading: false,
    error: "",
    result: null,
    hasMore: false,
    onSearch: vi.fn(),
    onRetry: vi.fn(),
    onLoadMore: vi.fn(),
    ...props,
  }));
}

describe("Himalayas remote listings", () => {
  it("renders a credited listing and preserves the original application URL safely", () => {
    const markup = renderListings({
      result: {
        totalCount: 1,
        jobs: [{
          providerId: "stable-guid",
          title: "Remote Backend Engineer",
          company: "Example Co",
          applicationLink: "https://apply.example/jobs/1?ref=a%2Fb",
          source: "Himalayas",
          employmentType: "Full Time",
          seniority: ["Entry-level"],
          minSalary: 60000,
          maxSalary: 80000,
          currency: "USD",
          salaryPeriod: "annual",
          publishedAt: "2026-12-01T10:00:00Z",
          locationRestrictions: ["India"],
        }],
      },
    });

    expect(markup).toContain("Himalayas");
    expect(markup).toContain('href="https://himalayas.app/jobs"');
    expect(markup).toContain('target="_blank"');
    expect(markup).toContain('rel="noopener noreferrer"');
    expect(markup).toContain("Browse jobs on Himalayas");
    expect(markup).toContain("Remote Backend Engineer");
    expect(markup).toContain("Example Co");
    expect(markup).toContain("Entry-level");
    expect(markup).toContain("Full Time");
    expect(markup).toContain("Location restrictions");
    expect(markup).toContain('href="https://apply.example/jobs/1?ref=a%2Fb"');
    expect(markup).toContain('target="_blank"');
    expect(markup).toContain('rel="noopener noreferrer"');
    expect(markup).toContain("Apply Now");
  });

  it("renders loading, empty, and retryable error states", () => {
    expect(renderListings({ isLoading: true })).toContain("Loading remote listings from Himalayas...");
    expect(renderListings({ result: { totalCount: 0, jobs: [] } }))
      .toContain("No active remote listings matched these criteria.");

    const errorMarkup = renderListings({ error: "Himalayas is temporarily unavailable." });
    expect(errorMarkup).toContain('role="alert"');
    expect(errorMarkup).toContain("Himalayas is temporarily unavailable.");
    expect(errorMarkup).toContain("Retry");
  });

  it("omits unavailable fields and refuses unsafe application links", () => {
    const markup = renderListings({
      result: {
        totalCount: 1,
        jobs: [{
          providerId: "minimal",
          title: "Remote Developer",
          applicationLink: "javascript:alert(1)",
        }],
      },
    });

    expect(markup).toContain("Remote Developer");
    expect(markup).not.toContain("javascript:");
    expect(markup).not.toContain("undefined");
    expect(markup).not.toContain("Apply Now");
    expect(markup).not.toContain("Salary");
  });
});
