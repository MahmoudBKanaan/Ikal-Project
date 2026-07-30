import { validateFileUsability } from "./file-validation";
import {
  directPrivateUpload,
  executeUploadFlow,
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
  it("requests, privately uploads, then completes with the one-time ticket", async () => {
    const order: string[] = [];
    const receipt = await executeUploadFlow(
      { originalFilename: "السيرة الذاتية.pdf" },
      new Blob(["safe"]),
      {
        requestUpload: () => {
          order.push("request");
          return Promise.resolve(grant);
        },
        uploadPrivate: () => {
          order.push("upload");
          return Promise.resolve();
        },
        completeUpload: (id, token) => {
          order.push("complete");
          expect(id).toBe("ticket-opaque-id");
          expect(token).toBe("one-time-completion-token");
          return Promise.resolve({ scanStatus: "PENDING" });
        },
      },
    );
    expect(order).toEqual(["request", "upload", "complete"]);
    expect(receipt).toEqual({ scanStatus: "PENDING" });
    expect(grant).not.toHaveProperty("storageKey");
  });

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
});
