BEGIN;

CREATE TEMP TABLE customers (id INTEGER PRIMARY KEY);
CREATE TEMP TABLE orders (id INTEGER PRIMARY KEY, customer_id INTEGER);
INSERT INTO customers VALUES (10), (20), (30);
INSERT INTO orders VALUES (1, 10), (2, 10), (3, NULL);

-- Original NOT IN: no rows.
SELECT c.id FROM customers AS c
WHERE c.id NOT IN (SELECT o.customer_id FROM orders AS o)
ORDER BY c.id;

-- Correlated absence check: 20, 30.
SELECT c.id FROM customers AS c
WHERE NOT EXISTS (
    SELECT 1 FROM orders AS o WHERE o.customer_id = c.id
)
ORDER BY c.id;

-- NOT IN with non-null inputs: 20, 30.
SELECT c.id FROM customers AS c
WHERE c.id NOT IN (
    SELECT o.customer_id FROM orders AS o WHERE o.customer_id IS NOT NULL
)
ORDER BY c.id;

DELETE FROM orders;

-- Both forms return 10, 20, 30 against an empty order table.
SELECT c.id FROM customers AS c
WHERE c.id NOT IN (SELECT o.customer_id FROM orders AS o)
ORDER BY c.id;

SELECT c.id FROM customers AS c
WHERE NOT EXISTS (
    SELECT 1 FROM orders AS o WHERE o.customer_id = c.id
)
ORDER BY c.id;

CREATE TEMP TABLE feed_orders (
    id INTEGER PRIMARY KEY,
    tenant_id INTEGER NOT NULL,
    created_at TIME NOT NULL
);
INSERT INTO feed_orders VALUES
    (105, 7, '12:01:00'),
    (104, 7, '12:00:00'),
    (103, 7, '12:00:00'),
    (102, 7, '11:59:00'),
    (106, 8, '12:00:00');

-- First page: 105, 104.
SELECT id FROM feed_orders
WHERE tenant_id = 7
ORDER BY created_at DESC, id DESC
LIMIT 2;

INSERT INTO feed_orders VALUES (107, 7, '12:02:00');

-- Timestamp-only cursor: 102. It misses 103.
SELECT id FROM feed_orders
WHERE tenant_id = 7 AND created_at < '12:00:00'
ORDER BY created_at DESC, id DESC
LIMIT 2;

-- Offset after the insert: 104, 103. It repeats 104.
SELECT id FROM feed_orders
WHERE tenant_id = 7
ORDER BY created_at DESC, id DESC
LIMIT 2 OFFSET 2;

-- Compound cursor: 103, 102.
SELECT id FROM feed_orders
WHERE tenant_id = 7 AND (created_at, id) < ('12:00:00', 104)
ORDER BY created_at DESC, id DESC
LIMIT 2;

ROLLBACK;
