# ADR-004: Use pessimistic row locking

**Status:** Proposed

## Problem
Two requests can read the same balance and both approve. Together they can overspend the account.

## Alternatives
- **Pessimistic locking:** `SELECT ... FOR UPDATE` on the account row.
- **Optimistic locking:** a version number, with a retry on conflict.
- **Atomic conditional update:** update only if enough funds remain.

## Evaluation
All three can prevent overspending. Optimistic locking retries often when one account is busy. The conditional update holds the lock for the least time, but the idempotency check and record must be fitted around it.

Weighted scores: pessimistic 84, conditional update 74, optimistic 67 (max 95). See `concurrency-analysis.md`.

## Selected approach
Lock the account row at the start of each authorization or reversal. Use PostgreSQL's default Read Committed isolation. Set a lock timeout so requests cannot wait forever.

## Justification
Correctness is the main goal. One lock covers the balance check, the idempotency check, and all writes. The cost is that requests for one account wait for each other.

Each operation locks only one account, so two operations cannot deadlock by locking accounts in opposite order.

## Validation
- 100 concurrent $10 requests on $500 give 50 approvals and 50 declines on every run.
- The same test without `FOR UPDATE` is run once to show that the test can detect the race.
- Week 4 compares one busy account with load spread over 100 accounts.
