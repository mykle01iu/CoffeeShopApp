ALTER TABLE orders
    ADD COLUMN refund_amount DECIMAL(15,2) NULL,
    ADD COLUMN refund_confirmed_at DATETIME NULL,
    ADD COLUMN refund_confirmed_by VARCHAR(150) NULL,
    ADD COLUMN refund_reference VARCHAR(100) NULL,
    ADD COLUMN refund_reason VARCHAR(500) NULL,
    ADD COLUMN refund_idempotency_key VARCHAR(100) NULL,
    ADD CONSTRAINT uq_orders_refund_idempotency_key UNIQUE (refund_idempotency_key);
