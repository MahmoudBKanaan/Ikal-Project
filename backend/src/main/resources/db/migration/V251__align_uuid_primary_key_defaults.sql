ALTER TABLE management_order_command_receipts
    ALTER COLUMN id SET DEFAULT uuid_generate_v4();

ALTER TABLE saudi_cities
    ALTER COLUMN id SET DEFAULT uuid_generate_v4();

ALTER TABLE saudi_neighborhoods
    ALTER COLUMN id SET DEFAULT uuid_generate_v4();
