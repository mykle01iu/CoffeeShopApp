-- MySQL 8.0, one-time additive migration. Take a Railway backup before running.
-- Existing User entity/schema has no phone column; adding it nullable preserves every row.
-- Record this count and compare it with users_after at the end.
SELECT COUNT(*) AS users_before FROM users;

ALTER TABLE users
    ADD COLUMN phone VARCHAR(16) NULL AFTER email;

-- Run this check after backfilling any existing numbers and BEFORE adding the index.
-- Expected result: zero rows. Normalize +84 numbers to 0xxxxxxxxx before backfill.
SELECT phone, COUNT(*) AS duplicate_count
FROM users
WHERE phone IS NOT NULL
GROUP BY phone
HAVING COUNT(*) > 1;

-- Proceed only when the query above returns zero rows.
ALTER TABLE users
    ADD CONSTRAINT uq_users_phone UNIQUE (phone);

-- MySQL permits multiple NULL values in a UNIQUE index, so legacy accounts remain valid.
SELECT COUNT(*) AS users_after FROM users;
SHOW INDEX FROM users WHERE Key_name = 'uq_users_phone';
