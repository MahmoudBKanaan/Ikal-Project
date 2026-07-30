# WhatsApp OTP feature

Route `/auth/otp` is lazy, public and rendered only in `AuthShell`.

| Action            | API                                      | Query key               | Permission                                        |
| ----------------- | ---------------------------------------- | ----------------------- | ------------------------------------------------- |
| Request challenge | `POST /api/v1/auth/otp/whatsapp/request` | None; uncached mutation | Public authentication policy                      |
| Verify OTP        | `POST /api/v1/auth/otp/whatsapp/verify`  | None; uncached mutation | Public policy; IFM additionally requires INTERNAL |

There is no scope read or feature flag. The six-digit UI has one logical input; visual
cells are decorative, so paste, caret, backspace, autofill and screen readers operate on
one control. OTP values clear after failure/success and never enter URLs, storage, cache,
logs, telemetry, screenshots, or production fixtures.

Challenge expiry uses `Asia/Riyadh`. A masked destination is displayed only if returned
by the backend. The current DTO omits it, so no phone-derived mask is shown.

The verify endpoint currently returns `CustomerLoginResponse`. IFM rejects it and cannot
complete a privileged OTP happy path until ADR-004/P0D-005 are resolved. Tests cover
request success, customer rejection, validation, 403, 401, 5xx, RTL/LTR, direct URL,
refresh, responsive viewports, and privacy isolation using synthetic values.
