-- 04_checks.sql
-- PURPOSE: make the database itself refuse zero or negative kg and prices.
-- Run once after importing agrimatch_db.sql:
--   mysql -u root agrimatch_db < db/04_checks.sql

ALTER TABLE crop_batches ADD CONSTRAINT chk_batch_qty CHECK (quantity > 0), ADD CONSTRAINT chk_batch_price CHECK (price_per_kg > 0);
ALTER TABLE buyer_requests ADD CONSTRAINT chk_req_qty CHECK (requested_quantity > 0), ADD CONSTRAINT chk_req_price CHECK (max_price_per_kg IS NULL OR max_price_per_kg > 0);
ALTER TABLE reservations ADD CONSTRAINT chk_res_qty CHECK (reserved_quantity > 0), ADD CONSTRAINT chk_res_price CHECK (agreed_price_per_kg > 0);
ALTER TABLE transactions ADD CONSTRAINT chk_tx_qty CHECK (quantity_sold > 0), ADD CONSTRAINT chk_tx_price CHECK (final_price_per_kg > 0), ADD CONSTRAINT chk_tx_total CHECK (total_amount >= 0);
