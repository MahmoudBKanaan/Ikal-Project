# Automated accessibility + manual keyboard / screen-reader acceptance (X-018)

- Record ID: TEST-X-018
- Scope: Public SPA local development; fake/resettable content only
- Related: `VISUAL_A11Y_ACCEPTANCE.md` (W-001–W-016), `A11Y_DEFECT_LOG.md`

## Automated pack (required)

```powershell
Set-Location .\IkalFoodsSPA

# All Playwright tests tagged @a11y (visual-a11y, sr-smoke, routes-shells a11y)
npm run accessibility

# Explicit SR smoke (AR + EN document directions; design-system always hard-gates)
npm run a11y:sr-smoke

# Visual/keyboard gates (targets, focus, overflow, traps)
npm run e2e -- e2e/visual-a11y.spec.ts

# Full a11y + keyboard + SR acceptance runner
npm run a11y:x-pack
```

| Suite | Covers |
|---|---|
| `e2e/visual-a11y.spec.ts` | W-001–W-014 viewport, targets, focus-visible, traps, zoom |
| `e2e/sr-smoke.spec.ts` | W-015/W-016 axe critical/serious AR+EN |
| `e2e/routes-shells.spec.ts` (`@a11y`) | Shell landmarks on standard + focused shells |
| Defect log | **Zero open critical/serious** in `docs/controlled/evidence/accessibility/A11Y_DEFECT_LOG.md` |

## Manual keyboard acceptance checklist

Perform on **390×844** (Chrome DevTools device mode) for: Home, Brands, Careers, Contact, FAQ, Job Application, `/__design-system`.

| # | Check | Pass criteria |
|---|---|---|
| K-01 | Skip link | First Tab reveals “Skip to main content”; Enter moves focus into main |
| K-02 | Header order | Language switch and logo reachable without trapping |
| K-03 | Bottom nav | Arrow/Tab moves across five destinations; Enter activates route |
| K-04 | More sheet | Opens on Enter; focus trapped; Escape closes and returns focus to More |
| K-05 | Forms | Tab order: fields → topic/privacy → CAPTCHA region → submit; no keyboard traps |
| K-06 | Error summary | After invalid submit, summary receives focus; links move to fields |
| K-07 | Dialogs/sheets | Escape dismisses; focus returns to invoker |
| K-08 | Application shell | Stepper and back control operable; no public bottom nav intercept |
| K-09 | Focus-visible | Tabbing shows non-color-only focus ring on controls |
| K-10 | Language switch | Operable via keyboard; `html[lang]`/`dir` update |

Record result in the X-020 evidence archive (`manual-keyboard.md`).

## Manual screen-reader acceptance checklist

Use **NVDA** (Windows) or **VoiceOver** (macOS) on the same routes.

| # | Check | Pass criteria |
|---|---|---|
| SR-01 | Page title / h1 | One clear primary heading per route when content is published |
| SR-02 | Landmarks | Banner/main/contentinfo (or equivalent) announced; skip link works |
| SR-03 | Nav | Bottom nav destinations have accessible names in AR and EN |
| SR-04 | Forms | Labels announced with fields; required/invalid states announced |
| SR-05 | Status | Success / error / offline panels use `role="status"` or `alert` as designed |
| SR-06 | Live regions | Loading skeletons expose busy/loading text |
| SR-07 | Legal reader | Text-size controls labeled; TOC links announce targets |
| SR-08 | CV upload | Phase/status text announced; no signed URLs spoken |
| SR-09 | Language | After switch to English, new strings are announced in EN |
| SR-10 | Generic unavailable | Job/content unavailable does **not** reveal closed/unpublished cause strings |

Record result in the X-020 evidence archive (`manual-screen-reader.md`).

## Gate

Local Dev Operational for X-018 requires:

1. Automated pack green (`npm run a11y:x-pack`).
2. Manual keyboard + SR checklists completed (or residual defects only **moderate/minor** in the defect log).
3. **No open critical/serious** rows in `A11Y_DEFECT_LOG.md`.
