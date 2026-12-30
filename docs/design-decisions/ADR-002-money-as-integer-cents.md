# ADR-002: Store money as integer cents

**Status:** Proposed

## Problem
Amounts must be exact. Rounding errors in balances are not acceptable.

## Alternatives
- **`double`:** fast, but cannot store values like 0.10 exactly.
- **`BigDecimal`:** exact, and good for rates and fractions. Needs rules for scale and rounding.
- **`long` cents:** exact for whole cents, with simple comparison and addition.

## Evaluation
This project only adds, subtracts, and compares amounts. It has no interest, fees, or currency conversion, so it does not need fractions of a cent.

## Selected approach
Java `long` and PostgreSQL `BIGINT`. Field names end in `Cents` or `_cents`. The first version supports USD only.

## Justification
It is exact and simple, and the unit is clear from the name. It matches the `amountCents` field in the API.

## Validation
- Boundary tests at one cent below, equal to, and one cent above the available balance.
- Zero and negative amounts are rejected by the API and by a database check constraint.
- Additions use `Math.addExact`, so an overflow throws an error.
