ALTER TABLE orders ADD COLUMN cancelled_at TIMESTAMP(6) WITH TIME ZONE;

CREATE INDEX ix_orders_temple_placed_at ON orders (temple_id, placed_at);
