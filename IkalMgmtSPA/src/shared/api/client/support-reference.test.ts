import { createSafeSupportReference } from "./support-reference";

describe("safe support references", () => {
  it("surfaces only server-returned identifiers", () => {
    const requestId = "00000000-0000-4000-8000-000000000001";
    const correlationId = "10000000-0000-4000-8000-000000000001";
    expect(
      createSafeSupportReference({
        requestId,
        correlationId,
      }),
    ).toEqual({ requestId, correlationId });
    expect(
      createSafeSupportReference({
        requestId: "unsafe-user-controlled-value",
        correlationId,
      }),
    ).toEqual({ requestId: null, correlationId });
    expect(createSafeSupportReference({})).toBeNull();
  });
});
