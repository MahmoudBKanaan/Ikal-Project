# ADR-004: IFM WhatsApp OTP identity contract

Status: Proposed

The implemented WhatsApp OTP verify endpoint returns `CustomerLoginResponse`; it does
not return an INTERNAL login/session projection or privileged MFA result. IFM requires
INTERNAL identity and P0D-005 has not approved privileged MFA/remember-device/step-up
behavior.

The public `/auth/otp` route may request and enter a challenge for integration testing,
but verification must pass `requireInternalLogin` and therefore cannot activate IFM from
the current customer response. Production privileged OTP remains disabled until the
backend publishes an INTERNAL/MFA contract and P0D-005 is approved. The frontend must
not reinterpret a customer identity as an internal administrator.
