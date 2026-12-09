-- (a) PENDING transfers older than 1 hour, with customer and recipient names
SELECT t.id,
       c.full_name                       AS customer,
       r.full_name                       AS recipient,
       ROUND(t.amount_cents / 100.0, 2)  AS amount_usd,
       t.created_at
FROM transfers t
JOIN customers  c ON c.id = t.customer_id
JOIN recipients r ON r.id = t.recipient_id
WHERE t.status = 'PENDING'
  AND t.created_at < NOW() - INTERVAL '1 hour'
ORDER BY t.created_at;


-- (b) Total amount and total fees per customer for this month, highest first.
-- Assumption: FAILED and CANCELLED transfers are excluded (no money moved).
SELECT c.id,
       c.full_name                        AS customer,
       COUNT(t.id)                        AS transfers,
       ROUND(SUM(t.amount_cents) / 100.0, 2) AS total_amount_usd,
       ROUND(SUM(t.fee_cents)    / 100.0, 2) AS total_fees_usd
FROM customers c
JOIN transfers t ON t.customer_id = c.id
WHERE t.created_at >= date_trunc('month', NOW())
  AND t.created_at <  date_trunc('month', NOW()) + INTERVAL '1 month'
  AND t.status NOT IN ('FAILED', 'CANCELLED')
GROUP BY c.id, c.full_name
ORDER BY total_amount_usd DESC;


-- (c) Customers who have never sent a transfer
SELECT c.id, c.full_name, c.email
FROM customers c
WHERE NOT EXISTS (
    SELECT 1
    FROM transfers t
    WHERE t.customer_id = c.id
);