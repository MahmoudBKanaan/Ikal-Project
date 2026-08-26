# Management authentication

`/auth/login` starts Keycloak Authorization Code + PKCE. The browser obtains
the public issuer/client configuration from `/api/v1/runtime-config`; it never
contains or sends a frontend client secret.

The SPA stores only the short-lived PKCE transaction in `sessionStorage` and
keeps tokens in memory. After the callback, authorization is initialized only
from `/api/v1/auth/session`, including the authoritative INTERNAL user type,
account status, permissions, and resolved scopes. Customer/applicant OTP and
cookie-local credential login are not part of this module.
