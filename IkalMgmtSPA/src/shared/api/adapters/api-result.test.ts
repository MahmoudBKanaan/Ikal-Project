import { ApiOperationError, unwrapApiResponse } from "./api-result";

const meta = {
  requestId: "00000000-0000-4000-8000-000000000001",
  timestamp: "2026-01-01T00:00:00Z",
  locale: "en" as const,
  direction: "LTR" as const,
};

describe("domain API result adapter", () => {
  it("returns successful data without changing backend semantics", () => {
    expect(
      unwrapApiResponse({
        success: true,
        data: { id: "one" },
        error: null,
        meta,
      }),
    ).toEqual({ value: { id: "one" }, meta });
  });

  it("throws a typed operation error retaining error metadata", () => {
    expect(() =>
      unwrapApiResponse({
        success: false,
        data: null,
        error: {
          code: "forbidden",
          message: "Forbidden",
          messageAr: null,
          details: [],
          fieldErrors: [],
        },
        meta,
      }),
    ).toThrow(ApiOperationError);
  });

  it.each([
    ["en", "Validation failed", "التحقق غير صالح"],
    ["ar", "Invalid request", "الطلب غير صالح"],
  ] as const)(
    "preserves bilingual %s error envelopes",
    (_locale, message, messageAr) => {
      try {
        unwrapApiResponse({
          success: false,
          data: null,
          error: {
            code: "validation.failed",
            message,
            messageAr,
            details: ["تفصيل", "detail"],
            fieldErrors: [
              {
                field: "nameAr",
                code: "required",
                message: "الاسم العربي مطلوب",
                rejectedValue: null,
              },
            ],
          },
          meta,
        });
      } catch (error) {
        expect(error).toBeInstanceOf(ApiOperationError);
        expect((error as ApiOperationError).apiError.messageAr).toBe(messageAr);
        expect(
          (error as ApiOperationError).apiError.fieldErrors[0]?.message,
        ).toBe("الاسم العربي مطلوب");
      }
    },
  );
});
