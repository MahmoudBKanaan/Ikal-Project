import { describe, expect, it } from "vitest";
import {
  generatedOperation,
  generatedOperationPath,
} from "@shared/api/adapters/generated-operations";
import { applicationDetailOperations } from "./model";

const applicationId = "00000000-0000-4000-8000-000000000001";
const interviewId = "00000000-0000-4000-8000-000000000004";
const cvFileId = "00000000-0000-4000-8000-000000000003";

describe("Application detail generated contracts", () => {
  it("resolves nested recruitment operations without handwritten paths", () => {
    expect(generatedOperation(applicationDetailOperations.detail).method).toBe(
      "GET",
    );
    expect(
      generatedOperationPath(applicationDetailOperations.detail, {
        path: { id: applicationId },
      }),
    ).toContain("/recruitment/applications/");
    expect(
      generatedOperationPath(applicationDetailOperations.notes, {
        path: { id: applicationId },
      }),
    ).toContain("/notes");
    expect(
      generatedOperationPath(applicationDetailOperations.createInterview, {
        path: { id: applicationId },
      }),
    ).toContain("/interviews");
    expect(
      generatedOperationPath(applicationDetailOperations.updateInterview, {
        path: { id: interviewId },
      }),
    ).toContain("/recruitment/interviews/");
    expect(
      generatedOperationPath(applicationDetailOperations.communicate, {
        path: { id: applicationId },
      }),
    ).toContain("/messages");
    expect(
      generatedOperationPath(applicationDetailOperations.changeStatus, {
        path: { id: applicationId },
      }),
    ).toContain("/status");
  });

  it("uses the generated file download and scan operations for audited CVs", () => {
    expect(
      generatedOperation(applicationDetailOperations.cvDownload).method,
    ).toBe("POST");
    expect(
      generatedOperationPath(applicationDetailOperations.cvDownload, {
        path: { id: cvFileId },
      }),
    ).toContain("/files/");
    expect(
      generatedOperationPath(applicationDetailOperations.cvDownload, {
        path: { id: cvFileId },
      }),
    ).toContain("/download-url");
    expect(generatedOperation(applicationDetailOperations.cvScan).method).toBe(
      "GET",
    );
    expect(
      generatedOperationPath(applicationDetailOperations.cvScan, {
        path: { id: cvFileId },
      }),
    ).toContain("/scan-status");
  });

  it("encodes opaque identifiers in generated paths", () => {
    const encoded = generatedOperationPath(applicationDetailOperations.detail, {
      path: { id: "role/id" },
    });
    expect(encoded).toContain("role%2Fid");
  });
});
