# Wiremit Transfers Service
 
First version of a transfers service: customers send USD to saved recipients.
A 3% fee applies (minimum USD 2.00); the customer pays amount + fee.
Amounts must be between USD 10 and USD 1,000.
 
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
 
## Where I focused and why
 
I chose to focus on the **backend and the database**: correctness, data
integrity and reliability. This is a payments service, and the cost of a bug
there is real money, so I spent my time where mistakes hurt most.
 
- **Money correctness.** Amounts are integer cents end to end, converted with
  `BigDecimal` only at the API edge. I found five bugs in the original fee
  function (listed under Key decisions) and rewrote it as a pure function
  with boundary tests on both sides of the minimum-fee switch and the
  half-cent rounding cases.
- **Integrity enforced in the database, not just the code.** The business
  rules (amount range, minimum fee, total = amount + fee, valid statuses) are
  named `CHECK` constraints, and a composite foreign key guarantees a
  recipient belongs to the sending customer. The API validates too, for
  friendly errors, but the database is the guarantee.
- **Concurrency.** Cancel is a single atomic `UPDATE ... WHERE status =
  'PENDING'`, so two simultaneous cancels (or a payment landing at the same
  moment) can't corrupt a transfer. One wins, the other gets a 409.
- **Predictable behaviour.** A layered design, one error format, and every
  status code (400/404/409/503) mapped in a single place, with edge cases
  written down under Assumptions.
- **Reporting queries.** The three required queries are written with the
  traps in mind (`NOT EXISTS` instead of `NOT IN`, half-open date ranges,
  decimal division for cents) and the seed data is designed to exercise each.
- **Tests I can trust.** Integration tests run against a real PostgreSQL via
  Testcontainers, because the schema depends on Postgres features that H2
  would not exercise.
- **Easy to run and verify.** One `docker compose up --build` starts
  everything, and CI runs the tests plus a Compose smoke test on every push.
 
**Deliberately lighter:** the frontend. It is a single time-boxed page that
shows the API working (create with a fee preview, list, cancel). It has no
automated tests and duplicates the fee rule for the live preview. I also left
out pagination, authentication and idempotency keys; they are listed under
"What I'd do next".
 
## API Reference
 
Base URL: `http://localhost:8080`
 
Conventions:
 
- Request and response bodies are JSON.
- Money is expressed in **USD decimals** with two places (`66.67`); internally
  it is stored as integer cents.
- Timestamps are ISO-8601 in UTC, e.g. `2026-12-09T08:15:30.123456Z`.
 
