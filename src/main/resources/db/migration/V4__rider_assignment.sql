ALTER TABLE orders
ADD COLUMN assigned_rider_id UUID
REFERENCES riders(id);

CREATE INDEX idx_orders_assigned_rider
ON orders(assigned_rider_id);