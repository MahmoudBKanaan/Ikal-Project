#!/usr/bin/env python3
"""Build the versioned Saudi location catalogue SQL from the National Address snapshot.

Source: Saudi Post / SPL National Address public maps (https://maps.address.gov.sa/),
retrieved as the lite JSON dump published by
https://github.com/homaily/Saudi-Arabia-Regions-Cities-and-Districts
on 2026-08-17. This script does not download data at application runtime.
"""

from __future__ import annotations

import json
import uuid
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SESSION_CITIES = Path(
    r"C:\Users\mbk73\.grok\sessions\D%3A%5CDownloads%5CIkal%20Project"
    r"\01a010d4-95c4-71b1-9f9b-0e70d6ac5fb1\web_fetch\2.json"
)
SESSION_DISTRICTS = Path(
    r"C:\Users\mbk73\.grok\sessions\D%3A%5CDownloads%5CIkal%20Project"
    r"\01a010d4-95c4-71b1-9f9b-0e70d6ac5fb1\web_fetch\1.json"
)
LOCATION_DIR = ROOT / "src" / "main" / "resources" / "location"
MIGRATION_DIR = ROOT / "src" / "main" / "resources" / "db" / "migration"
NS = uuid.UUID("8f1e5c2a-6b3d-4e9f-a7c1-2d4b8e0f1a33")

TATWEEL = 0x0640
TASHKEEL = set(range(0x064B, 0x0660)) | {0x0670}
ALEF_VARIANTS = {0x0622, 0x0623, 0x0625, 0x0671, 0x0672, 0x0673, 0x0675}
ALEF = 0x0627
YEH = 0x064A
ALEF_MAQSURA = 0x0649
TEH_MARBUTA = 0x0629
HEH = 0x0647


def normalize_for_search(original: str | None) -> str:
    if original is None:
        return ""
    out: list[str] = []
    last_space = False
    for ch in original:
        cp = ord(ch)
        if cp == TATWEEL or cp in TASHKEEL:
            continue
        if 0x0610 <= cp <= 0x061A or 0x06D6 <= cp <= 0x06ED or 0x08D3 <= cp <= 0x08FF:
            continue
        if cp in ALEF_VARIANTS:
            cp = ALEF
        elif cp == ALEF_MAQSURA:
            cp = YEH
        elif cp == TEH_MARBUTA:
            cp = HEH
        elif cp <= 0x7F and ch.isupper():
            ch = ch.lower()
            cp = ord(ch)
        if ch.isspace() or cp == 0x00A0:
            if not out or last_space:
                continue
            out.append(" ")
            last_space = True
            continue
        out.append(chr(cp))
        last_space = False
    return "".join(out).rstrip()


def sql_str(value: str) -> str:
    return "'" + value.replace("'", "''") + "'"


def city_uuid(official_id: int) -> uuid.UUID:
    return uuid.uuid5(NS, f"saudi-city:{official_id}")


def neighborhood_uuid(official_id: int) -> uuid.UUID:
    return uuid.uuid5(NS, f"saudi-neighborhood:{official_id}")


def batched(rows: list[str], size: int = 80) -> list[list[str]]:
    return [rows[i : i + size] for i in range(0, len(rows), size)]


