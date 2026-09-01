import {
  assertBoundedExport,
  runBoundedExportWorkflow,
} from "./export-workflow";

describe("bounded asynchronous export workflow", () => {
  it("polls to readiness and requests a fresh audited download", async () => {
    const states: string[] = [];
    const readExport = vi.fn().mockResolvedValue({
      id: "export-1",
      status: "READY",
      expiresAt: "2026-09-01T00:00:00Z",
    });
    const openDownload = vi.fn();
    await runBoundedExportWorkflow(
      {
        kind: "filtered",
        filters: { status: "ACTIVE" },
        maximumRows: 500,
      },
      {
        requestExport: () =>
          Promise.resolve({
            id: "export-1",
            status: "QUEUED",
            expiresAt: "2026-09-01T00:00:00Z",
          }),
        readExport,
        requestAuditedDownload: () =>
          Promise.resolve({
            downloadUrl: "https://download.example/export-1",
            expiresAt: "2026-08-22T00:05:00Z",
          }),
        openDownload,
        now: () => Date.parse("2026-08-22T00:00:00Z"),
        sleep: () => Promise.resolve(),
        onState: (state) => states.push(state.phase),
      },
    );
    expect(readExport).toHaveBeenCalledOnce();
    expect(openDownload).toHaveBeenCalledWith(
      "https://download.example/export-1",
    );
    expect(states).toEqual([
      "requesting",
      "polling",
      "downloading",
      "complete",
    ]);
  });

  it("rejects unrestricted or excessive list exports", () => {
    expect(() => {
      assertBoundedExport({ kind: "filtered", filters: {}, maximumRows: 100 });
    }).toThrow("unrestricted");
    expect(() => {
      assertBoundedExport({
        kind: "selected",
        resourceIds: ["one"],
        maximumRows: 10_001,
      });
    }).toThrow("between 1 and 10000");
  });
});
