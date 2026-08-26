-- Order selections can originate from either the legacy item-specific tables
-- or the reusable specification-group tables. These columns are immutable
-- identity snapshots that have already been validated by the pricing engine,
-- so a foreign key to only one source model incorrectly rejects reusable
-- options during order creation.
ALTER TABLE order_item_specification_options
  DROP CONSTRAINT IF EXISTS order_item_specification_options_specification_id_fkey,
  DROP CONSTRAINT IF EXISTS order_item_specification_options_option_id_fkey;

COMMENT ON COLUMN order_item_specification_options.specification_id IS
  'Validated source id from item_specifications or specification_groups';
COMMENT ON COLUMN order_item_specification_options.option_id IS
  'Validated source id from item_specification_options or specification_group_options';
