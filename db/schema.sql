-- Wiremit transfers service: database schema (PostgreSQL 16)
-- Money is stored as integer cents (USD 10.00 = 1000).

CREATE TABLE customers (
    id          BIGSERIAL    PRIMARY KEY,
    full_name   VARCHAR(100) NOT NULL,
    email       VARCHAR(255) NOT NULL UNIQUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE recipients (
    id          BIGSERIAL    PRIMARY KEY,
    customer_id BIGINT       NOT NULL REFERENCES customers (id),
    full_name   VARCHAR(100) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    -- Needed so transfers can reference (recipient, owner) as a pair.
    CONSTRAINT recipients_id_customer_unique UNIQUE (id, customer_id)
);

CREATE TABLE transfers (
    id            BIGSERIAL   PRIMARY KEY,
    customer_id   BIGINT      NOT NULL REFERENCES customers (id),
    recipient_id  BIGINT      NOT NULL,
    amount_cents  BIGINT      NOT NULL,
    fee_cents     BIGINT      NOT NULL,
    total_cents   BIGINT      NOT NULL,
    status        VARCHAR(10) NOT NULL DEFAULT 'PENDING',
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT transfers_amount_range
        CHECK (amount_cents BETWEEN 1000 AND 100000),
    CONSTRAINT transfers_min_fee
        CHECK (fee_cents >= 200),
    CONSTRAINT transfers_total_is_amount_plus_fee
        CHECK (total_cents = amount_cents + fee_cents),
    CONSTRAINT transfers_status_valid
        CHECK (status IN ('PENDING', 'PAID', 'FAILED', 'CANCELLED')),

    -- The recipient must belong to the SAME customer who sends the transfer.
    CONSTRAINT transfers_recipient_owner_fk
        FOREIGN KEY (recipient_id, customer_id)
        REFERENCES recipients (id, customer_id)
);

-- Postgres does not index foreign key columns automatically.
CREATE INDEX idx_recipients_customer ON recipients (customer_id);

-- Serves "a customer's transfers, newest first" (GET /customers/{id}/transfers).
CREATE INDEX idx_transfers_customer_created ON transfers (customer_id, created_at DESC);