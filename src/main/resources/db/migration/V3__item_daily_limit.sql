ALTER TABLE items ADD COLUMN daily_limit INT CHECK (daily_limit > 0);
