-- REVIEW ONLY. Do not execute without schema review and deployment approval.
-- Existing historical orders retain their payment state and manual confirmation flow.
ALTER TABLE orders
    ADD COLUMN payment_code VARCHAR(40) NULL,
    ADD COLUMN payment_expires_at DATETIME NULL,
    ADD UNIQUE KEY uk_orders_payment_code (payment_code);

CREATE TABLE sepay_transactions (
    id BIGINT NOT NULL PRIMARY KEY,
    order_id BIGINT NULL,
    outcome VARCHAR(40) NOT NULL,
    payload TEXT NOT NULL,
    received_at DATETIME NOT NULL,
    CONSTRAINT fk_sepay_order FOREIGN KEY (order_id) REFERENCES orders(id)
);
