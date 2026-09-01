import type { JobQuestionInput, JobQuestionResponseType } from "./model";

export type JobQuestionValidationIssue =
  | "prompt-required"
  | "prompt-too-long"
  | "option-too-long"
  | "too-many-options"
  | "choice-options-required"
  | "options-not-allowed";

export type JobQuestionValidationResult =
  | { readonly ok: true; readonly value: JobQuestionInput }
  | { readonly ok: false; readonly issue: JobQuestionValidationIssue };

export function normalizeJobQuestionInput(input: {
  readonly promptEn: string;
  readonly promptAr: string;
  readonly responseType: JobQuestionResponseType;
  readonly required: boolean;
  readonly options: readonly string[];
}): JobQuestionValidationResult {
  const promptEn = input.promptEn.trim();
  const promptAr = input.promptAr.trim();
  if (promptEn === "" || promptAr === "") {
    return { ok: false, issue: "prompt-required" };
  }
  if (codePointLength(promptEn) > 1000 || codePointLength(promptAr) > 1000) {
    return { ok: false, issue: "prompt-too-long" };
  }

  const options = [
    ...new Set(input.options.map((option) => option.trim()).filter(Boolean)),
  ];
  if (options.length > 50) return { ok: false, issue: "too-many-options" };
  if (options.some((option) => codePointLength(option) > 255)) {
    return { ok: false, issue: "option-too-long" };
  }

  const choice =
    input.responseType === "SINGLE_CHOICE" ||
    input.responseType === "MULTIPLE_CHOICE";
  if (choice && options.length < 2) {
    return { ok: false, issue: "choice-options-required" };
  }
  if (!choice && options.length > 0) {
    return { ok: false, issue: "options-not-allowed" };
  }

  return {
    ok: true,
    value: Object.freeze({
      promptEn,
      promptAr,
      responseType: input.responseType,
      required: input.required,
      options: Object.freeze(options),
    }),
  };
}

function codePointLength(value: string): number {
  return Array.from(value).length;
}
