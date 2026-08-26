# Permission boundary

Owns effective permission data loaded from the backend. UI checks affect presentation
only; backend authorization remains authoritative.

Permission codes come from generated typed constants
(`pnpm permissions:generate` → `generated/`, consumed through
`permission-catalogue.ts`). Unknown codes fail closed at compile time
(`PermissionCode`) and at runtime (`isPermissionCode` / session parse).
