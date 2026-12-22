-- Expand OTP purpose to hold EMAIL_CHANGE:<email> while preserving existing OTP rows.
-- purpose is not indexed; 320 characters fit a utf8mb4 composite index within MySQL's
-- 3072-byte InnoDB limit when combined with user_id and used_at.

ALTER TABLE otp_codes
    MODIFY COLUMN purpose VARCHAR(320) NOT NULL;

CREATE INDEX idx_otp_codes_user_purpose_used
    ON otp_codes (user_id, purpose, used_at);
