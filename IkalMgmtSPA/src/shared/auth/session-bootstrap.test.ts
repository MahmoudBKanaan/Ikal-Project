import { ApiContractError } from "@shared/api/contracts/api-response";
import { bootstrapManagementSession } from "./session-bootstrap";

const base = {
  userId: "user",
  ikalCompanyId: "company",
  userType: "INTERNAL" as const,
  mfaRequired: false,
  passwordResetRequired: false,
};
const session = {
  ...base,
  status: "ACTIVE" as const,
  mfaEnabled: true,
  effectivePermissions: [],
  resolvedScopes: [],
};
const envelope = (data: typeof session) =>
  Promise.resolve({
    success: true as const,
    data,
    error: null,
    meta: {
      requestId: "request",
      timestamp: "2030-01-01T00:00:00Z",
      locale: "en" as const,
      direction: "LTR" as const,
    },
  });

it("bootstraps the authoritative session after login", async () => {
  await expect(
    bootstrapManagementSession(base, () => envelope(session)),
  ).resolves.toBe("authenticated");
});

it.each(["CUSTOMER", "APPLICANT"] as const)(
  "rejects %s before loading an IFM session",
  async (userType) => {
    const load = vi.fn(() => envelope(session));
    await expect(
      bootstrapManagementSession({ ...base, userType }, load),
    ).rejects.toBeInstanceOf(ApiContractError);
    expect(load).not.toHaveBeenCalled();
  },
);

it("returns forced-reset and MFA dispositions without exposing the shell", async () => {
  const load = vi.fn(() => envelope(session));
  await expect(
    bootstrapManagementSession({ ...base, passwordResetRequired: true }, load),
  ).resolves.toBe("password-reset-required");
  await expect(
    bootstrapManagementSession({ ...base, mfaRequired: true }, load),
  ).resolves.toBe("mfa-required");
  expect(load).not.toHaveBeenCalled();
});
