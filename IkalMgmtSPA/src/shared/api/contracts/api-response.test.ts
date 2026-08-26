import { ApiContractError, parseApiResponse } from "./api-response";

const meta = {
  requestId: "00000000-0000-4000-8000-000000000001",
  timestamp: "2026-01-01T00:00:00Z",
  locale: "ar",
  direction: "RTL",
};

describe("ApiResponse parsing", () => {
  it("parses a successful envelope and delegates data validation", () => {
    const result = parseApiResponse(
      { success: true, data: ["item"], error: null, meta },
      (data) => {
        if (!Array.isArray(data)) throw new Error("expected array");
        return data.length;
      },
    );

    expect(result).toMatchObject({ success: true, data: 1, meta });
  });

  it("parses a failure envelope with field errors", () => {
    const result = parseApiResponse(
      {
        success: false,
        data: null,
        error: {
          code: "validation.failed",
          message: "Invalid request",
          messageAr: "طلب غير صالح",
          details: [],
          fieldErrors: [
            {
              field: "name",
              code: "required",
              message: "Required",
              rejectedValue: null,
            },
          ],
        },
        meta,
      },
      () => null,
    );

    expect(result.success).toBe(false);
    if (!result.success) {
      expect(result.error.fieldErrors[0]?.field).toBe("name");
    }
  });

  it("fails closed for an invalid direction", () => {
    expect(() =>
      parseApiResponse(
        {
          success: true,
          data: null,
          error: null,
          meta: { ...meta, direction: "SIDEWAYS" },
        },
        () => null,
      ),
    ).toThrow(ApiContractError);
  });

  it.each([
    ["en-US", "en"],
    ["ar-SA", "ar"],
    ["EN_us", "en"],
  ])("accepts the supported regional locale %s as %s", (locale, expected) => {
    const result = parseApiResponse(
      {
        success: true,
        data: null,
        error: null,
        meta: { ...meta, locale },
      },
      () => null,
    );

    expect(result.meta.locale).toBe(expected);
  });

  it.each([
    ["non-object response", null],
    [
      "unsupported locale",
      {
        success: true,
        data: null,
        error: null,
        meta: { ...meta, locale: "fr" },
      },
    ],
    [
      "invalid timestamp",
      {
        success: true,
        data: null,
        error: null,
        meta: { ...meta, timestamp: "not-a-time" },
      },
    ],
    [
      "missing request ID",
      {
        success: true,
        data: null,
        error: null,
        meta: { ...meta, requestId: "" },
      },
    ],
    ["success with error", { success: true, data: null, error: {}, meta }],
    ["failure with data", { success: false, data: {}, error: {}, meta }],
    ["missing success discriminator", { data: null, error: null, meta }],
    [
      "non-array details",
      {
        success: false,
        data: null,
        error: {
          code: "invalid",
          message: "Invalid",
          messageAr: null,
          details: {},
          fieldErrors: [],
        },
        meta,
      },
    ],
    [
      "non-array field errors",
      {
        success: false,
        data: null,
        error: {
          code: "invalid",
          message: "Invalid",
          messageAr: null,
          details: [],
          fieldErrors: {},
        },
        meta,
      },
    ],
    [
      "invalid field error",
      {
        success: false,
        data: null,
        error: {
          code: "invalid",
          message: "Invalid",
          messageAr: null,
          details: [],
          fieldErrors: [null],
        },
        meta,
      },
    ],
  ])("rejects %s", (_name, value) => {
    expect(() => parseApiResponse(value, (data) => data)).toThrow(
      ApiContractError,
    );
  });
});
