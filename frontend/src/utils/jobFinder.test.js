import { describe, expect, it } from "vitest";
import {
  buildExternalJobSearches,
  COMMON_JOB_ROLES,
  EXPERIENCE_FILTERS,
  getSuggestedJobRoles,
  toExperienceRequirement,
  toOpportunityType,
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
      if (["naukri", "internshala", "shine"].includes(id)) {
        expect(parsedUrl.pathname.toLowerCase()).toContain("java");
        expect(parsedUrl.pathname.toLowerCase()).toContain("bengaluru-pune");
        if (id === "internshala") {
          expect(parsedUrl.pathname).toContain("/fresher-jobs/java-spring-boot-jobs-in-bengaluru-pune/");
        }
        continue;
      }
      if (id === "wellfound") {
        expect(parsedUrl.pathname).toBe("/jobs");
        expect(parsedUrl.search).toBe("");
        continue;
      }
      const roleParameter = id === "linkedin"
        ? "keywords"
        : id === "indeed"
          ? "q"
          : id === "foundit"
            ? "query"
            : ["glassdoor", "shine"].includes(id)
              ? id === "glassdoor" ? "sc.keyword" : "q"
              : ["cutshort", "wellfound"].includes(id)
                ? "query"
                : id === "timesjobs"
                  ? "txtKeywords"
                  : "keyword";
      const locationParameter = id === "indeed"
        ? "l"
        : id === "foundit"
          ? "locations"
            : id === "glassdoor"
              ? "locKeyword"
              : id === "timesjobs"
                ? "txtLocation"
                : id === "cutshort"
                  ? "location"
                  : "location";

      expect(parsedUrl.searchParams.get(roleParameter)).toContain("Java & Spring Boot");
      expect(parsedUrl.searchParams.get(roleParameter).toLowerCase()).toContain("fresher");
      expect(parsedUrl.searchParams.get(locationParameter)).toBe("Bengaluru & Pune");
    }
  });

  it.each([
    ["fresher", "fresher"],
    ["experienced", "experience required"],
  ])("includes the %s experience filter in every platform search", (experience, term) => {
    const searches = buildExternalJobSearches({ ...criteria, experience });
    const searchText = searches.map(({ url }) => {
      const parsedUrl = new URL(url);
      return `${parsedUrl.pathname} ${[...parsedUrl.searchParams.values()].join(" ")}`;
    }).join(" ");

    expect(searchText.toLowerCase()).toContain(term);
  });

  it("maps experience preferences to exact internal filters without conflating ranges", () => {
    expect(EXPERIENCE_FILTERS.map(({ value }) => value)).toEqual([
      "any",
      "internship",
      "fresher",
      "entry-level",
      "experienced",
    ]);
    expect(EXPERIENCE_FILTERS.slice(1, 4).map(({ label }) => label)).toEqual([
      "Internship",
      "Fresher / 0 years",
      "Entry-level / 0–1 years",
    ]);
    expect(toExperienceRequirement("any")).toBeUndefined();
    expect(toExperienceRequirement("internship")).toBeUndefined();
    expect(toExperienceRequirement("fresher")).toBe("FRESHER");
    expect(toExperienceRequirement("entry-level")).toBe("ENTRY_LEVEL");
    expect(toExperienceRequirement("experienced")).toBe("EXPERIENCED");
    expect(toOpportunityType("internship", "JOB")).toBe("INTERNSHIP");
    expect(toOpportunityType("fresher", "JOB")).toBe("JOB");
    expect(toOpportunityType("fresher", "any")).toBeUndefined();
    expect(toExperienceRequirement("fresher", "INTERNSHIP")).toBeUndefined();
    expect(toOpportunityType("fresher", "INTERNSHIP")).toBe("INTERNSHIP");
    expect(() => toExperienceRequirement("0-1")).toThrow("experience filter");
  });

  it("uses explicit fresher and entry-level search terms plus supported low-experience filters", () => {
    const fresherSearches = buildExternalJobSearches(criteria);
    const linkedin = new URL(fresherSearches.find(({ id }) => id === "linkedin").url);
    const indeed = new URL(fresherSearches.find(({ id }) => id === "indeed").url);
    const linkedinKeywords = linkedin.searchParams.get("keywords").toLowerCase();
    const indeedQuery = indeed.searchParams.get("q").toLowerCase();

    for (const term of [
      "fresher",
      '"entry level"',
      '"0 years experience"',
      '"graduate trainee"',
      '"graduate engineer trainee"',
      '"associate engineer"',
    ]) {
      expect(linkedinKeywords).toContain(term);
      expect(indeedQuery).toContain(term);
    }
    for (const term of ["senior", "lead", "manager", '"5+ years"', '"5 years"']) {
      expect(linkedinKeywords).toContain(`not ${term}`);
      expect(indeedQuery).toContain(`-${term}`);
    }
    expect(linkedin.searchParams.get("f_E")).toBe("2");
    expect(indeed.searchParams.get("explvl")).toBe("entry_level");

    const entryLevelSearches = buildExternalJobSearches({
      ...criteria,
      experience: "entry-level",
    });
    const entryLevelLinkedIn = new URL(entryLevelSearches[1].url);
    const entryLevelIndeed = new URL(entryLevelSearches[2].url);
    expect(entryLevelLinkedIn.searchParams.get("keywords")).toContain('"0-1 years"');
    expect(entryLevelIndeed.searchParams.get("q")).toContain('"0-1 years"');
    expect(entryLevelLinkedIn.searchParams.get("f_E")).toBe("2");
    expect(entryLevelIndeed.searchParams.get("explvl")).toBe("entry_level");
  });

  it("prioritizes internship searches using platform-specific filters", () => {
    const searches = buildExternalJobSearches({
      ...criteria,
      experience: "internship",
      opportunityType: "JOB",
    });
    const byId = Object.fromEntries(searches.map(({ id, url }) => [id, new URL(url)]));

    expect(searches).toHaveLength(10);
    expect(byId.naukri.pathname).toContain("internship");
    expect(byId.linkedin.searchParams.get("f_JT")).toBe("I");
    expect(byId.linkedin.searchParams.has("f_E")).toBe(false);
    expect(byId.indeed.searchParams.get("jt")).toBe("internship");
    expect(byId.indeed.searchParams.has("explvl")).toBe(false);
    for (const term of [
      byId.linkedin.searchParams.get("keywords"),
      byId.indeed.searchParams.get("q"),
      byId.foundit.searchParams.get("query"),
      byId.glassdoor.searchParams.get("sc.keyword"),
      byId.cutshort.searchParams.get("query"),
      byId.timesjobs.searchParams.get("txtKeywords"),
      byId.naukri.pathname,
      byId.shine.pathname,
    ]) {
      expect(term.toLowerCase()).toContain("internship");
      expect(term.toLowerCase()).not.toContain("fresher");
      expect(term.toLowerCase()).not.toContain("entry level");
      expect(term.toLowerCase()).not.toContain("0-1 years");
    }
    expect(byId.naukri.pathname).toBe("/java-developer-internship-jobs-in-bengaluru");
    expect(byId.shine.pathname).toBe("/job-search/java-developer-internship-jobs-in-bengaluru");
    expect(byId.internshala.pathname).toContain("/internships/java-developer-internship-in-bengaluru/");
    expect(byId.internshala.search).toBe("");
    expect(byId.wellfound.search).toBe("");
  });

  it("uses each platform's current search path and criteria parameters", () => {
    const searches = buildExternalJobSearches(criteria);
    const byId = Object.fromEntries(searches.map(({ id, url }) => [id, new URL(url)]));

    expect(byId.naukri.pathname).toBe("/java-developer-fresher-jobs-in-bengaluru");
    expect(byId.naukri.search).toBe("");
    expect(byId.linkedin.pathname).toBe("/jobs/search/");
    expect(byId.linkedin.searchParams.has("keywords")).toBe(true);
    expect(byId.linkedin.searchParams.get("f_E")).toBe("2");
    expect(byId.indeed.pathname).toBe("/jobs");
    expect(byId.indeed.searchParams.get("explvl")).toBe("entry_level");
    expect(byId.foundit.pathname).toBe("/srp/results");
    expect(byId.foundit.searchParams.has("query")).toBe(true);
    expect(byId.foundit.searchParams.has("locations")).toBe(true);
    expect(byId.glassdoor.pathname).toBe("/Job/jobs.htm");
    expect(byId.glassdoor.searchParams.has("sc.keyword")).toBe(true);
    expect(byId.glassdoor.searchParams.has("locKeyword")).toBe(true);
    expect(byId.internshala.pathname).toBe(
      "/fresher-jobs/java-developer-jobs-in-bengaluru/",
    );
    expect(byId.internshala.search).toBe("");
    expect(byId.wellfound.pathname).toBe("/jobs");
    expect(byId.wellfound.search).toBe("");
    expect(byId.cutshort.pathname).toBe("/search-jobs");
    expect(byId.cutshort.searchParams.has("query")).toBe(true);
    expect(byId.cutshort.searchParams.has("location")).toBe(true);
    expect(byId.timesjobs.pathname).toBe("/job-search");
    expect(byId.timesjobs.searchParams.has("txtKeywords")).toBe(true);
    expect(byId.timesjobs.searchParams.has("txtLocation")).toBe(true);
    expect(byId.shine.pathname).toBe("/job-search/java-developer-fresher-jobs-in-bengaluru");
    expect(byId.shine.search).toBe("");
    expect(searches.find(({ id }) => id === "wellfound").criteriaNote).toContain("no search prefill was verified");
    expect(searches.find(({ id }) => id === "internshala").criteriaNote).toContain("other filters");
  });

  it("does not apply Boolean operators or senior exclusions to platforms without configured support", () => {
    const searches = buildExternalJobSearches(criteria);
    const naukri = new URL(searches[0].url);
    const foundit = new URL(searches[3].url);
    const cutshort = new URL(searches[7].url);
    const shine = new URL(searches[9].url);

    expect(naukri.search).toBe("");
    expect(naukri.pathname).toContain("fresher");
    expect(foundit.searchParams.get("query")).toBe("Java Developer fresher");
    expect(foundit.searchParams.get("query")).not.toContain("NOT senior");
    expect(cutshort.pathname).toBe("/search-jobs");
    expect(cutshort.searchParams.get("query")).toBe("Java Developer fresher");
    expect(cutshort.searchParams.get("location")).toBe("Bengaluru");
    expect(shine.pathname).toBe("/job-search/java-developer-fresher-jobs-in-bengaluru");
    expect(shine.search).toBe("");
    expect(searches.find(({ id }) => id === "wellfound").criteriaNote)
      .toContain("no search prefill was verified");
  });

  it("uses the opportunity-type filter for internships", () => {
    const searches = buildExternalJobSearches({
      ...criteria,
      opportunityType: "INTERNSHIP",
    });

    expect(searches.every(({ id, url }) =>
      id === "wellfound" ||
      `${new URL(url).pathname} ${[...new URL(url).searchParams.values()].join(" ")}`
        .toLowerCase()
        .includes("internship")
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
      const searchTerm = ["naukri", "internshala", "shine"].includes(id)
        ? parsed.pathname.toLowerCase()
        : [...parsed.searchParams.values()].join(" ").toLowerCase();
      if (id === "wellfound") {
        expect(parsed.search).toBe("");
        continue;
      }
      expect(searchTerm).toContain("internship");
      expect(searchTerm).toContain(["naukri", "internshala", "shine"].includes(id)
        ? "java"
        : "java, spring boot");
      if (id !== "internshala") {
        expect(searchTerm).toContain(["naukri", "shine"].includes(id)
          ? "product-based-company"
          : "product-based company");
      }
      if (id === "linkedin") {
        expect(parsed.searchParams.get("f_WT")).toBe("3");
        expect(parsed.searchParams.get("f_JT")).toBe("I");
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