### Endpoints
 
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/health` | Checks API and database availability. |
| `POST` | `/transfers` | Creates a new transfer. |
| `GET` | `/transfers/{id}` | Retrieves a transfer by ID. |
| `PATCH` | `/transfers/{id}/cancel` | Cancels a pending transfer. |
| `GET` | `/customers/{id}/transfers` | Lists a customer's transfers. |
 
### The transfer object
 
```json
{
  "id": 13,
  "customerId": 1,
  "recipientId": 1,
  "amount": 66.67,
  "fee": 2.00,
  "total": 68.67,
  "status": "PENDING",
  "createdAt": "2026-12-09T08:15:30.123456Z"
}
```
 
`status` is one of `PENDING`, `PAID`, `FAILED` or `CANCELLED`. New transfers
always start as `PENDING`. `total` is `amount + fee`.
 
### Create a Transfer
 
`POST /transfers`
 
Request body:
 
```json
{
  "customerId": 1,
  "recipientId": 1,
  "amount": 66.67
}
```
 
The fee is calculated by the server (3%, rounded half-up to the cent, minimum
USD 2.00); clients cannot set it. In the example above, 3% of 66.67 is only
2.0001, so the minimum applies: fee `2.00`, total `68.67`.
 
**Responses:**
- `201 Created`: transfer created. The body is the transfer object and a
  `Location: /transfers/{id}` header points at it.
- `400 Bad Request`: see the table below.
 
| Problem | `message` / `details` |
|---|---|
| Amount below 10.00 | `Validation failed` / `amount: must be at least 10.00` |
| Amount above 1000.00 | `Validation failed` / `amount: must be at most 1000.00` |
| More than 2 decimal places | `Validation failed` / `amount: must have at most 2 decimal places` |
| Missing field | `Validation failed` / `customerId: is required` (one entry per missing field) |
| Unknown customer | `Customer 999 does not exist` |
| Recipient missing or owned by another customer | `Recipient 3 does not exist or does not belong to customer 1` |
| Body missing, not JSON, or wrong type (e.g. `"amount": "abc"`) | `Request body is missing or is not valid JSON` |
 
### Get a Transfer
 
`GET /transfers/{id}`
 
**Responses:**
- `200 OK`: the transfer object.
- `400 Bad Request`: the id is not a number, e.g. `Invalid value 'abc' for parameter 'id'`.
- `404 Not Found`: `Transfer 999 not found`.
 
### Cancel a Transfer
 
`PATCH /transfers/{id}/cancel`
 
Cancels a transfer if its current status is `PENDING`. The check and the
change happen in one atomic database statement.
 
**Responses:**
- `200 OK`: the transfer object, now with status `CANCELLED`.
- `404 Not Found`: `Transfer 999 not found`.
- `409 Conflict`: the transfer is not `PENDING` (including one that is already
  cancelled), e.g. `Transfer 1 cannot be cancelled because its status is PAID`.
 
### List Customer Transfers
 
`GET /customers/{id}/transfers`
 
Returns an array of transfer objects, newest first. A customer with no
transfers returns `[]`.
 
**Query parameters:**
 
| Parameter | Required | Description |
|---|---|---|
| `status` | No | Filters by `PENDING`, `PAID`, `FAILED` or `CANCELLED` (case-sensitive). |
 
Example:
 
`GET /customers/3/transfers?status=PENDING`
 
**Responses:**
- `200 OK`: transfers retrieved (possibly an empty array).
- `400 Bad Request`: invalid status filter, e.g.
  `Invalid value 'BOGUS' for parameter 'status'. Allowed values: [PENDING, PAID, FAILED, CANCELLED]`.
- `404 Not Found`: `Customer 999 not found`.
 
### Health Check
 
`GET /health`
 
Opens a real database connection and validates it (waiting at most 2 seconds;
connection attempts time out after 3 seconds), so it reports quickly when the
database is down.
 
**Responses:**
- `200 OK`: `{ "status": "ok" }`
- `503 Service Unavailable`: `{ "status": "error", "message": "Database unreachable" }`
 
This endpoint has its own small response shape and does not use the error
format below.
 
### Error Responses
 
All errors from the transfer endpoints share one structure. `details` is a list
of strings: one entry per failed field for validation errors, and empty (`[]`)
otherwise.
 
```json
{
  "status": 400,
  "message": "Validation failed",
  "details": ["amount: must be at least 10.00"]
}
```
 
```json
{
  "status": 404,
  "message": "Transfer 999 not found",
  "details": []
}
```
 
| Status | Used for |
|---|---|
| `400` | Validation failures, malformed input, unknown customer or bad recipient in a request body, bad path or query values. |
| `404` | A resource named in the URL does not exist. |
| `409` | The request conflicts with the resource's current state (cancelling a non-pending transfer). |
 
Unexpected server errors (`500`) do not yet use this shape; see "What I'd do
next".
 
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
 
- Only `PENDING → CANCELLED` is implemented. `PAID` and `FAILED` would be set by a
  payment-provider integration (out of scope); the seed data includes them so
  listing, filtering and the reporting queries have realistic data.
 
- **Recipients are per-customer saved contacts, not accounts.** A `recipients` row
  belongs to exactly one customer, as the brief describes. A person who is both a
  customer and someone's recipient is not linked across the two tables.
 
## What I didn't finish
 
- The "database unreachable → `/health` returns 503" path was verified manually, not
  by an automated test.
- The frontend has no automated tests.
- Interactive API documentation (Swagger UI / OpenAPI) is not set up. The API Reference above cover every endpoint.
 
## What I'd do next
 
- Pagination on the transfers list.
- Idempotency keys on `POST /transfers` so retries can't create duplicates.
- Replace the hand-run SQL with Flyway migrations.
- A catch-all handler so unexpected errors also use the `ApiError` shape.
- Add Spring Boot Actuator for real monitoring alongside the custom `/health`.
- Component and end-to-end tests for the page.
- Generate OpenAPI docs with springdoc so the API Reference can't drift from the code.
- Authentication and per-customer access control.
- Optionally link a recipient to an existing customer (nullable `linked_customer_id`)
  if Wiremit needs to know when a recipient is also a customer.
 