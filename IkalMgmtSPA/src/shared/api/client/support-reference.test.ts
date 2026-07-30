import { createSafeSupportReference } from "./support-reference";

describe("safe support references", () => {
  it("surfaces only server-returned identifiers", () => {
    expect(
      createSafeSupportReference({
        requestId: "request",
        correlationId: "correlation",
      }),
    ).toEqual({ requestId: "request", correlationId: "correlation" });
    expect(createSafeSupportReference({})).toBeNull();
  });
});
