import { describe, expect, it } from "vitest";
import {
  buildExternalJobSearches,
  COMMON_JOB_ROLES,
  EXPERIENCE_FILTERS,
  getSuggestedJobRoles,
  toExperienceRequirement,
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
      "glassdoor",
      "internshala",
      "wellfound",
      "cutshort",
      "timesjobs",
      "shine",
    ]);
    expect(searches.map(({ url }) => new URL(url).hostname)).toEqual([
      "www.naukri.com",
      "www.linkedin.com",
      "in.indeed.com",
      "www.foundit.in",
      "www.glassdoor.co.in",
      "internshala.com",
      "wellfound.com",
      "cutshort.io",
      "www.timesjobs.com",
      "www.shine.com",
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
            : ["glassdoor", "shine"].includes(id)
              ? id === "glassdoor" ? "sc.keyword" : "q"
              : ["internshala", "wellfound"].includes(id)
                ? id === "internshala" ? "search" : "query"
                : ["cutshort", "timesjobs"].includes(id)
                  ? id === "cutshort" ? "search" : "txtKeywords"
                  : "keyword";
      const locationParameter = id === "indeed"
        ? "l"
        : id === "foundit"
          ? "locations"
            : id === "glassdoor"
              ? "locKeyword"
              : id === "timesjobs"
                ? "txtLocation"
                : id === "shine"
                  ? "loc"
                  : "location";

      expect(parsedUrl.searchParams.get(roleParameter)).toBe("Java & Spring Boot Fresher");
      expect(parsedUrl.searchParams.get(locationParameter)).toBe("Bengaluru & Pune");
    }
  });

  it.each([
    ["fresher", "Fresher"],
    ["experienced", "Experience required"],
  ])("includes the %s experience filter in every platform search", (experience, label) => {
    const searches = buildExternalJobSearches({ ...criteria, experience });
    const searchText = searches.map(({ url }) => {
      const parsedUrl = new URL(url);
      return [...parsedUrl.searchParams.values()].join(" ");
    }).join(" ");

    expect(searchText.toLowerCase()).toContain(label.toLowerCase());
  });

  it("only exposes experience options supported by backend filtering", () => {
    expect(EXPERIENCE_FILTERS.map(({ value }) => value)).toEqual([
      "any",
      "fresher",
      "experienced",
    ]);
    expect(toExperienceRequirement("any")).toBeUndefined();
    expect(toExperienceRequirement("fresher")).toBe("FRESHER");
    expect(toExperienceRequirement("experienced")).toBe("EXPERIENCED");
    expect(() => toExperienceRequirement("0-1")).toThrow("experience filter");
    expect(() => toExperienceRequirement("1-2")).toThrow("experience filter");
  });

  it("uses the opportunity-type filter for internships", () => {
    const searches = buildExternalJobSearches({
      ...criteria,
      opportunityType: "INTERNSHIP",
    });

    expect(searches.every(({ url }) =>
      [...new URL(url).searchParams.values()].join(" ").toLowerCase().includes("internship")
    )).toBe(true);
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

  it("includes internship, skills, hybrid mode, and company-type criteria in every search", () => {
    const searches = buildExternalJobSearches({
      ...criteria,
      opportunityType: "INTERNSHIP",
      companyCategory: "PRODUCT_BASED",
      skills: "Java, Spring Boot",
      workMode: "hybrid",
    });

    expect(searches).toHaveLength(10);
    for (const { id, url } of searches) {
      const parsed = new URL(url);
      const searchTerm = [...parsed.searchParams.values()].join(" ").toLowerCase();
      expect(searchTerm).toContain("internship");
      expect(searchTerm).toContain("java, spring boot");
      expect(searchTerm).toContain("product-based company");
      if (id === "linkedin") {
        expect(parsed.searchParams.get("f_WT")).toBe("3");
        expect(parsed.searchParams.get("f_E")).toBe("1");
      }
    }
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
    [{ ...criteria, workMode: "satellite" }, "work mode"],
    [{ ...criteria, companyCategory: "UNVERIFIED" }, "company type"],
    [{ ...criteria, skills: "x".repeat(201) }, "200 characters"],
  ])("rejects empty or invalid criteria %#", (invalidCriteria, message) => {
    expect(validateJobFinderCriteria(invalidCriteria)).toContain(message);
    expect(() => buildExternalJobSearches(invalidCriteria)).toThrow(message);
  });
});
