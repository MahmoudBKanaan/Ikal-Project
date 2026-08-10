# Legal & help routes acceptance (T-001–T-017)

## Scope

| Route | Source |
|---|---|
| `/privacy` | `GET /legal-documents/PRIVACY_POLICY` |
| `/terms` | `GET /legal-documents/TERMS_AND_CONDITIONS` |
| `/cookies` | Conditional `COOKIE_POLICY` + consent when `VITE_COOKIE_CONSENT_ENABLED=true` |
| `/faq` | `GET /pages/faq` page projection only |
| `*` | Wildcard `NotFoundRoute` → generic unavailable |

## Gates

| ID | Check |
|---|---|
| T-001–T-006 | See `LEGAL_ACCEPTANCE.md` |
| T-007–T-012 | See `COOKIE_FAQ_ACCEPTANCE.md` |
| **T-013** | FAQ: loading, no-results, malformed anchor, retry, unavailable projection, offline/stale |
| **T-014** | `inventsAnswers` / `inventsBody` false; empty Q&A → null projection; no client-written answers |
| **T-015** | Wildcard + route-specific unavailable use generic bilingual copy only |
| **T-016** | `noindex,nofollow` on Not Found and finished unavailable legal/FAQ loads |
| **T-017** | Bilingual catalogs parity; a11y landmarks/labels; M3 tonal/elevated surfaces; local API only |

## T-017 acceptance checklist

### Bilingual

- [x] AR/EN `resources` structural parity (`localization-content.test`)
- [x] Legal/FAQ/unavailable/cookie keys present in both catalogs
- [x] Instant dates Asia/Riyadh Gregorian when published timestamps exist

### Accessibility

- [x] FAQ: `role="search"`, accordion `aria-expanded` / `role="region"`, loading `aria-busy`
- [x] Legal: TOC `nav` label, deep-link focus (`tabindex=-1`), text-size group labels
- [x] Not Found: single `main#main-content`, generic heading + action
- [x] Cookie banner: `role="dialog"`, labelled title, comparable Accept/Reject actions

### M3 visual

- [x] Tonal metadata cards / elevated TOC (legal)
- [x] FAQ contact surface + filled CTA
- [x] Cookie banner elevated container; no decorative borders on legal cards

### Local backend integration

- [x] Legal: OpenAPI `getLegalDocument` only
- [x] FAQ: OpenAPI `getPage` slug `faq` only
- [x] Cookies route only when consent flag enabled
- [x] No fabricated legal/FAQ body when APIs return empty/missing

## Commands

```powershell
npm run unit -- --run src/entities/faq src/entities/legal-document src/shared/legal
npm run component -- --run src/routes/faq src/routes/legal src/app/error-boundary
npm run unit -- --run src/shared/i18n/localization-content
```
