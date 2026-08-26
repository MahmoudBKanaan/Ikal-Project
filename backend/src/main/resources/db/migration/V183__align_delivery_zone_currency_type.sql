-- Match the JPA String mapping used by DeliveryZone (VARCHAR(3), not CHAR(3)).
ALTER TABLE delivery_zones
    ALTER COLUMN currency TYPE VARCHAR(3) USING btrim(currency);
