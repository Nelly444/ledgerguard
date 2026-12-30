# LedgerGuard: Transactions, Concurrency, and Idempotency

## 1. ACID in this project

| Property | What it means here |
|---|---|
| Atomicity | The authorization record, the held balance and the ledger entry are saved together, or none is. |
| Consistency | Constraints reject invalid data, such as a held balance above the posted balance. |
| Isolation | Two requests on one account cannot both spend the same funds. |
| Durability | A committed decision survives an application or database restart. |

## 2. PostgreSQL isolation levels

| Level | Behavior | Meaning for this project |
|---|---|---|
| Read Committed (default) | Each statement sees data committed before that statement began | A plain read followed by an update can still race, so a lock is needed |
| Repeatable Read | The whole transaction sees one snapshot | Conflicting updates fail and must be retried |
| Serializable | Results match some one-at-a-time order | Safe, but transactions can fail and must be retried |

**Plan:** Read Committed with `SELECT ... FOR UPDATE`. A request that waits for the lock reads the latest committed row when the lock is released.

## 3. Concurrency control options

### A. Pessimistic locking

```sql
SELECT posted_balance_cents, held_balance_cents
FROM accounts WHERE id = ? FOR UPDATE;
```

Other requests that want this row lock wait until the transaction ends.

### B. Optimistic locking

```sql
UPDATE accounts
SET held_balance_cents = ?, version = version + 1
WHERE id = ? AND version = ?;
```

Zero rows updated means another request got there first. Read again and retry.

### C. Atomic conditional update

```sql
UPDATE accounts
SET held_balance_cents = held_balance_cents + ?
WHERE id = ? AND posted_balance_cents - held_balance_cents >= ?;
```

Zero rows updated means there were not enough funds, or the account does not exist.

### Decision matrix

Ratings go from 1 (poor) to 5 (good). For complexity, 5 means the simplest. The ratings are judgments. Week 4 measurements may change the performance row.

| Criterion | Weight | Pessimistic | Optimistic | Conditional update |
|---|---|---|---|---|
| Correctness | 5 | 5 | 5 | 4 |
| Implementation complexity | 3 | 4 | 3 | 3 |
| Performance | 4 | 3 | 3 | 5 |
| Maintainability | 3 | 5 | 3 | 3 |
| Testability | 4 | 5 | 3 | 4 |
| **Weighted score (max 95)** | | **84** | **67** | **74** |

- **Pessimistic:** the balance check, idempotency check, and writes all happen under one lock. That is easy to follow and test. Requests for one account must wait.
- **Optimistic:** correct, but 100 requests on one account would cause many retries.
- **Conditional update:** the shortest lock time. The idempotency check and the record need extra care around it. It is a good candidate for the Week 5 optimization.

**Choice: pessimistic locking.** See ADR-004.

## 4. Idempotency options

| Option | Result |
|---|---|
| Check in application code only | Two simultaneous copies can both pass the check |
| Unique database constraint only | Safe, but every duplicate appears as a database error |
| Check under the account lock, plus a unique constraint | Duplicates are handled normally, and the constraint is a backup |

**Choice: the third option.** The key is unique across all accounts.

| Situation | Behavior |
|---|---|
| Same key, same body (account and amount) | Return the original response |
| Same key, different body | Return 409 Conflict and change nothing |
| Original was declined | Return the same decline |
| Original failed before commit | Nothing was stored, so the retry runs as new |

See ADR-005.

## 5. Planned authorization flow

```
Validate the request format
BEGIN
  Lock the account row              (not found -> roll back, 404)
  Look up idempotency_key
    found, same account and amount  -> return the original response
    found, different                -> roll back, 409
  available = posted - held
  IF amount <= available
    insert the authorization as ACTIVE (decision APPROVED)
    add the amount to held balance
  ELSE
    insert the authorization as DECLINED
  insert the ledger entry
COMMIT
Send the response
```

The response goes out only after the commit succeeds.

**Rule:** every operation that changes a held balance locks the account row first. Reversal reads the authorization to find its account, locks the account, then reads the authorization's status again before changing it.
