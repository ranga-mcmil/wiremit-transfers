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

## Assumptions

- The fee is rounded **half-up** to the nearest cent (e.g. 3% of USD 101.50
  is 3.045, which becomes 3.05).

## How to run

_TODO_

## How to run the tests

_TODO_

## What I didn't finish

_TODO_

## What I'd do next

_TODO_