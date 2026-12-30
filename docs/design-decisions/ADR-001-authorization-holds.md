# ADR-001: Use authorization holds

**Status:** Proposed

## Problem
An approved request must stop the same money from being spent again. We need a way to represent that.

## Alternatives
- **Direct deduction:** subtract the amount from the balance on approval. Add it back on reversal.
- **Authorization holds:** keep the posted balance unchanged and track reserved funds separately.

## Evaluation
Direct deduction is simpler, with one number to update. But it hides the difference between money spent and money reserved.

Holds keep both numbers visible and are closer to how card authorization works. They need more consistency control.

## Selected approach
Authorization holds. `available = posted - held`.

## Justification
Authorization and reversal map directly to placing and releasing a hold. The model also leaves room to add capture later without changing the existing fields.

In this version, the posted balance is set when the account is created. Authorizations and reversals change only the held balance.

## Validation
- Approving $100 on a $500 account gives held $100 and available $400.
- Reversing it gives held $0 and available $500.
- `held = sum of ACTIVE authorizations` after every test.
