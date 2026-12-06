ALTER TABLE orders
    DROP CHECK ck_orders_method,
    ADD CONSTRAINT ck_orders_method CHECK (payment_method IN ('COD', 'BANK_TRANSFER', 'VNPAY', 'SIMULATED')),
    ADD COLUMN idempotency_key VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin,
    ADD COLUMN request_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin,
    ADD CONSTRAINT uq_orders_idempotency UNIQUE (user_id, idempotency_key),
    ADD CONSTRAINT ck_orders_idempotency_pair CHECK ((idempotency_key IS NULL) = (request_hash IS NULL)),
    ADD INDEX ix_orders_user_created (user_id, created_at, id),
    ADD INDEX ix_orders_status_created (status, created_at, id);

ALTER TABLE payments ADD INDEX ix_payments_order_attempt (order_id, id);
