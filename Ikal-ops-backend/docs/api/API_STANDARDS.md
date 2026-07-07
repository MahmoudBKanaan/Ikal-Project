# API Standards

General project naming rules are defined in [Naming Conventions](../architecture/NAMING_CONVENTIONS.md).

## Base Path

All public backend APIs use:

```text
/api/v1
```

## Protocol

- REST
- JSON
- HTTPS in hosted environments
- JWT bearer authentication for protected endpoints

## Response Envelope

All API responses use the standard envelope:

```json
{
  "success": true,
  "data": {},
  "error": null,
  "meta": {
    "requestId": "uuid",
    "timestamp": "2026-01-01T00:00:00Z",
    "locale": "en"
  }
}
```

Failure responses use:

```json
{
  "success": false,
  "data": null,
  "error": {
    "code": "validation.failed",
    "message": "Validation failed",
    "messageAr": "فشل التحقق",
    "details": []
  },
  "meta": {}
}
```

## DTO Rules

Controllers must use DTOs only.

Required DTO patterns:

- `Create<Entity>Request`
- `Update<Entity>Request`
- `<Entity>Response`
- `<Entity>SummaryResponse`
- `<Entity>SearchRequest`
- `<Entity>SearchQuery`
- Action DTOs such as `Approve<Entity>Request`, `Reject<Entity>Request`, `Cancel<Entity>Request`

DTOs should be Java records where possible.

## Controller Rules

Controllers must:

- Use constructor injection.
- Validate request DTOs.
- Delegate to services.
- Return DTO responses in the standard API envelope.
- Include OpenAPI documentation.

Controllers must not:

- Contain business logic.
- Call repositories directly for business operations.
- Expose JPA entities.
- Enforce final security decisions outside the service layer.

## Validation

Request DTOs must use Jakarta Bean Validation.

Validation failures must return a standard error response with field-level details. Error responses must not reveal stack traces or sensitive internals.

## Localization

User-facing messages must support English and Arabic where applicable. API errors should use server-side message localization.

## Versioning

The initial API version is `v1`.

Breaking API changes require:

- Versioning decision
- OpenAPI update
- Frontend compatibility review
- Migration/release notes

## Required Endpoint Security

Every protected endpoint must enforce:

- Authentication
- Permission
- Object scope
- Object state rule
- Audit when required

Controllers delegate enforcement to services and access-policy helpers.
