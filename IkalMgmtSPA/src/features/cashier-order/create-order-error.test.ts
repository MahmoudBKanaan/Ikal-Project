import { describe, expect, it } from "vitest";
import { HttpTransportError } from "@shared/api/client/transport-state";
import { cashierOrderErrorMessage } from "./create-order-error";

const error = (
  kind: ConstructorParameters<typeof HttpTransportError>[0]["kind"],
  apiError: ConstructorParameters<
    typeof HttpTransportError
  >[0]["apiError"] = null,
) =>
  new HttpTransportError({
    kind,
    status: null,
    retryAt: null,
    apiError,
    meta: null,
    supportIds: {},
  });

describe("cashier order error messages", () => {
  it("identifies an unreachable order service", () => {
    expect(cashierOrderErrorMessage(error("offline"), "en")).toContain(
      "could not be reached",
    );
  });

  it("uses the backend's localized business message", () => {
    const apiError = {
      code: "business.rule_violation",
      message: "Selection is unavailable.",
      messageAr: "الخيار غير متاح.",
      details: [],
      fieldErrors: [],
    };
    expect(cashierOrderErrorMessage(error("validation", apiError), "ar")).toBe(
      "الخيار غير متاح.",
    );
  });

  it("treats an unconfirmed response as retry-safe, not as known rejection", () => {
    expect(
      cashierOrderErrorMessage(new TypeError("invalid response"), "en"),
    ).toContain("did not confirm");
  });
});
