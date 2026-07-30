import {
  resolveApiErrorMessage,
  resolveFieldErrorMessage,
} from "./error-messages";

const error = {
  code: "validation.failed",
  message: "Check the submitted values.",
  messageAr: "تحقق من القيم المدخلة.",
  details: [],
  fieldErrors: [],
} as const;

describe("localized error fallback", () => {
  it("prefers the backend Arabic message and safely falls back to English", () => {
    expect(resolveApiErrorMessage(error, "ar")).toBe("تحقق من القيم المدخلة.");
    expect(resolveApiErrorMessage(error, "en")).toBe(
      "Check the submitted values.",
    );
    expect(resolveApiErrorMessage({ ...error, messageAr: null }, "ar")).toBe(
      "Check the submitted values.",
    );
  });

  it("uses a localized client fallback only when a field has no safe message", () => {
    expect(
      resolveFieldErrorMessage(
        { field: "nameAr", code: "required", message: "", rejectedValue: null },
        "ar",
      ),
    ).toBe("تحقق من القيمة وأعد المحاولة.");
  });
});
