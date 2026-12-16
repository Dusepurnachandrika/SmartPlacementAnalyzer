import { describe, expect, it } from "vitest";
import {
  buildExternalJobSearches,
  COMMON_JOB_ROLES,
  getSuggestedJobRoles,
  validateJobFinderCriteria,
} from "./jobFinder.js";

const criteria = {
  role: "Java Developer",
  location: "Bengaluru",
  experience: "fresher",
  workMode: "any",
};

describe("external job finder search links", () => {
  it("builds a search link for each supported platform", () => {
    const searches = buildExternalJobSearches(criteria);

    expect(searches.map(({ id }) => id)).toEqual([
      "naukri",
      "linkedin",
      "indeed",
      "foundit",
    ]);
    expect(searches.map(({ url }) => new URL(url).hostname)).toEqual([
      "www.naukri.com",
      "www.linkedin.com",
      "in.indeed.com",
      "www.foundit.in",
    ]);

    for (const { url } of searches) {
      expect(url).toMatch(/^https:/);
    }
  });

  it("encodes custom roles and locations as single search values", () => {
    const searches = buildExternalJobSearches({
      ...criteria,
      role: "Java & Spring Boot",
      location: "Bengaluru & Pune",
    });

    for (const { id, url } of searches) {
      const parsedUrl = new URL(url);
      const roleParameter = id === "linkedin"
        ? "keywords"
        : id === "indeed"
          ? "q"
          : id === "foundit"
            ? "query"
            : "keyword";
      const locationParameter = id === "indeed"
        ? "l"
        : id === "foundit"
          ? "locations"
          : "location";

      expect(parsedUrl.searchParams.get(roleParameter)).toBe("Java & Spring Boot Fresher");
      expect(parsedUrl.searchParams.get(locationParameter)).toBe("Bengaluru & Pune");
    }
  });

  it.each([
    ["0-1", "0–1 years"],
    ["1-2", "1–2 years"],
    ["internship", "Internship"],
  ])("includes the %s experience filter in every platform search", (experience, label) => {
    const searches = buildExternalJobSearches({ ...criteria, experience });
    const searchText = searches.map(({ url }) => {
      const parsedUrl = new URL(url);
      return [...parsedUrl.searchParams.values()].join(" ");
    }).join(" ");

    expect(searchText).toContain(label);
  });

  it("adds remote and on-site filters without adding a mode for Any", () => {
    const remoteSearches = buildExternalJobSearches({ ...criteria, workMode: "remote" });
    const onSiteSearches = buildExternalJobSearches({ ...criteria, workMode: "onsite" });
    const anySearches = buildExternalJobSearches(criteria);

    expect(new URL(remoteSearches[1].url).searchParams.get("f_WT")).toBe("2");
    expect(new URL(remoteSearches[2].url).searchParams.get("remotejob")).toBe("1");
    expect(new URL(onSiteSearches[1].url).searchParams.get("f_WT")).toBe("1");
    expect(new URL(onSiteSearches[2].url).searchParams.get("q")).toContain("On-site");
    expect(new URL(anySearches[1].url).searchParams.has("f_WT")).toBe(false);
  });

  it("suggests roles from the student's existing skills", () => {
    expect(getSuggestedJobRoles(["Java", "Spring Boot"])[0]).toBe("Java Backend Developer");
    expect(getSuggestedJobRoles(["Python", "SQL"])[0]).toBe("Python Developer");
    expect(getSuggestedJobRoles(["React", "Java"])[0]).toBe("Full Stack Developer");
    expect(getSuggestedJobRoles([])).toEqual(["Software Engineer"]);
  });

  it("offers the same 20 supported career roles as the roadmap", () => {
    expect(COMMON_JOB_ROLES).toHaveLength(20);
    expect(COMMON_JOB_ROLES).toEqual([
      "Java Backend Developer",
      "Python Developer",
      "Full Stack Developer",
      "Frontend Developer",
      "Backend Developer",
      "React Developer",
      "Android Developer",
      "iOS Developer",
      "Data Analyst",
      "Data Scientist",
      "Machine Learning Engineer",
      "AI Engineer",
      "DevOps Engineer",
      "Cloud Engineer",
      "Cybersecurity Analyst",
      "Software Engineer",
      "QA Automation Engineer",
      "Database Administrator",
      "Data Engineer",
      ".NET Developer",
    ]);
  });

  it.each([
    [{ ...criteria, role: "  " }, "target role"],
    [{ ...criteria, location: "" }, "location"],
    [{ ...criteria, role: "x".repeat(101) }, "100 characters"],
    [{ ...criteria, location: "x".repeat(81) }, "80 characters"],
    [{ ...criteria, role: "Java\nDeveloper" }, "invalid characters"],
    [{ ...criteria, experience: "senior" }, "experience filter"],
    [{ ...criteria, workMode: "hybrid" }, "work mode"],
  ])("rejects empty or invalid criteria %#", (invalidCriteria, message) => {
    expect(validateJobFinderCriteria(invalidCriteria)).toContain(message);
    expect(() => buildExternalJobSearches(invalidCriteria)).toThrow(message);
  });
});
