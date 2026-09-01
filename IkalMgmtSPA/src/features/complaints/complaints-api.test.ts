import { describe, expect, it, vi } from "vitest";
import type { HttpTransport } from "@shared/api/client/transport";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { ComplaintsClient } from "./api";
import { defaultComplaintQueueFilters } from "./model";

describe("ComplaintsClient", () => {
  it("requests the operational queue by default without inventing a backend status", async () => {
    const request = vi.fn().mockResolvedValue({});
    const client = new ComplaintsClient(
      { request } as unknown as HttpTransport,
      () => "en",
    );

    await client.search(defaultComplaintQueueFilters);

    const path = String(
      (request.mock.calls[0]?.[0] as { path?: string } | undefined)?.path,
    );
    expect(path).toContain("operationalOnly=true");
    expect(path).not.toContain("status=OPERATIONAL");
  });

  it("sends queue date, status, category, customer and assignee filters without sensitive text", async () => {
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
      createdFrom: "2026-07-01",
      createdTo: "2026-07-31",
      customerId: "customer",
      assignedTo: "assignee",
    });
    const call = request.mock.calls[0]?.[0] as unknown;
    if (typeof call !== "object" || call === null || !("path" in call)) {
      throw new Error("Expected request call");
    }
    const path = String(call.path);
    expect(path).toMatch(/^\/api\/v1\/complaints\?/u);
    expect(path).toContain("brandId=brand");
    expect(path).not.toContain("query=");
    expect(path).toContain("createdFrom=2026-07-01");
    expect(path).toContain("createdTo=2026-07-31");
    expect(path).toContain("customerId=customer");
    expect(path).toContain("assignedTo=assignee");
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
        path: generatedOperationPath("get_6", {
          path: { id: "complaint-id" },
        }),
        retryMode: "safe-read",
      }),
    );
  });
  it("requests a scoped attachment download without putting a signed URL in the route", async () => {
    const request = vi.fn().mockResolvedValue({});
    const client = new ComplaintsClient(
      { request } as unknown as HttpTransport,
      () => "en",
    );
    await client.requestAttachmentDownload("complaint/id", "attachment/id");
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        path: generatedOperationPath("createDownloadUrl", {
          path: { complaintId: "complaint/id", attachmentId: "attachment/id" },
        }),
        retryMode: "safe-read",
      }),
    );
  });
  it("keeps reply bodies out of the request path", async () => {
    const request = vi.fn().mockResolvedValue({});
    const client = new ComplaintsClient(
      { request } as unknown as HttpTransport,
      () => "en",
    );
    await client.reply("id", "private complaint body", true);
    const call = request.mock.calls[0]?.[0] as { path?: string };
    expect(String(call.path)).not.toContain("private complaint body");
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
