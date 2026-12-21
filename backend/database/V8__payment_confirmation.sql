-- Phase 7: manual payment confirmation audit.
ALTER TABLE orders
    ADD COLUMN payment_confirmed_at DATETIME NULL,
    ADD COLUMN payment_confirmed_by VARCHAR(150) NULL,
    ADD COLUMN payment_reference VARCHAR(100) NULL,
    ADD COLUMN payment_note VARCHAR(500) NULL;
