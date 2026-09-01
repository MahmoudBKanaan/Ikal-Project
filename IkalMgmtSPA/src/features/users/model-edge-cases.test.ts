import { describe, expect, it } from "vitest";
import {
  activeUserDirectoryFilterCount,
  adaptDisableUserResult,
  adaptInternalUserProvisioningResult,
  adaptUserDirectoryRow,
  adaptUserSession,
  defaultUserDirectoryFilters,
  filterUserDirectory,
  usersQueryKey,
} from "./model";

const id = "00000000-0000-4000-8000-000000000001";
const otherId = "00000000-0000-4000-8000-000000000002";

function user(overrides: Record<string, unknown> = {}) {
  return {
    id,
    ikalCompanyId: otherId,
    displayName: "Operations Admin",
    maskedEmail: "o***@example.test",
    maskedPhone: "***1234",
    userType: "INTERNAL",
    status: "ACTIVE",
    mfaEnabled: true,
    lastLoginAt: "2026-08-01T00:00:00Z",
    accountLocked: false,
    activeSessionCount: 2,
    roleCodes: ["OPS_ADMIN"],
    assignedScopes: [],
    ...overrides,
  };
}

describe("user model edge cases", () => {
  it("applies every directory filter alternative", () => {
    const internal = adaptUserDirectoryRow(user());
    const customer = adaptUserDirectoryRow(
      user({
        id: otherId,
        displayName: "Customer",
        maskedEmail: null,
        maskedPhone: null,
        userType: "CUSTOMER",
        status: "DISABLED",
        mfaEnabled: null,
        accountLocked: true,
        activeSessionCount: 0,
        roleCodes: ["CUSTOMER"],
      }),
    );
    const rows = [internal, customer];
    const matching = [
      { query: "ops_admin" },
      { userType: "INTERNAL" },
      { status: "ACTIVE" },
      { roleCode: "OPS_ADMIN" },
      { mfa: "ENABLED" },
      { account: "UNLOCKED" },
      { sessions: "ACTIVE" },
    ] as const;
    for (const filter of matching) {
      const filters = { ...defaultUserDirectoryFilters, ...filter };
      expect(activeUserDirectoryFilterCount(filters)).toBe(1);
      expect(filterUserDirectory(rows, filters, "en")).toEqual([internal]);
    }
    expect(
      filterUserDirectory(
        rows,
        { ...defaultUserDirectoryFilters, mfa: "UNKNOWN" },
        "en",
      ),
    ).toEqual([customer]);
    expect(
      filterUserDirectory(
        rows,
        { ...defaultUserDirectoryFilters, mfa: "DISABLED" },
        "en",
      ),
    ).toEqual([]);
    expect(
      filterUserDirectory(
        rows,
        { ...defaultUserDirectoryFilters, account: "LOCKED" },
        "en",
      ),
    ).toEqual([customer]);
    expect(
      filterUserDirectory(
        rows,
        { ...defaultUserDirectoryFilters, sessions: "NONE" },
        "en",
      ),
    ).toEqual([customer]);
  });

  it("normalizes optional directory fields and detects technical roles", () => {
    expect(
      adaptUserDirectoryRow(
        user({
          maskedEmail: "",
          email: null,
          maskedPhone: "",
          phone: null,
          mfaEnabled: null,
          lastLoginAt: null,
          accountLocked: null,
          activeSessionCount: null,
          roleCodes: ["system.admin"],
          assignedScopes: null,
        }),
      ),
    ).toMatchObject({
      maskedEmail: null,
      maskedPhone: null,
      mfaEnabled: null,
      lastLoginAt: null,
      accountLocked: false,
      activeSessionCount: 0,
      technicalRole: true,
      assignedScopes: [],
    });
  });

  it("rejects malformed directory and session boundary values", () => {
    const invalidUsers = [
      null,
      [],
      user({ id: "not-a-uuid" }),
      user({ displayName: " " }),
      user({ userType: "UNKNOWN" }),
      user({ status: "UNKNOWN" }),
      user({ mfaEnabled: "yes" }),
      user({ accountLocked: "no" }),
      user({ activeSessionCount: -1 }),
      user({ roleCodes: [1] }),
      user({ assignedScopes: {} }),
      user({ assignedScopes: [null] }),
      user({ assignedScopes: [{ id, type: "UNKNOWN", resourceId: otherId }] }),
      user({ identities: [{ providerSubject: "secret" }] }),
    ];
    for (const value of invalidUsers) {
      expect(() => adaptUserDirectoryRow(value)).toThrow();
    }

    expect(() => adaptUserSession(null)).toThrow();
    expect(() =>
      adaptUserSession({
        id,
        issuedAt: "now",
        expiresAt: "later",
        active: "yes",
      }),
    ).toThrow();
    expect(() => adaptDisableUserResult(null)).toThrow();
    expect(() =>
      adaptDisableUserResult({
        userId: id,
        status: "ACTIVE",
        revokedRefreshTokens: 0,
      }),
    ).toThrow();
    for (const revokedRefreshTokens of [-1, 1.5, "1"]) {
      expect(() =>
        adaptDisableUserResult({
          userId: id,
          status: "DISABLED",
          revokedRefreshTokens,
        }),
      ).toThrow();
    }
  });

  it("adapts provisioning and disable receipts", () => {
    expect(
      adaptInternalUserProvisioningResult({
        userId: id,
        ikalCompanyId: otherId,
        email: "operator@example.test",
        userType: "INTERNAL",
        passwordResetRequired: true,
        companyScopeAssigned: true,
      }),
    ).toMatchObject({
      userId: id,
      companyId: otherId,
      maskedEmail: "o***@example.test",
    });
    expect(
      adaptDisableUserResult({
        userId: id,
        status: "DISABLED",
        revokedRefreshTokens: 2,
      }),
    ).toEqual({ userId: id, status: "DISABLED", revokedRefreshTokens: 2 });
    expect(() => adaptInternalUserProvisioningResult([])).toThrow();
  });

  it("keys an unselected scope and preserves a used session timestamp", () => {
    expect(
      usersQueryKey({
        company: null,
        legalEntity: null,
        brand: null,
        outlet: null,
        kitchen: null,
      }),
    ).toEqual(["security", "users", null, null, null, null, null]);
    expect(
      adaptUserSession({
        id,
        issuedAt: "2026-08-01T00:00:00Z",
        expiresAt: "2026-08-01T01:00:00Z",
        lastUsedAt: "2026-08-01T00:30:00Z",
        active: false,
      }).lastUsedAt,
    ).toBe("2026-08-01T00:30:00Z");
  });
});
