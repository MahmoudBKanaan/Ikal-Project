# Home route local acceptance (N-012)

## Scope

Local preview acceptance for `/` (Home) against real or fixture-backed public APIs.

## Checks

| Check | How to verify |
|---|---|
| Arabic RTL | Language switch → `html[dir=rtl]`; brand names isolate via `BidiText` |
| English LTR | Language switch → `html[dir=ltr]`; same heading hierarchy |
| Keyboard | Tab to hero CTAs, brand actions, careers/contact; Enter activates links |
| Screen reader | Single `h1` (`#home-hero-title`); sections labelled; brands empty/error announced |
| 390×844 (W-001) | DevTools / Playwright primary baseline; no horizontal scroll; bottom nav clear of content |
| Nearby mobile (W-002) | 360×800 and 430×932; brand grid stacks; touch targets ≥ 44px (W-003) |
| Keyboard (W-004–W-006) | Visible focus, DOM Tab order RTL/LTR, no traps — see `VISUAL_A11Y_ACCEPTANCE.md` |

## Commands

```powershell
npm run dev
# open http://127.0.0.1:6001/
npm run component -- --run src/routes/home
npm run unit -- --run src/entities/content
```

## Content gates

- Canonical page slug: `home` (not `dev-home`).
- Offers blocks suppressed even if present in fixtures (`data-home-offers="absent"`).
- Careers teaser and contact panel only from approved block keys when published.
