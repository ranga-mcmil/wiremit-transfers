-- Reset everything and restart the id counters at 1.
TRUNCATE transfers, recipients, customers RESTART IDENTITY CASCADE;

INSERT INTO customers (full_name, email) VALUES
    ('Test Customer One', 'one@example.com'),   -- id 1
    ('Test Customer Two', 'two@example.com');   -- id 2

INSERT INTO recipients (customer_id, full_name) VALUES
    (1, 'Recipient of One'),                    -- id 1
    (2, 'Recipient of Two');                    -- id 2

INSERT INTO transfers
    (customer_id, recipient_id, amount_cents, fee_cents, total_cents, status, created_at)
VALUES
    (1, 1, 10000, 300, 10300, 'PENDING', '2026-01-01T10:00:00Z'),   -- id 1
    (1, 1,  5000, 200,  5200, 'PAID',    '2026-01-02T10:00:00Z'),   -- id 2
    (1, 1,  2500, 200,  2700, 'PENDING', '2026-01-03T10:00:00Z');   -- id 3