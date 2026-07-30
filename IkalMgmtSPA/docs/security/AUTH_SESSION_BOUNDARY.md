# IFM Authentication and Session Boundary

The implemented clients cover login, refresh, logout, password reset, WhatsApp OTP,
and `GET /api/v1/auth/session`. The session projection is server-authoritative and
contains user type/status, MFA state, effective permissions and resolved scopes.
Both backend and frontend reject non-`INTERNAL` identities.

P0D-004 remains blocked. Therefore no default browser credential store is implemented:
tokens are never written to local/session storage, IndexedDB, URLs, logs, analytics or
errors. The authentication client receives the same injected transport/session
strategy as the central HTTP layer. Refresh/logout body-token calls may only be wired
after the approved bearer/cookie/BFF architecture is recorded.

P0D-005 remains blocked. No inactivity duration, absolute lifetime, remember-device
window or step-up freshness value is invented. AUTH-005 also requires backend
logout-all/session-list/revocation projection contracts, which are currently absent.
