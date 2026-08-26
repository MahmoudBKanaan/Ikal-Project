import { Permission } from "@shared/permissions/permission-catalogue";
import { authorizePiiReveal, maskPii, presentPii } from "./pii";

const session = Object.freeze({
  userId: "user-1",
  ikalCompanyId: "company-1",
  userType: "INTERNAL" as const,
  status: "ACTIVE" as const,
  mfaEnabled: true,
  effectivePermissions: [Permission.RecruitmentApplicationRead],
  resolvedScopes: [],
});

describe("central PII presentation", () => {
  it("masks by default with Unicode-safe, kind-specific policies", () => {
    expect(maskPii("applicant@example.invalid", "email")).toBe(
      "a***@example.invalid",
    );
    expect(maskPii("+966 55 123 4567", "phone")).toBe("***4567");
    expect(maskPii("محمد", "name")).toBe("م•••");
  });

  it("reveals only with an active backend session and effective permission", () => {
    const grant = authorizePiiReveal({
      session,
      permission: Permission.RecruitmentApplicationRead,
      resourceId: "application-1",
      reason: "review application",
      now: 1_000,
      lifetimeMs: 1_000,
    });
    expect(
      presentPii({
        value: "applicant@example.invalid",
        kind: "email",
        resourceId: "application-1",
        grant,
        now: 1_500,
      }),
    ).toBe("applicant@example.invalid");
    expect(
      presentPii({
        value: "applicant@example.invalid",
        kind: "email",
        resourceId: "another-application",
        grant,
        now: 1_500,
      }),
    ).toBe("a***@example.invalid");
  });

  it("fails closed for missing permission and expired grants", () => {
    expect(
      authorizePiiReveal({
        session: { ...session, effectivePermissions: [] },
        permission: Permission.RecruitmentApplicationRead,
        resourceId: "application-1",
        reason: "review application",
      }),
    ).toBeNull();
    const grant = authorizePiiReveal({
      session,
      permission: Permission.RecruitmentApplicationRead,
      resourceId: "application-1",
      reason: "review application",
      now: 1_000,
      lifetimeMs: 100,
    });
    expect(
      presentPii({
        value: "+966500001234",
        kind: "phone",
        resourceId: "application-1",
        grant,
        now: 1_100,
      }),
    ).toBe("***1234");
  });
});
