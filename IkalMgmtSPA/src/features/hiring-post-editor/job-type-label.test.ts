import { describe, expect, it } from "vitest";

import { hiringJobTypeLabel } from "./job-type-label";

describe("hiring job type labels", () => {
  it.each([
    ["FULL_TIME", "Full-time", "دوام كامل"],
    ["PART_TIME", "Part-time", "دوام جزئي"],
    ["CONTRACT", "Contract", "عقد"],
    ["INTERNSHIP", "Internship", "تدريب"],
    ["TEMPORARY", "Temporary", "مؤقت"],
  ] as const)(
    "keeps %s canonical while localizing its label",
    (jobType, english, arabic) => {
      expect(hiringJobTypeLabel(jobType, "en")).toBe(english);
      expect(hiringJobTypeLabel(jobType, "ar")).toBe(arabic);
    },
  );
});