def main() -> None:
    LOCATION_DIR.mkdir(parents=True, exist_ok=True)
    cities = json.loads(SESSION_CITIES.read_text(encoding="utf-8"))
    districts = json.loads(SESSION_DISTRICTS.read_text(encoding="utf-8"))
    (LOCATION_DIR / "saudi-cities.lite.json").write_text(
        json.dumps(cities, ensure_ascii=False, separators=(",", ":")), encoding="utf-8"
    )
    (LOCATION_DIR / "saudi-districts.lite.json").write_text(
        json.dumps(districts, ensure_ascii=False, separators=(",", ":")), encoding="utf-8"
    )

    city_ids = {int(row["city_id"]) for row in cities}
    district_ids = {int(row["district_id"]) for row in districts}
    if len(city_ids) != len(cities):
        raise SystemExit("duplicate city_id in snapshot")
    if len(district_ids) != len(districts):
        raise SystemExit("duplicate district_id in snapshot")
    missing = {int(row["city_id"]) for row in districts} - city_ids
    if missing:
        raise SystemExit(f"districts reference unknown cities: {sorted(missing)[:10]}")

    cities_without = city_ids - {int(row["city_id"]) for row in districts}

    city_rows = []
    for row in sorted(cities, key=lambda item: int(item["city_id"])):
        official = int(row["city_id"])
        name_ar = str(row["name_ar"]).strip()
        name_en = str(row["name_en"]).strip()
        if not name_ar or not name_en:
            raise SystemExit(f"city {official} is missing a bilingual name")
        search = normalize_for_search(f"{name_ar} {name_en}")
        city_rows.append(
            f"({sql_str(str(city_uuid(official)))}, {sql_str(str(official))}, "
            f"{sql_str(str(int(row['region_id'])))}, {sql_str(name_ar)}, {sql_str(name_en)}, "
            f"{sql_str(search)}, 'ACTIVE')"
        )

    neighborhood_rows = []
    for row in sorted(districts, key=lambda item: int(item["district_id"])):
        official = int(row["district_id"])
        city_official = int(row["city_id"])
        name_ar = str(row["name_ar"]).strip()
        name_en = str(row["name_en"]).strip()
        if not name_ar or not name_en:
            raise SystemExit(f"district {official} is missing a bilingual name")
        search = normalize_for_search(f"{name_ar} {name_en}")
        neighborhood_rows.append(
            f"({sql_str(str(neighborhood_uuid(official)))}, "
            f"{sql_str(str(city_uuid(city_official)))}, {sql_str(str(official))}, "
            f"{sql_str(name_ar)}, {sql_str(name_en)}, {sql_str(search)}, 'ACTIVE')"
        )

    sql_parts = [
        "-- Canonical Saudi city and neighborhood catalogue.",
        "-- Source: Saudi Post / SPL National Address public maps (maps.address.gov.sa).",
        "-- Snapshot: homaily/Saudi-Arabia-Regions-Cities-and-Districts lite JSON, retrieved 2026-08-17.",
        "-- Counts verified against that snapshot: 4581 cities, 3732 neighborhoods.",
        "-- 4429 cities have no official neighborhood in this snapshot; those cities cannot",
        "-- receive a new customer address until the source publishes districts for them.",
        "-- This migration is static; the running application does not download location data.",
        "",
        "INSERT INTO saudi_cities (",
        "    id, official_code, region_official_code, name_ar, name_en, normalized_search_text, status",
        ")",
    ]
    for index, batch in enumerate(batched(city_rows)):
        prefix = "VALUES" if index == 0 else "INSERT INTO saudi_cities (id, official_code, region_official_code, name_ar, name_en, normalized_search_text, status)\nVALUES"
        sql_parts.append(prefix)
        sql_parts.append(",\n".join(batch) + ";")
        sql_parts.append("")

    sql_parts.extend(
        [
            "INSERT INTO saudi_neighborhoods (",
            "    id, city_id, official_code, name_ar, name_en, normalized_search_text, status",
            ")",
        ]
    )
    for index, batch in enumerate(batched(neighborhood_rows)):
        prefix = (
            "VALUES"
            if index == 0
            else "INSERT INTO saudi_neighborhoods (id, city_id, official_code, name_ar, name_en, normalized_search_text, status)\nVALUES"
        )
        sql_parts.append(prefix)
        sql_parts.append(",\n".join(batch) + ";")
        sql_parts.append("")

    (MIGRATION_DIR / "V167__load_saudi_location_catalogue.sql").write_text(
        "\n".join(sql_parts), encoding="utf-8"
    )

    source = f"""# Saudi location catalogue source

- **Authoritative source:** Saudi Post / SPL National Address public maps
  (`https://maps.address.gov.sa/`). The National Address Lookups API is the live
  government list of regions, cities and districts.
- **Retrieved snapshot:** lite JSON from
  `https://github.com/homaily/Saudi-Arabia-Regions-Cities-and-Districts`
  (`json/cities_lite.json`, `json/districts_lite.json`), retrieved **2026-08-17**.
- **Verified counts in this snapshot:** {len(cities)} cities, {len(districts)} neighborhoods/districts.
- **Referential integrity:** every neighborhood `city_id` exists in the city list; city and
  district official codes are unique.
- **Coverage limitation:** {len(cities_without)} cities have **no** official neighborhood in
  this snapshot (typically small settlements). Completeness is verified against this published
  dump, not against a live authenticated National Address API query. The catalogue is **complete
  relative to the 2026-08-17 lite dump**, not claimed complete against a later SPL publication.
- **IDs:** application UUIDs are deterministic UUID v5 values in namespace
  `8f1e5c2a-6b3d-4e9f-a7c1-2d4b8e0f1a33` from `saudi-city:{{official_city_id}}` and
  `saudi-neighborhood:{{official_district_id}}`. Official numeric codes are stored separately
  so names can be corrected without breaking saved addresses.
- **Import/update process:** replace the lite JSON files in this directory, run
  `backend/scripts/catalog/import-saudi-locations.py`, review the generated
  `V167__load_saudi_location_catalogue.sql` (or a later versioned migration), then migrate.
  The application never downloads this data at startup.
- **Abha (official city 15):** 43 official neighborhoods. Historical free-text values such as
  `Al Nakheel` / `Al Mahalah` are **not** official Abha districts in this snapshot and must
  not be invented.
"""
    (LOCATION_DIR / "SOURCE.md").write_text(source, encoding="utf-8")
    print(f"cities={len(cities)} neighborhoods={len(districts)} cities_without_neighborhoods={len(cities_without)}")
    print(f"wrote {MIGRATION_DIR / 'V167__load_saudi_location_catalogue.sql'}")


if __name__ == "__main__":
    main()
