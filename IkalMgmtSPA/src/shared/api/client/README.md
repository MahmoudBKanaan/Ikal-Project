# HTTP client

Owns transport configuration, locale/request headers, safe error normalization,
correlation identifiers, and the approved session mechanism. It consumes generated
operations after P0D-017 and does not contain domain mapping or UI behavior.

Feature code uses the centralized `HttpTransport` rather than `fetch`. Protected
session behavior is injected through `SessionTransportStrategy`; the anonymous
strategy is the only default while P0D-004 remains unresolved. See
`docs/api/HTTP_TRANSPORT.md`.
