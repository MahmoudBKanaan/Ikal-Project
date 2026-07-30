# Forms boundary

Owns reusable accessible form primitives and client validation. Client validation is
for feedback only and never replaces backend business validation.

- Schemas use exact backend field names and accept enum values/constraints from
  generated contracts or server-provided records. They do not define business options.
- Recoverable failures preserve fields classified `safe`; secrets and one-time tokens
  are omitted from recovery state.
- Submission controllers coalesce duplicate clicks and create an idempotency key only
  when the endpoint contract explicitly requires one.
- Conflict helpers compare attempted edits with freshly fetched server data and reapply
  only fields explicitly selected by the user, retaining the latest version.
- Long-editor guards are driven by dirty state; successful save clears that state.
