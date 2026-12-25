ALTER TABLE orders
ADD COLUMN delivery_latitude DOUBLE PRECISION,
ADD COLUMN delivery_longitude DOUBLE PRECISION;

ALTER TABLE orders
ADD CONSTRAINT chk_order_delivery_coordinates
CHECK (
    (delivery_latitude IS NULL AND delivery_longitude IS NULL)
    OR
    (delivery_latitude IS NOT NULL AND delivery_longitude IS NOT NULL)
);