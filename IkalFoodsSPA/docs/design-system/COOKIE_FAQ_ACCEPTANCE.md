# Cookie consent & FAQ acceptance (T-007–T-014)

## Cookie / consent

| ID | Check |
|---|---|
| T-007 | `VITE_COOKIE_CONSENT_ENABLED=false` (default): no `/cookies` route, no footer/more cookie link, no consent banner, no optional analytics |
| T-008 | When enabled: Cookie Policy via `COOKIE_POLICY`; banner with Essential, analytics, preferences; Accept all / Reject optional / Save choices |
| T-009 | Optional categories default off; Accept (filled) and Reject (tonal) comparable prominence |
| T-010 | `mayLoadOptionalAnalytics` false until decided + analytics true; local loader marker only |

## FAQ

| ID | Check |
|---|---|
| T-011 | `GET /api/v1/public/pages/faq` via `getPage` / `usePublicPage`; frozen projection `buildFaqProjection` |
| T-012 | Search, category chips, featured section, semantic accordions, hash anchors, Contact CTA |
| T-013 | loading, no-results, malformed anchor, retry/offline, unavailable projection, stale cache |
| T-014 | Never invent Q&A; empty parse → null projection |

Full legal/help matrix: [LEGAL_HELP_ACCEPTANCE.md](./LEGAL_HELP_ACCEPTANCE.md).

## Commands

```powershell
npm run unit -- --run src/features/cookie-consent src/entities/faq
npm run component -- --run src/features/cookie-consent src/routes/faq
```
