import {
  adaptAuthenticationPolicy,
  adaptIdentityProviderHealth,
} from "./auth-policy-model";

describe("authentication policy adapters", () => {
  it("accepts the non-secret policy and provider-health projections", () => {
    expect(
      adaptAuthenticationPolicy({
        environment: "dev",
        issuer: "http://localhost:18080/realms/ikal-dev",
        mfaRequired: false,
        mfaDisabledReason: "dev-profile",
        identityProvider: "keycloak",
        productionHardeningRequired: true,
      }),
    ).toMatchObject({ environment: "dev", mfaRequired: false });
    expect(
      adaptIdentityProviderHealth({
        status: "UP",
        provider: "keycloak",
        mfaRequired: false,
        mfaDisabledReason: "dev-profile",
        secretsExposed: false,
        checkedAt: "2026-08-22T10:00:00Z",
      }),
    ).toMatchObject({ status: "UP", provider: "keycloak" });
  });

  it.each([
    { secret: "value" },
    { accessToken: "value" },
    { privateKey: "value" },
  ])("rejects sensitive fields from policy projections", (sensitive) => {
    expect(() =>
      adaptAuthenticationPolicy({
        environment: "dev",
        issuer: "issuer",
        mfaRequired: false,
        identityProvider: "keycloak",
        productionHardeningRequired: true,
        ...sensitive,
      }),
    ).toThrow(/forbidden sensitive field/u);
  });
});
