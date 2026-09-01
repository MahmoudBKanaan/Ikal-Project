import { describe, expect, it } from "vitest";
import {
  adaptApplicantCommunication,
  adaptApplicationCvScan,
  adaptApplicationInterview,
  adaptApplicationInterviews,
  adaptApplicationNote,
  adaptApplicationNotes,
  adaptApplicationStatusChangeResult,
  adaptSignedCvDownloadGrant,
  communicationDeliveryClaim,
  cvAvailabilityFromScan,
  cvDownloadAvailabilityFromFailure,
} from "./model";

const id = "00000000-0000-4000-8000-000000000001";
const otherId = "00000000-0000-4000-8000-000000000002";

describe("application detail model edge cases", () => {
  it("maps every CV scan and download availability", () => {
    expect(cvDownloadAvailabilityFromFailure({ status: 404 })).toBe(
      "deactivated",
    );
    expect(
      cvDownloadAvailabilityFromFailure({ code: "upload.file.scan_failed" }),
    ).toBe("scan-failed");
    expect(
      cvDownloadAvailabilityFromFailure({ code: "upload.file.rejected" }),
    ).toBe("scan-rejected");
    expect(cvDownloadAvailabilityFromFailure({ code: "unknown" })).toBe(
      "unavailable",
    );

    expect(
      cvAvailabilityFromScan({
        downloadable: false,
        displayState: "scan-pending",
      }),
    ).toBe("scan-pending");
    expect(
      cvAvailabilityFromScan({ downloadable: false, displayState: "rejected" }),
    ).toBe("scan-rejected");
    expect(
      cvAvailabilityFromScan({ downloadable: false, displayState: "failed" }),
    ).toBe("scan-failed");
    expect(
      cvAvailabilityFromScan({
        downloadable: false,
        displayState: "deactivated",
      }),
    ).toBe("deactivated");
    expect(
      cvAvailabilityFromScan({
        downloadable: false,
        displayState: "clean-active",
      }),
    ).toBe("unavailable");
  });

  it("uses the known CV id only when the response omits it", () => {
    expect(
      adaptApplicationCvScan(
        { scanStatus: "CLEAN", status: "ACTIVE", downloadable: true },
        id,
      ).fileId,
    ).toBe(id);
    expect(() =>
      adaptApplicationCvScan({ scanStatus: "PENDING", status: "PENDING" }),
    ).toThrow(/fileId/);
    expect(() => adaptApplicationCvScan(null, id)).toThrow();
    expect(() =>
      adaptApplicationCvScan({
        fileId: id,
        scanStatus: "UNKNOWN",
        status: "ACTIVE",
      }),
    ).toThrow();
  });

  it("adapts notes and interviews with nullable optional fields", () => {
    const note = adaptApplicationNote({
      id,
      nameEn: null,
      nameAr: "",
      notes: null,
      createdAt: null,
    });
    expect(note).toEqual({
      id,
      nameEn: "",
      nameAr: "",
      notes: null,
      createdAt: null,
    });
    expect(adaptApplicationNotes([note])).toHaveLength(1);

    const interview = adaptApplicationInterview({
      id,
      applicationId: otherId,
      scheduledAt: "2026-08-01T00:00:00Z",
      location: null,
      meetingUrl: "",
      status: "SCHEDULED",
      notes: "Bring identification",
    });
    expect(interview.meetingUrl).toBeNull();
    expect(adaptApplicationInterviews([interview])).toHaveLength(1);
    expect(() => adaptApplicationNotes({})).toThrow();
    expect(() => adaptApplicationNote(null)).toThrow();
    expect(() => adaptApplicationInterviews({})).toThrow();
    expect(() => adaptApplicationInterview(null)).toThrow();
    expect(() =>
      adaptApplicationInterview({ ...interview, status: "UNKNOWN" }),
    ).toThrow();
  });

  it("validates signed grants and status-change receipts", () => {
    expect(
      adaptSignedCvDownloadGrant({
        downloadUrl: "https://private.invalid/cv",
        expiresAt: "2026-08-01T00:01:00Z",
      }).downloadUrl,
    ).toContain("https://");
    expect(() => adaptSignedCvDownloadGrant(null)).toThrow();
    expect(() =>
      adaptSignedCvDownloadGrant({
        downloadUrl: "javascript:alert(1)",
        expiresAt: "2026-08-01T00:01:00Z",
      }),
    ).toThrow(/downloadUrl/);
    expect(() => adaptApplicationStatusChangeResult(null)).toThrow();
    expect(() =>
      adaptApplicationStatusChangeResult({
        applicationId: id,
        status: "SHORTLISTED",
        changedAt: "not-an-instant",
      }),
    ).toThrow();
  });

  it("adapts all communication delivery outcomes", () => {
    const communication = {
      id,
      applicationId: otherId,
      channel: "SMS",
      subjectEn: "Update",
      subjectAr: "تحديث",
      bodyEn: "Body",
      bodyAr: "نص",
      status: "SENT",
      queuedAt: "2026-08-01T00:00:00Z",
    };
    expect(adaptApplicantCommunication(communication).channel).toBe("SMS");
    expect(communicationDeliveryClaim("SENT")).toBe("sent-by-backend");
    expect(communicationDeliveryClaim("FAILED")).toBe("failed");
    expect(() => adaptApplicantCommunication(null)).toThrow();
    expect(() =>
      adaptApplicantCommunication({ ...communication, channel: "PUSH" }),
    ).toThrow();
  });
});
