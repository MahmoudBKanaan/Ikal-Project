#!/bin/sh
set -eu
db=ikal_ops_demo
actual=$(psql -U ikal -d "$db" -Atqc 'select current_database()')
[ "$actual" = "$db" ] || exit 1
# Seeds run once. Normal restarts preserve edits and orders made during the demo.
seeded=$(psql -U ikal -d "$db" -Atqc "select to_regclass('public.demo_dataset_version') is not null")
if [ "$seeded" = t ]; then
  complete=$(psql -U ikal -d "$db" -Atqc 'select exists(select 1 from demo_dataset_version where version=1)')
  if [ "$complete" = t ]; then
    echo 'Demo data already initialized; preserving it.'
    exit 0
  fi
fi
psql -U ikal -d "$db" -v ON_ERROR_STOP=1 -f /seed/scripts/dev/seed-dev-dataset.sql
psql -U ikal -d "$db" -v ON_ERROR_STOP=1 -f /seed/scripts/dev/seed-dev-complete-dataset.sql
psql -U ikal -d "$db" -v ON_ERROR_STOP=1 -f /seed/scripts/dev/seed-dev-delivery-couriers.sql
cp /seed/catalog/luqma/items.csv /tmp/ikal-luqma-items.csv
psql -U ikal -d "$db" -v ON_ERROR_STOP=1 -f /seed/scripts/catalog/sync-luqma-catalog.sql
psql -U ikal -d "$db" -v ON_ERROR_STOP=1 -f /seed/scripts/catalog/sync-luqma-offers.sql
psql -U ikal -d "$db" -v ON_ERROR_STOP=1 -f /seed/scripts/dev/apply-business-portfolio.sql
psql -U ikal -d "$db" -v ON_ERROR_STOP=1 -f /seed/scripts/dev/apply-business-public-content.sql
psql -U ikal -d "$db" -v ON_ERROR_STOP=1 -f /seed/scripts/dev/seed-luqma-customer-catalog-orders.sql
psql -U ikal -d "$db" -v ON_ERROR_STOP=1 -f /seed/demo/seed-demo.sql
psql -U ikal -d "$db" -v ON_ERROR_STOP=1 -f /seed/demo/seed-demo-workflows.sql
