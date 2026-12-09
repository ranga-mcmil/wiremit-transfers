# Wiremit Transfers Service

First version of a transfers service: customers send USD to saved recipients.
A 3% fee applies (minimum USD 2.00); the customer pays amount + fee.
Amounts must be between USD 10 and USD 1,000.

> 🚧 Work in progress. Sections below are filled in as the project grows.

## Where I focused and why

_TODO_

## Key decisions

- **Money is stored and calculated as integer cents.** Floating point can't
  represent values like 0.1 exactly, which is unacceptable for payments.
  Amounts are converted to/from USD decimals only at the API boundary.
- **Fee = 3% rounded half-up to the cent, minimum USD 2.00.** Implemented in
  `FeeCalculator` as a pure static function with no Spring dependencies, so it is
  trivial to unit test.
- **Bugs found in the original `calculate_fee`:** (1) rate was 0.3 (30%) instead of
  0.03; (2) `fee == 2` is a comparison, not an assignment, so the minimum never
  applied; (3) `round()` dropped the cents; (4) Python's `round()` uses banker's
  rounding, not half-up; (5) floats were used for money.

- **Hand-written schema (`db/schema.sql`) with constraints enforcing the business
  rules** (amount range, minimum fee, total = amount + fee, valid statuses).
  The database rejects bad data even if application code has a bug.
- **Composite foreign key `(recipient_id, customer_id)`** guarantees a transfer's
  recipient belongs to the sending customer. The API also checks this to return a
  friendly 400.
- **`TIMESTAMPTZ` for all timestamps; status is `VARCHAR` + `CHECK`** (easier to
  evolve than a native enum).

- **`ddl-auto: validate`.** `db/schema.sql` is the source of truth; Hibernate only
  checks that entities match it. Schema drift fails at startup.
- **Configuration through environment variables** (`DB_URL`, `DB_USER`,
  `DB_PASSWORD`); `.env` is git-ignored and `.env.example` documents the keys.
- **Entities are small and read-mostly:** no Lombok, no setters, and foreign keys
  are mapped as plain ids instead of `@ManyToOne`, since the service never needs
  the related objects. Money fields are `updatable = false`.
- **`open-in-view` is disabled** so database sessions don't leak into view rendering.

- **Layered design:** controller (HTTP only) → service (business rules) → repository.
  Exceptions are translated into JSON errors in one `@RestControllerAdvice`.
- **DTOs (Java records) separate the API from the entities.** The API uses USD
  decimals; storage and calculation use integer cents. Conversion happens only in
  `Money`, using `BigDecimal` (never `double`).
- **Business limits are enforced twice:** friendly validation errors in the API and
  `CHECK` constraints in the database as the guarantee.

- **Cancel is a single atomic `UPDATE ... WHERE status = 'PENDING'`.** No
  read-then-write race: if two requests cancel (or a payment lands) at the same
  moment, only one wins and the other gets a 409.
- **All HTTP error mapping lives in one `@RestControllerAdvice`**: 400
  (validation / malformed input), 404 (missing resource), 409 (state conflict).
- **`/health` runs a real database check with a short timeout** and returns 503
  when the database is unreachable.

- **Tests run against real PostgreSQL (Testcontainers), not H2.** The schema relies on
  Postgres features (composite foreign key, `CHECK` constraints, `TIMESTAMPTZ`); testing
  on a different database would prove little. `db/schema.sql` is reused as a test
  resource so there is a single source of truth.
- **Each test starts from a known state** (`@Sql` truncates and reloads fixed data).

- **Multi-stage Dockerfile** (JDK to build, JRE to run), dependencies cached in their
  own layer, the app runs as a non-root user.
- **Compose waits for a database health check** before starting the API, so startup
  is reliable. Schema and seed data load through Postgres' init folder.
- **No database volume on purpose**, so `docker compose down` gives a clean, seeded
  database for demos. A real deployment would add a persistent volume.
- **CI runs the tests and a Docker Compose smoke test** on every push, proving the
  README's start command works on a clean machine.

- **Frontend (Next.js, one page):** create a transfer with a live fee *preview*, view a
  customer's transfers, cancel pending ones. API calls go through a Next.js rewrite
  (`/api/*`) so no CORS configuration is needed. The page runs as its own container in
  Docker Compose (multi-stage build, standalone output, non-root user). All fetch logic lives in
  `src/lib/api.ts`.
- **The fee preview duplicates the backend rule** for instant feedback; the server's
  calculation is authoritative. A `/fees/preview` endpoint would remove the duplication.



## Assumptions

- The fee is rounded **half-up** to the nearest cent (e.g. 3% of USD 101.50
  is 3.045, which becomes 3.05).
- Query (b) counts only transfers that are not `FAILED` or `CANCELLED`
  (no money moved). Change the `NOT IN` list in `db/queries.sql` to alter this.
- "This month" is calendar month in UTC (the Postgres default in Docker).
- Seed timestamps are relative to `NOW()`; run early in a month and some
  "this month" rows fall into the previous month.

- The amount range 10 to 1,000 is **inclusive**; amounts with more than 2 decimal
  places are rejected rather than rounded.
- A non-existent customer or a recipient owned by someone else in the **request
  body** is a `400`. The error message deliberately doesn't reveal which of the
  two it was for recipients, so recipient ids can't be probed.
- Error responses all share the shape `{ "status", "message", "details" }`.

- A missing customer in the URL path (`GET /customers/{id}/transfers`) is a `404`;
  a missing customer in a request body is a `400`.
- The `?status=` filter is case-sensitive (`PENDING`, `PAID`, `FAILED`,
  `CANCELLED`); anything else returns `400` listing the allowed values.
- Cancelling a transfer that is already `CANCELLED` returns `409`, not `200`.

## How to run

Requires Docker.

    cp .env.example .env
    docker compose up --build

The API is then available at http://localhost:8080 (try `GET /health`). PostgreSQL
starts first; `db/schema.sql` and `db/seed.sql` are loaded automatically on first start.

Run the three reporting queries:

    docker compose exec db psql -U transfers_user -d transfers -f /db/queries.sql

Reset to a fresh, re-seeded database: `docker compose down && docker compose up`.

The web page is at http://localhost:3000 (it starts with the rest of the stack).
For frontend development with hot reload, run `npm install && npm run dev` inside
`frontend/` while the API is up.

## How to run the tests


Requires Docker (the integration tests start a real PostgreSQL with Testcontainers).

    cd backend
    ./mvnw test

- **Unit tests:** `FeeCalculatorTest` (the fee rules and boundaries) and `MoneyTest`.
- **Integration tests:** every endpoint, including invalid input, 404 and 409 cases,
  run through MockMvc against a real PostgreSQL 16 container loaded with `db/schema.sql`.

## What I didn't finish

- The "database unreachable → `/health` returns 503" path was verified manually, not
  by an automated test.

## What I'd do next

- Pagination on the transfers list.
- Idempotency keys on `POST /transfers` so retries can't create duplicates.
- A catch-all handler so unexpected errors also use the `ApiError` shape.
- Component and end-to-end tests for the page.