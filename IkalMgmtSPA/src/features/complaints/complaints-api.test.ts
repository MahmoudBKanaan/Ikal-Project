import { describe, expect, it, vi } from "vitest";
import type { HttpTransport } from "@shared/api/client/transport";
import { ComplaintsClient } from "./api";
import { defaultComplaintQueueFilters } from "./model";

describe("ComplaintsClient", () => {
  it("sends supported non-text queue filters only", async () => {
    const request = vi.fn().mockResolvedValue({});
    const client = new ComplaintsClient(
      { request } as unknown as HttpTransport,
      () => "en",
    );
    await client.search({
      ...defaultComplaintQueueFilters,
      brandId: "brand",
      status: "OPEN",
      category: "SERVICE",
    });
    const call = request.mock.calls[0]?.[0] as unknown;
    if (typeof call !== "object" || call === null || !("path" in call)) {
      throw new Error("Expected request call");
    }
    const path = String(call.path);
    expect(path).toContain("brandId=brand");
    expect(path).not.toContain("query=");
    expect(path).not.toContain("description");
  });
  it("loads detail only when explicitly called", async () => {
    const request = vi.fn().mockResolvedValue({});
    const client = new ComplaintsClient(
      { request } as unknown as HttpTransport,
      () => "en",
    );
    expect(request).not.toHaveBeenCalled();
    await client.loadDetail("complaint-id");
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        path: "/api/v1/complaints/complaint-id",
        retryMode: "safe-read",
      }),
    );
  });
  it("never retries reply or close", async () => {
    const request = vi.fn().mockResolvedValue({});
    const client = new ComplaintsClient(
      { request } as unknown as HttpTransport,
      () => "ar",
    );
    await client.reply("id", "رد", true);
    await client.close("id", "تم الحل");
    expect(request.mock.calls[0]?.[0]).toEqual(
      expect.objectContaining({ method: "POST", retryMode: "none" }),
    );
    expect(request.mock.calls[1]?.[0]).toEqual(
      expect.objectContaining({ method: "POST", retryMode: "none" }),
    );
  });
});
