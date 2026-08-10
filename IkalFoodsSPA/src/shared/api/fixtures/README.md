# Local contract fixtures

These fixtures use fake deterministic identifiers and are compile-checked against the
generated Public API types. They support component and adapter tests only; real local
backend APIs remain mandatory for final route acceptance.

`response-fixtures.ts` covers success, empty, validation, not found, conflict, rate
limit (including `Retry-After`), and server failure. `upload-flow-fixtures.ts` covers
clean, pending, rejected, expired grant, interrupted direct upload, and scanner failure.

No fixture contains a real signed URL, completion token, CV, applicant data, or Contact
message. The interrupted-upload fixture intentionally models a transport failure rather
than fabricating an API envelope where no HTTP response exists.
