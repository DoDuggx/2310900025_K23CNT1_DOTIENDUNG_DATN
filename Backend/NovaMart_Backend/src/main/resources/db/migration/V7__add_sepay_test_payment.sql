ALTER TABLE orders
    DROP CHECK ck_orders_method,
    ADD CONSTRAINT ck_orders_method CHECK (payment_method IN ('COD', 'BANK_TRANSFER', 'VNPAY', 'SIMULATED', 'SEPAY_TEST'));

ALTER TABLE payments
    ADD COLUMN sepay_transaction_id BIGINT NULL,
    ADD CONSTRAINT uq_payments_sepay_transaction UNIQUE (sepay_transaction_id);
