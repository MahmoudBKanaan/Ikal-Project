# Legal routes acceptance (T-001–T-006)

## Scope

| Route | Type value | Operation |
|---|---|---|
| `/privacy` | `PRIVACY_POLICY` | `GET /api/v1/public/legal-documents/{type}` |
| `/terms` | `TERMS_AND_CONDITIONS` | same |
| `/cookies` (conditional) | `COOKIE_POLICY` | same |

## Gates

| ID | Check |
|---|---|
| T-001 | Privacy route binds `PRIVACY_POLICY` via `usePublicLegalDocument` |
| T-002 | Terms route binds `TERMS_AND_CONDITIONS` |
| T-003 | Version, published date, TOC from headings, body, related policy/Contact links |
| T-004 | Tonal metadata cards + elevated mobile TOC; no decorative borders |
| T-005 | Text size, deep-link focus, print/download (plain text), loading/unavailable/retry/stale |
| T-006 | Contact + job application consent/submit blocked when required notice unavailable |
| T-014 | Never invent legal body; projection null without title+body |
| T-015–T-016 | Route unavailable panels + noindex when document missing after load |
| T-017 | See `LEGAL_HELP_ACCEPTANCE.md` |

## Commands

```powershell
npm run unit -- --run src/entities/legal-document
npm run unit -- --run src/shared/legal
npm run component -- --run src/routes/legal
```
