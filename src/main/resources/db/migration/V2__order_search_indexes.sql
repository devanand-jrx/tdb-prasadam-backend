CREATE INDEX ix_orders_temple ON orders (temple_id, id);
CREATE INDEX ix_orders_temple_collection_date ON orders (temple_id, collection_date, id);
CREATE INDEX ix_orders_temple_status ON orders (temple_id, status, id);
CREATE INDEX ix_orders_temple_phone ON orders (temple_id, phone, id);
