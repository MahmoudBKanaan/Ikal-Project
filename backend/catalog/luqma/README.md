# Luqma menu catalog

This directory is the source of truth for the Luqma (`LUQMA`) menu.

- `items.csv` contains the 73 canonical items in five app categories, with bilingual names, prices,
  calories, and image paths.
- `images/01.webp` through `images/73.webp` are the public 1:1 menu images.
- `source/` retains the original workbook exports for audit only. Runtime imports
  do not read them, which prevents spreadsheet formatting from affecting data loads.

From `backend`, prepare images with:

```powershell
pnpm --dir scripts/catalog install --frozen-lockfile
pnpm --dir scripts/catalog normalize:luqma-images
```

Synchronize the catalog into the local development database from `backend` with:

```powershell
.\scripts\catalog\sync-luqma-catalog.ps1
```

The catalog sync also loads ten published, item-specific offers. Each offer is
linked by deterministic UUID to one of the real 73 catalog rows, has a valid
price below that item's current price, and uses the matching catalog image.
To refresh only the offers, run:

```powershell
.\scripts\catalog\sync-luqma-offers.ps1
```

The SQL script is intentionally guarded so it only runs against
`ikal_ops_dev`. It removes the old Luqma catalog and its local synthetic
dependent records, then inserts exactly the 73 rows in `items.csv`. Other brands
are never touched.
