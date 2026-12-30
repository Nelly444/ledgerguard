# ADR-005: Replay matching requests and reject changed ones

**Status:** Proposed

## Problem
A client may retry because it never got a response. The retry must not place a second hold. We also need a rule for a reused key with different request data.

## Alternatives
For a repeated key with a different payload:
- **Return the original response:** simple, but the client may think the new request succeeded.
- **Return an error:** shows the client that it reused a key by mistake.

For storage:
- **Separate idempotency table:** useful when many operations share it.
- **Key on the authorization record:** one less table and one less write.

## Evaluation
Only authorization needs a key in this version. Its record already holds the account, amount, and decision, so a retry can be compared and answered from that row.

## Selected approach
- Store the key on the authorization, unique on `idempotency_key` across all accounts.
- Same key and body (account and amount): return the original response.
- Same key with a different body: return 409 Conflict.
- Replay declines as well as approvals.
- Look up the key while holding the account lock.

A replay returns the decision from the original request, even if that authorization was later reversed. The current state is available from `GET /authorizations/{id}`.

## Same key at the same time on two accounts
The account lock does not help here, because each request locks a different row. The unique constraint on `idempotency_key` decides the result:

1. Both requests lock their own account, look up the key and find nothing.
2. Request A inserts its authorization. Request B then tries to insert the same key, and PostgreSQL makes B wait for A's transaction to end.
3. If A commits, B's insert fails with a unique violation. B's whole transaction rolls back, so it leaves no authorization, hold or ledger entry. The application turns this error into 409 Conflict.
4. If A rolls back, B's insert succeeds and B continues as a new request.

Only a violation of the idempotency key constraint becomes 409. Other database errors are not treated as key conflicts.

A reused key sent with an unknown account returns 404, not 409. The account is looked up and locked before the key, so the request stops there.

## Justification
A retry gets the same answer as the first attempt. A client mistake is reported instead of hidden. The unique constraint protects the data even if the application check has a bug.

## Validation
- The same request sent 10 times, in sequence and concurrently, gives 1 record and 1 authorization ID.
- The same key with a different amount returns 409 and changes no data.
- A replayed decline stays declined even after funds become available.
- The same key sent for a second account returns 409.
- The same key sent at the same time for two accounts gives one authorization and one 409.
