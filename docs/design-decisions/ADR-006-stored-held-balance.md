# ADR-006: Store the held balance on the account

**Status:** Proposed

## Problem
Every authorization needs the total of active holds. We need to decide whether to calculate it or store it.

## Alternatives
- **Calculate it:** sum ACTIVE authorizations on each request.
- **Store held balance:** keep a running total on the account.
- **Store available balance only:** keep one spendable number.

## Evaluation
Calculating has one source of truth, but reads more rows as active holds grow. Storing the available balance loses the split between posted and held funds. A stored held balance is fast, but it must always match the authorization records.

## Selected approach
Store `held_balance_cents` on the account. Update it in the same database transaction as the authorization record.

## Justification
The account row is already locked and read for each request, so the total comes at no extra query. The database can also enforce `0 <= held <= posted` with a check constraint on that row.

## Validation
- After every integration, concurrency, and failure test, compare the stored total with the sum of ACTIVE authorizations. The difference must be 0.
- Force an error between the two writes and confirm that both roll back.
