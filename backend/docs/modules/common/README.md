# Module README: `common`

## Active MVP module

This file is the **module README** for the active MVP package `com.ikal.ops.common` (SKB §6.4).

## Purpose

Shared foundation infrastructure used by every module (API envelope, base entities, request context, i18n, exceptions).

## Package

| Field | Value |
|-------|--------|
| **Java package** | `com.ikal.ops.common` |
| **Source tree** | `src/main/java/com/ikal/ops/common/` |
| **MVP status** | Active MVP — implemented foundation |
| **SKB authority** | SKB §6.3–§6.4, §14, §15 |

## Owns

BaseEntity, scoped entity bases, ApiResponse/ApiError/ApiMeta/`ErrorCodes` (all common error categories), `PaginationRequest` + `PageResponse` + `PageSizeEnforcer` / `@MaxPageSize` + `SortAllowlist` / `ResolvedSort` / `SortDirection` (SKB §9.5), `MoneyValues` / `MoneyConstants` / `@ValidMoney` + `Currencies` / `CurrencyCodes` / `@ValidCurrency` (SKB §34.4 money + SAR-first currency), `IkalTimeZones` (Asia/Riyadh + UTC constants, SKB §18.1), RequestContext + filter, ClientIpResolver, UserAgentCapture, validation (`UnicodeCodePointLength`, `WhitespaceNormalization`, `DangerousHtmlDetection`, `RichTextSanitizer`, `ArabicSafeStringUtils`, `@NoControlCharacters`, `@ArabicSafeText`, `@CodePointLength`), `ArabicSearchNormalizationService` + `PhoneOrderNumberNormalizationService` (SKB §8.6), i18n (`MessageService` with English fallback when Arabic missing, `MessageCatalog`, expanded `messages_en`/`messages_ar` + `ValidationMessages*`, `LocalizedDisplayFieldResolver`), GlobalExceptionHandler (SKB §15.4: validation, authn, access denied, not-found-or-access-denied, business rule, integration, upload, rate limit, unexpected; production never returns stack traces, SQL errors, token contents, or internal secret references — data-access/`SQLException`/`PersistenceException` → catalog `internal.error`; `AuthenticationException`/`JwtException` → catalog auth failure without token values; catalog/localizer-only client messages) + category localizers / domain exceptions (`ValidationErrorLocalizer`, `AccessDeniedErrorLocalizer`, `NotFoundOrAccessDenied*`, `Upload*`, `RateLimit*`, `Integration*`, `BusinessRule*`)

## API surface

No public business API; consumed internally by all modules

## Database

None owned (shared JPA mapped superclasses only)

## Access policy

Follow SKB §9: deny by default, permission + scope checks in services, never trust the client for authorization.

## Audit

Sensitive writes/reads in this module must create audit events (and security events when access is denied or suspicious) per SKB §9.8 and §17.

## Standard layout

```text
common/
  domain/
  repository/
  service/
  api/
  dto/
  mapper/
  event/
```

Optional when needed: `policy/`, `validation/`, `command/`, `query/`, `integration/` (SKB §6.5).

## Tests

common unit tests; architecture foundation layout tests; API tests for `ApiMeta.direction`, Arabic error messages (`ArabicErrorMessagesApiTest`), English fallback (`EnglishFallbackApiTest`); RequestContext core fields (`RequestContextCoreFieldsTest`); Arabic content validation (`ArabicContentValidationTest`); control/unsafe-HTML rejection (`ControlCharactersAndUnsafeHtmlRejectionTest`)

## Related documentation

- [Module documentation index](../README.md)
- [SKB v3 alignment](../architecture/SKB_V3_ALIGNMENT.md)
- [Package structure](../architecture/PACKAGE_STRUCTURE.md)
- Canonical authority: `Server knowledge base V3.txt`

---

*Update this README when module behavior, APIs, or ownership changes.*
