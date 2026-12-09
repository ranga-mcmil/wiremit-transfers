-- Sample data. All names and emails are fake.
-- IDs are NOT specified, so the auto-increment sequences stay in sync
-- (on a fresh database they are assigned 1, 2, 3, ...).
-- Timestamps are relative to NOW(), so the demo always looks fresh.

INSERT INTO customers (full_name, email) VALUES
    ('Tendai Moyo',     'tendai.moyo@example.com'),      -- id 1
    ('Rudo Chikwanha',  'rudo.chikwanha@example.com'),   -- id 2
    ('Farai Ndlovu',    'farai.ndlovu@example.com'),     -- id 3
    ('Chipo Dube',      'chipo.dube@example.com');       -- id 4 (never sends a transfer)

INSERT INTO recipients (customer_id, full_name) VALUES
    (1, 'Tariro Moyo'),         -- id 1, belongs to customer 1
    (1, 'Blessing Sibanda'),    -- id 2, belongs to customer 1
    (2, 'Nyasha Chikwanha'),    -- id 3, belongs to customer 2
    (3, 'Tatenda Ncube'),       -- id 4, belongs to customer 3
    (3, 'Anesu Mlambo');        -- id 5, belongs to customer 3

-- Columns: customer, recipient, amount, fee, total (all in cents), status, created_at
-- Fees follow the rule: 3% rounded half-up, minimum 200.
INSERT INTO transfers
    (customer_id, recipient_id, amount_cents, fee_cents, total_cents, status, created_at)
VALUES
    (1, 1,  10000,  300,  10300, 'PAID',      NOW() - INTERVAL '3 days'),
    (1, 1,   2500,  200,   2700, 'PAID',      NOW() - INTERVAL '1 day'),
    (1, 2,  50000, 1500,  51500, 'PENDING',   NOW() - INTERVAL '5 hours'),
    (1, 2,   4000,  200,   4200, 'CANCELLED', date_trunc('month', NOW()) - INTERVAL '10 days'),
    (2, 3, 100000, 3000, 103000, 'PAID',      NOW() - INTERVAL '2 days'),
    (2, 3,   7500,  225,   7725, 'PENDING',   NOW() - INTERVAL '10 minutes'),
    (2, 3,   1000,  200,   1200, 'FAILED',    NOW() - INTERVAL '6 hours'),
    (3, 4,  25000,  750,  25750, 'PAID',      date_trunc('month', NOW()) - INTERVAL '3 days'),
    (3, 4,  15000,  450,  15450, 'PENDING',   NOW() - INTERVAL '2 days'),
    (3, 5,  60000, 1800,  61800, 'PAID',      NOW() - INTERVAL '4 hours'),
    (3, 5,   5000,  200,   5200, 'CANCELLED', NOW() - INTERVAL '1 day'),
    (3, 4,   8000,  240,   8240, 'PENDING',   NOW() - INTERVAL '30 minutes');
