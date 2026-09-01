import { describe, expect, it } from "vitest";
import { normalizeJobQuestionInput } from "./question-validation";

describe("job question validation", () => {
  it("normalizes bilingual prompts and distinct choice options", () => {
    expect(
      normalizeJobQuestionInput({
        promptEn: " Which shift? ",
        promptAr: " أي وردية؟ ",
        responseType: "MULTIPLE_CHOICE",
        required: true,
        options: [" Morning ", "Evening", "Morning"],
      }),
    ).toEqual({
      ok: true,
      value: {
        promptEn: "Which shift?",
        promptAr: "أي وردية؟",
        responseType: "MULTIPLE_CHOICE",
        required: true,
        options: ["Morning", "Evening"],
      },
    });
  });

  it("requires two distinct options for choice questions", () => {
    expect(
      normalizeJobQuestionInput({
        promptEn: "Which shift?",
        promptAr: "أي وردية؟",
        responseType: "SINGLE_CHOICE",
        required: false,
        options: ["Morning", "Morning"],
      }),
    ).toEqual({ ok: false, issue: "choice-options-required" });
  });

  it("rejects options for free-text and boolean questions", () => {
    expect(
      normalizeJobQuestionInput({
        promptEn: "Why Ikal?",
        promptAr: "لماذا إكال؟",
        responseType: "LONG_TEXT",
        required: false,
        options: ["Unexpected option"],
      }),
    ).toEqual({ ok: false, issue: "options-not-allowed" });
  });
});
