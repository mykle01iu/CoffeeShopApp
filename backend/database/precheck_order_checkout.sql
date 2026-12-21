-- Optional precheck for installations whose legacy order_details table predates line_total.
-- Run manually and review result; V4 intentionally does not add or overwrite line_total.
-- If INFORMATION_SCHEMA.COLUMNS returns no row, a reviewed reverse-compatible schema change
-- must add line_total before application deployment. Existing values must not be overwritten.
SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'order_details'
  AND COLUMN_NAME = 'line_total';
