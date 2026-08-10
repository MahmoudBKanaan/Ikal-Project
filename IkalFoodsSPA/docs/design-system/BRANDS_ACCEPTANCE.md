# Brands & Brand Detail local acceptance (P-001–P-015)

## Scope

| Route | API |
|---|---|
| `/brands` | `GET /api/v1/public/brands` |
| `/brands/:brandCode` | `GET /api/v1/public/brands/{brandCode}` + `GET .../menu` |

## Brands list

| ID | Check |
|---|---|
| P-001 | `listBrands` only |
| P-002 | Projection fields only on cards |
| P-003 | Elevated M3 cards / tonal filters |
| P-004 | Destination kinds distinguished accessibly |
| P-005 | Filters only when `brandType` / `positioning` vary |
| P-006 | Empty, no-match, loading, media fallback, retry, offline |
| P-007 | Fifth brand needs no FE code change |
| P-008 | Deactivation removes brand after revalidation |
| P-014 | Filters in URL search (`?type=&positioning=`); scroll Y restored from session on return |

## Brand Detail

| ID | Check |
|---|---|
| P-009 | Route param is public `brandCode`; `getBrand` |
| P-010 | Identity, story, destinations, menu preview from backend |
| P-011 | Location/hours section omitted (`data-location-hours="omitted"`) |
| P-012 | No SPA-derived open status, prices, offers, reviews, ordering |
| P-013 | Missing/inactive/unpublished → generic unavailable + noindex |

## Shared (P-015)

| Check | How |
|---|---|
| Arabic RTL / English LTR | Language switch; brand names via `BidiText` |
| Keyboard | Tab brand cards, filters, back link, destinations, contact CTA |
| Screen reader | Single `h1`; section `h2`; destination kinds labeled |
| M3 visual | Elevated cards, tonal surfaces, no decorative borders |
| Local backend | Seed active brands; open `/brands` and a real `brandCode` |

## Commands

```powershell
npm run dev
# http://127.0.0.1:6001/brands
# http://127.0.0.1:6001/brands/{brandCode}
npm run unit -- --run src/entities/brand
npm run component -- --run src/routes/brands
```
