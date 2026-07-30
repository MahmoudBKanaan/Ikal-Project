# Files boundary

Owns upload/download coordination, transient object URLs, and cleanup. Signed URLs,
file contents, and sensitive metadata must not be persisted.

The upload coordinator follows the backend contract in strict order: request a
one-time grant, upload directly to the private signed target with exactly its required
headers and no browser credentials, then complete using the opaque request ID and
optional one-time completion token. Internal storage keys are never accepted or
exposed by the frontend contract. Completion means scan pending, not usable/clean.

Client extension, declared MIME, size, and display-filename checks use constraints
supplied by the activated backend contract. File signature validation, authoritative
limits, malware scanning, status, and activation remain backend responsibilities.
