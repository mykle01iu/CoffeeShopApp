ALTER TABLE notifications
    ADD COLUMN event_key VARCHAR(150) NULL,
    ADD COLUMN audience_tier VARCHAR(30) NULL,
    ADD CONSTRAINT uq_notifications_event_key UNIQUE (event_key);
