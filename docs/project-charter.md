# Project Charter

**Project:** LedgerGuard: Card Authorization Engine
**Duration:** 5 weeks
**Budget:** $0-$25

## Problem

A payment system must decide whether to approve a purchase based on the money available in an account. This gets hard when many requests hit the same account at once.

Example: an account has $500. At about the same time, 100 requests arrive for $10 each. If each request reads the $500 balance before the others finish, all 100 could be approved. That is $1,000 of approvals against $500.

The same system must also handle retries. If a client never gets a response and sends the request again, the customer must not be charged twice.

## Objective

Build a Java backend that authorizes transactions and keeps account balances correct under concurrent load. It will:

1. Accept authorization requests through a REST API.
2. Validate the account and the request.
3. Check available funds.
4. Approve or decline the request.
5. Stop concurrent requests from overspending an account.
6. Stop repeated requests from creating duplicate authorizations.
7. Record every decision in an append-only ledger that can be audited.
8. Produce measured performance and reliability results.

## Scope

| Included | Not included |
|---|---|
| Accounts and balances | Real payment networks |
| Authorization with approve and decline decisions | Real card processing |
| Authorization holds | Real cardholder data |
| Reversal of an authorization | PCI DSS compliance claims |
| Idempotency | Production fraud models |
| Concurrency control | React frontend |
| Append-only decision ledger | Microservices |
| Automated, load, and failure tests | Capture and settlement (possible extension) |

All data is synthetic. This is an educational simulator, not a payment processor.

## Intended users

| User | Need |
|---|---|
| API client (simulated merchant) | Send a request and get a clear decision. Retry safely. |
| Developer | Run, test, and change the system locally. |

## Success criteria

- With $500 available and 100 concurrent $10 requests, exactly 50 are approved and 50 declined.
- That result holds on every repeated run.
- The same request sent 10 times creates one authorization.
- A failed operation leaves no partial update in the database.
- Throughput and p95 latency are measured and recorded with the test environment.

## Milestones

| Week | Result |
|---|---|
| 1 | Problem, requirements, and design decisions documented |
| 2 | Design finished; application skeleton connects to the database |
| 3 | Core authorization engine works and is tested |
| 4 | Concurrency, load, and failure results recorded |
| 5 | One or two optimizations measured; repository published |
