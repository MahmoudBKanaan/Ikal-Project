import { describe, expect, it, vi } from "vitest";
import { HttpTransportError } from "@shared/api/client/transport-state";
import { resolveOrderTransitionFailure } from "./transition-failure";

const requestId = "00000000-0000-4000-8000-000000000031";
const correlationId = "00000000-0000-4000-8000-000000000032";

function transportError(kind: "conflict" | "permission-denied") {
  return new HttpTransportError({
    kind,
    status: kind === "conflict" ? 409 : 403,
    retryAt: null,
    apiError: null,
    meta: null,
    supportIds: { requestId, correlationId },
  });
}

describe("Order transition failure recovery", () => {
  it("reloads a 409 once and requires an explicit retry", async () => {
    const reload = vi.fn(() => Promise.resolve());
    await expect(
      resolveOrderTransitionFailure(transportError("conflict"), reload),
    ).resolves.toEqual({
      kind: "conflict",
      latestStateReloaded: true,
      requiresExplicitRetry: true,
      requestId,
      correlationId,
    });
    expect(reload).toHaveBeenCalledOnce();
  });

  it("does not reload or retry non-conflict rejection", async () => {
    const reload = vi.fn(() => Promise.resolve());
    await expect(
      resolveOrderTransitionFailure(
        transportError("permission-denied"),
        reload,
      ),
    ).resolves.toEqual({
      kind: "rejected",
      latestStateReloaded: false,
      requiresExplicitRetry: true,
      requestId,
      correlationId,
    });
    expect(reload).not.toHaveBeenCalled();
  });

  it("does not expose unsafe values for unknown errors", async () => {
    await expect(
      resolveOrderTransitionFailure(new Error("secret internal payload"), () =>
        Promise.resolve(),
      ),
    ).resolves.toMatchObject({
      requestId: null,
      correlationId: null,
    });
  });
});
