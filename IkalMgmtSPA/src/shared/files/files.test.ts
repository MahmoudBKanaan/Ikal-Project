import { validateFileUsability } from "./file-validation";
import {
  directPrivateUpload,
  executeCompleteUploadLifecycle,
  type UploadGrant,
} from "./upload-flow";

const grant: UploadGrant = {
  uploadRequestId: "ticket-opaque-id",
  completionToken: "one-time-completion-token",
  safeDisplayFilename: "السيرة الذاتية.pdf",
  upload: {
    uploadUrl: "https://private-upload.example/object",
    expiresAt: "2026-07-29T12:05:00Z",
    requiredHeaders: { "Content-Type": "application/pdf" },
  },
};

describe("private file flow", () => {
  it("uses required signed headers and omits browser credentials", async () => {
    const fetchMock = vi.fn<typeof fetch>((_input, init) => {
      expect(init).toMatchObject({
        method: "PUT",
        credentials: "omit",
      });
      expect(new Headers(init?.headers).get("Content-Type")).toBe(
        "application/pdf",
      );
      return Promise.resolve(new Response(null, { status: 200 }));
    });
    await directPrivateUpload(grant.upload, new Blob(["safe"]), fetchMock);
  });

  it("uses server-supplied usability limits while backend scan remains final", () => {
    const constraints = {
      allowedExtensions: [".pdf"],
      allowedMimeTypes: ["application/pdf"],
      maximumSizeBytes: 10,
    };
    expect(
      validateFileUsability(
        { name: "السيرة الذاتية.pdf", type: "application/pdf", size: 8 },
        constraints,
      ),
    ).toEqual([]);
    expect(
      validateFileUsability(
        { name: "unsafe.exe", type: "application/octet-stream", size: 11 },
        constraints,
      ),
    ).toEqual([
      "File extension is not allowed.",
      "Declared file type is not allowed.",
      "File exceeds the allowed size.",
    ]);
  });

  it("does not finish until the server reports CLEAN and ACTIVE", async () => {
    const states: string[] = [];
    const readFileStatus = vi
      .fn()
      .mockResolvedValueOnce({
        fileId: "file-1",
        scanStatus: "PENDING",
        status: "PENDING",
      })
      .mockResolvedValueOnce({
        fileId: "file-1",
        scanStatus: "CLEAN",
        status: "ACTIVE",
      });
    const receipt = await executeCompleteUploadLifecycle(
      { purpose: "APPLICANT_CV" },
      new Blob(["safe"]),
      {
        requestUpload: () =>
          Promise.resolve({
            ...grant,
            upload: { ...grant.upload, expiresAt: "2027-01-01T00:00:00Z" },
          }),
        uploadPrivate: (_upload, _file, progress) => {
          progress(45);
          progress(100);
          return Promise.resolve();
        },
        completeUpload: () =>
          Promise.resolve({
            fileId: "file-1",
            scanStatus: "PENDING",
            status: "PENDING",
          }),
        readFileStatus,
        now: () => Date.parse("2026-08-22T00:00:00Z"),
        sleep: () => Promise.resolve(),
        onState: (state) => states.push(state.phase),
      },
    );
    expect(receipt).toMatchObject({ scanStatus: "CLEAN", status: "ACTIVE" });
    expect(states).toEqual([
      "ticket",
      "upload",
      "upload",
      "completion",
      "scan",
      "scan",
      "active",
    ]);
  });
});
