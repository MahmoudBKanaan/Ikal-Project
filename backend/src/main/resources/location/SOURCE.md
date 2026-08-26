# Saudi location catalogue source

- **Authoritative source:** Saudi Post / SPL National Address public maps
  (`https://maps.address.gov.sa/`). The National Address Lookups API is the live
  government list of regions, cities and districts.
- **Retrieved snapshot:** lite JSON from
  `https://github.com/homaily/Saudi-Arabia-Regions-Cities-and-Districts`
  (`json/cities_lite.json`, `json/districts_lite.json`), retrieved **2026-08-17**.
- **Verified counts in this snapshot:** 4581 cities, 3732 neighborhoods/districts.
- **Referential integrity:** every neighborhood `city_id` exists in the city list; city and
  district official codes are unique.
- **Coverage limitation:** 4429 cities have **no** official neighborhood in
  this snapshot (typically small settlements). Completeness is verified against this published
  dump, not against a live authenticated National Address API query. The catalogue is **complete
  relative to the 2026-08-17 lite dump**, not claimed complete against a later SPL publication.
- **IDs:** application UUIDs are deterministic UUID v5 values in namespace
  `8f1e5c2a-6b3d-4e9f-a7c1-2d4b8e0f1a33` from `saudi-city:{official_city_id}` and
  `saudi-neighborhood:{official_district_id}`. Official numeric codes are stored separately
  so names can be corrected without breaking saved addresses.
- **Import/update process:** replace the lite JSON files in this directory, run
  `backend/scripts/catalog/import-saudi-locations.py`, review the generated
  `V167__load_saudi_location_catalogue.sql` (or a later versioned migration), then migrate.
  The application never downloads this data at startup.
- **Abha (official city 15):** 43 official neighborhoods. Historical free-text values such as
  `Al Nakheel` / `Al Mahalah` are **not** official Abha districts in this snapshot and must
  not be invented.
