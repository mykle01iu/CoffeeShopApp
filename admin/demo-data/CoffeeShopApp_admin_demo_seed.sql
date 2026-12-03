-- Admin demo orders for the local coffee_shop database.
-- Requires CoffeeShopApp_seed_ngay5.sql and tables created by the backend first.
-- Safe to rerun: uses a dedicated .invalid customer and fixed demo timestamps.
-- The customer's password hash is random and intentionally has no distributed password.

USE coffee_shop;
START TRANSACTION;

INSERT INTO users (name, email, password, role, created_at)
SELECT 'Admin Demo Customer', 'demo.customer@example.invalid',
       '$2a$10$t4SaXUZV9pIb73a8hvRr3OQGk/ZEX42seLIAzYoEaMQht8QAF1Iai',
       'USER', NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM users WHERE email = 'demo.customer@example.invalid'
);

SET @demo_user_id = (
    SELECT id FROM users WHERE email = 'demo.customer@example.invalid' LIMIT 1
);
SET @coffee_id = (
    SELECT id FROM products WHERE category = 'COFFEE' AND available = 1 ORDER BY id LIMIT 1
);
SET @tea_id = (
    SELECT id FROM products WHERE category = 'TEA' AND available = 1 ORDER BY id LIMIT 1
);
SET @coffee_price = (SELECT price FROM products WHERE id = @coffee_id);
SET @tea_price = (SELECT price FROM products WHERE id = @tea_id);

INSERT INTO orders (user_id, total_amount, status, created_at)
SELECT @demo_user_id, @coffee_price * 2, 'PENDING', '2026-12-03 09:15:00'
WHERE @demo_user_id IS NOT NULL AND @coffee_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM orders
      WHERE user_id = @demo_user_id AND created_at = '2026-12-03 09:15:00'
  );

INSERT INTO orders (user_id, total_amount, status, created_at)
SELECT @demo_user_id, @tea_price * 2, 'PREPARING', '2026-12-03 09:45:00'
WHERE @demo_user_id IS NOT NULL AND @tea_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM orders
      WHERE user_id = @demo_user_id AND created_at = '2026-12-03 09:45:00'
  );

INSERT INTO orders (user_id, total_amount, status, created_at)
SELECT @demo_user_id, @coffee_price + @tea_price, 'COMPLETED', '2026-12-03 10:15:00'
WHERE @demo_user_id IS NOT NULL AND @coffee_id IS NOT NULL AND @tea_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM orders
      WHERE user_id = @demo_user_id AND created_at = '2026-12-03 10:15:00'
  );

SET @pending_order_id = (
    SELECT id FROM orders WHERE user_id = @demo_user_id AND created_at = '2026-12-03 09:15:00' LIMIT 1
);
SET @preparing_order_id = (
    SELECT id FROM orders WHERE user_id = @demo_user_id AND created_at = '2026-12-03 09:45:00' LIMIT 1
);
SET @completed_order_id = (
    SELECT id FROM orders WHERE user_id = @demo_user_id AND created_at = '2026-12-03 10:15:00' LIMIT 1
);

INSERT INTO order_details (order_id, product_id, product_name, unit_price, quantity, line_total)
SELECT @pending_order_id, p.id, p.name, p.price, 2, p.price * 2
FROM products p
WHERE p.id = @coffee_id AND @pending_order_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM order_details d WHERE d.order_id = @pending_order_id);

INSERT INTO order_details (order_id, product_id, product_name, unit_price, quantity, line_total)
SELECT @preparing_order_id, p.id, p.name, p.price, 2, p.price * 2
FROM products p
WHERE p.id = @tea_id AND @preparing_order_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM order_details d WHERE d.order_id = @preparing_order_id);

INSERT INTO order_details (order_id, product_id, product_name, unit_price, quantity, line_total)
SELECT @completed_order_id, p.id, p.name, p.price, 1, p.price
FROM products p
WHERE p.id IN (@coffee_id, @tea_id) AND @completed_order_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM order_details d WHERE d.order_id = @completed_order_id);

INSERT INTO order_status_history (order_id, from_status, to_status, changed_by, changed_at)
SELECT @pending_order_id, NULL, 'PENDING', 'demo-seed@localhost', '2026-12-03 09:15:00'
WHERE @pending_order_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM order_status_history h
                  WHERE h.order_id = @pending_order_id AND h.to_status = 'PENDING');

INSERT INTO order_status_history (order_id, from_status, to_status, changed_by, changed_at)
SELECT @preparing_order_id, 'PENDING', 'PREPARING', 'demo-seed@localhost', '2026-12-03 09:45:00'
WHERE @preparing_order_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM order_status_history h
                  WHERE h.order_id = @preparing_order_id AND h.to_status = 'PREPARING');

INSERT INTO order_status_history (order_id, from_status, to_status, changed_by, changed_at)
SELECT @completed_order_id, 'PENDING', 'PREPARING', 'demo-seed@localhost', '2026-12-03 10:16:00'
WHERE @completed_order_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM order_status_history h
                  WHERE h.order_id = @completed_order_id AND h.to_status = 'PREPARING');

INSERT INTO order_status_history (order_id, from_status, to_status, changed_by, changed_at)
SELECT @completed_order_id, 'PREPARING', 'COMPLETED', 'demo-seed@localhost', '2026-12-03 10:30:00'
WHERE @completed_order_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM order_status_history h
                  WHERE h.order_id = @completed_order_id AND h.to_status = 'COMPLETED');

COMMIT;

SELECT id, customer_name, status, total_amount, created_at
FROM (
    SELECT o.id, u.name AS customer_name, o.status, o.total_amount, o.created_at
    FROM orders o JOIN users u ON u.id = o.user_id
    WHERE u.email = 'demo.customer@example.invalid'
) AS demo_orders
ORDER BY created_at;
