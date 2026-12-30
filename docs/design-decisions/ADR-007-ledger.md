# ADR-007: Record decisions in an append-only ledger

**Status:** Proposed

## Problem
An authorization holds only its current status. After a reversal it no longer shows that it was approved, and a rejected reversal leaves no trace. We need a history that can be audited.

## Alternatives
- **Authorization records only:** no extra table, but each status change overwrites the last one.
- **Append-only ledger table:** one new row for each decision, never changed.
- **Event sourcing:** store only events and derive balances and status from them.

## Evaluation
Authorization records alone cannot show what happened over time. Event sourcing keeps a full history, but every balance check would depend on derived state, which is more than this version needs. A ledger table keeps the history at the cost of one extra write.

## Selected approach
A ledger table alongside the authorizations table. Every approval, decline, reversal and rejected reversal adds one row, in the same database transaction as the change it describes. The database rejects any update or delete on the table. The columns are listed in `requirements.md`, section 5.

Replayed requests, repeated reversals and invalid requests add no row.

## Justification
The authorization answers "what is the state now" and the ledger answers "what was decided and when". The held balance on the account stays the source for balance checks.

## Validation
- An approval followed by a reversal leaves two ledger rows.
- An update or delete on the ledger fails.
- Force the ledger write to fail and confirm that the authorization and held balance roll back.
