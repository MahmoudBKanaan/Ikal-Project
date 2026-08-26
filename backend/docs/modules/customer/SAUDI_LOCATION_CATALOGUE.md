# Canonical Saudi location catalogue

The customer-address module owns the National Address city and neighborhood
catalogue used by Luqma address forms and delivery matching.

## Source

- Saudi Post / SPL National Address public maps: `https://maps.address.gov.sa/`
- Retrieved snapshot: lite JSON from
  `https://github.com/homaily/Saudi-Arabia-Regions-Cities-and-Districts`
  on **2026-08-17**
- Verified against that dump: **4581 cities**, **3732 neighborhoods**
- **4429 cities have no official neighborhood** in this snapshot
- Completeness is **not** claimed against a later live National Address API

Vendored files live in `src/main/resources/location/`. Startup never downloads
location data.

## Schema

- `saudi_cities` / `saudi_neighborhoods`: permanent reference rows
- Deterministic UUID v5 IDs plus `official_code`
- Customer addresses keep `city` / `district` text and add `city_id`,
  `neighborhood_id`, `location_resolution_status`
- `location_legacy_address_migration` records exact / unmatched / ambiguous
  matching of pre-catalogue strings

## APIs

- `GET /api/v1/public/locations/cities?query=&page=&size=` returns active,
  address-selectable cities that have at least one active official neighborhood.
- `GET /api/v1/public/locations/cities/{cityId}`
- `GET /api/v1/public/locations/cities/{cityId}/neighborhoods?query=&page=&size=`
- `POST|PATCH /api/v1/customer/addresses` accept `cityId` and `neighborhoodId`

## Delivery matching

Unresolved or ambiguous addresses cannot be used for delivery. A valid
catalogue pair is not sufficient. Matching uses coordinates and active
outlet service areas: polygon, then radius, then canonical city/neighborhood
IDs. Order snapshots store IDs and bilingual names at placement time.

## Catalogue update

1. Replace the lite JSON files.
2. Run `backend/scripts/catalog/import-saudi-locations.py`.
3. Add a new versioned Flyway migration. Do not invent neighborhoods.
