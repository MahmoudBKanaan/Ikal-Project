# About & Services local acceptance (O-013)

## Scope

Local preview acceptance for `/about` and `/services` against real or fixture-backed public APIs.

## Shared checks

| Check | How to verify |
|---|---|
| Arabic RTL | Language switch → `html[dir=rtl]`; section headings and cards mirror |
| English LTR | Language switch → `html[dir=ltr]`; same heading hierarchy |
| Keyboard | Tab through hero, service cards, business actions, external/unavailable fallbacks |
| Screen reader | Single `h1` per route; unique `h2` section labels; business actions announced separately |
| M3 visual | Tonal surfaces, elevated cards, business action accent; no empty card holes |
| 390×844 | DevTools device mode; no horizontal scroll; bottom nav clear of content |
| Local backend | Canonical slugs `about` and `services` published; no invented franchise/investment copy |

## About-specific (O-001–O-004, O-012)

- Document title: `{page title} · {foundation.title}`
- Sections only when published: origin, mission, promise, strategy, timeline, values, culture
- No founders, metrics, awards, or dates unless authored in the projection

## Services-specific (O-005–O-012)

| ID | Gate |
|---|---|
| O-008 | `data-testid="services-business-actions"` with separate Careers and Contact actions |
| O-009 | Franchise/investment/wholesale/guarantee suppressed unless `authorized-*` block keys |
| O-010 | Missing optional blocks omit entire sections (no blank containers) |
| O-011 | Unsafe/missing external destinations show unavailable copy + Brands/Contact links |
| O-012 | Distinct `h2` for physical, digital, business actions, principles |

## Commands

```powershell
npm run dev
# open http://127.0.0.1:6001/about and /services
npm run component -- --run src/routes/about src/routes/services
npm run unit -- --run src/entities/content/about-projection src/entities/content/services-projection
```

## Content gates

- Canonical slugs: `about`, `services` (not `dev-about` / missing seeds).
- Careers and Contact are business routes, not channel availability claims.
- Digital channels never imply universal brand support.
