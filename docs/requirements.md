# LedgerGuard Engineering Requirements

## 1. Functional requirements

| ID | Requirement | Acceptance criteria |
|---|---|---|
| FR-01 | Account management | `POST /accounts` creates an account with an initial balance of zero or more. `GET /accounts/{id}` returns its balance and available balance. |
| FR-02 | Authorization | `POST /authorizations` with an `accountId`, `amountCents` and an `Idempotency-Key` header returns APPROVED or DECLINED. INSUFFICIENT_FUNDS is the only decline reason. |
| FR-03 | Balance validation | A request is approved only if its amount is at most the available balance. |
| FR-04 | Decision history | Every approval, decline, reversal and rejected reversal adds one ledger entry. `GET /accounts/{id}/ledger` returns an account's entries, oldest first. `GET /authorizations/{id}` returns one authorization. |
| FR-05 | Duplicate prevention | Repeating a request with the same idempotency key and body returns the original response and creates no new record. The same key with a different body returns 409. |
| FR-06 | Concurrency control | Concurrent requests never push active holds above the posted balance. |
| FR-07 | Reversal | `POST /authorizations/{id}/reversal` releases an active hold exactly once. No idempotency key is needed. Repeating it returns the same record and changes nothing. |
| FR-08 | Error handling | Invalid amounts and request bodies return 400, and unknown accounts return 404, with no data changed. Reversing a declined authorization (409) or an unknown one (404) changes no balance but records a rejected reversal. |

## 2. Non-functional requirements

| ID | Requirement | Measure |
|---|---|---|
| NFR-01 | Data consistency | All invariants in section 4 hold after every test run. |
| NFR-02 | Performance | Throughput, average, p95, and p99 latency recorded at 1, 10, 25, 50, and 100 users. The p95 target is set from the Week 4 baseline. |
| NFR-03 | Reliability | Each injected failure leaves the database consistent without manual repair. |
| NFR-04 | Scalability | Compare results for one busy account and for load spread over 100 accounts. |
| NFR-05 | Maintainability | Controllers hold no business rules. SQL lives only in repositories. |
| NFR-06 | Testability | Business rules run in unit tests without a database. Database code runs against real PostgreSQL in Testcontainers. |
| NFR-07 | Security | All input is validated and all SQL is parameterized. No real card data is accepted or stored. |

## 3. Constraints

| Constraint | Value |
|---|---|
| Budget | $0-$25 |
| Time | 5 weeks |
| Language | Java 25 |
| Database | PostgreSQL |
| Environment | Local development machine |
| External services | No paid financial APIs |
| Data | Synthetic only |

## 4. Invariants

These must be true after every committed operation.

| ID | Invariant |
|---|---|
| INV-1 | `available = posted balance - held balance` |
| INV-2 | `0 <= held balance <= posted balance` |
| INV-3 | `held balance = sum of amounts of all ACTIVE authorizations for the account` |
| INV-4 | At most one authorization exists for each `idempotency_key` |
| INV-5 | Every authorization amount is greater than zero |
| INV-6 | Every approval, decline and reversal has exactly one ledger entry, and ledger entries are never updated or deleted |

## 5. Transaction lifecycle

```mermaid
stateDiagram-v2
    [*] --> ACTIVE: enough funds (APPROVED)
    [*] --> DECLINED: not enough funds
    ACTIVE --> REVERSED: reversal
    DECLINED --> [*]
    REVERSED --> [*]
```

| From | To | Effect on held balance |
|---|---|---|
| New request | ACTIVE (decision APPROVED) | Increases by the amount |
| New request | DECLINED | None |
| ACTIVE | REVERSED | Decreases by the amount |

DECLINED and REVERSED are final. A second reversal returns the existing REVERSED record and changes nothing. Reversing a DECLINED authorization returns an error.

An invalid request, such as a negative amount or an unknown account, is rejected before it enters this lifecycle. It is not stored as a decline.

### Ledger table

The ledger is append-only. The database rejects any update or delete on it.

| Column | Can be empty |
|---|---|
| Entry type | No |
| Decision | No |
| Reason | Yes |
| Amount | Yes, when unknown |
| Account ID | Yes, when unknown |
| Authorization ID | Yes, when unknown |
| Creation time | No |

## 6. Traceability matrix

| Requirement | Component | Design decision | Test | Evidence |
|---|---|---|---|---|
| FR-01 | AccountController, AccountService | ADR-002 | Create an account, then read it | Returned balance equals the input |
| FR-02 | AuthorizationController, AuthorizationService | ADR-001 | $100 available, $40 request | APPROVED; available is $60 |
| FR-03 | AuthorizationService | ADR-001, ADR-002 | $100 available, $150 request | DECLINED; held balance unchanged |
| FR-04 | LedgerRepository | ADR-007 | Run several operations, then read history | Every decision is present |
| FR-05 | AuthorizationService, unique constraint | ADR-005 | Send the same request 10 times | 1 record, 1 authorization ID |
| FR-06 | AccountRepository, AuthorizationService | ADR-004 | 100 concurrent $10 requests on $500 | 50 approved, 50 declined, every run |
| FR-07 | AuthorizationService | ADR-001, ADR-004 | Reverse once, twice, and concurrently | Hold released once |
| FR-08 | TransactionValidator, GlobalExceptionHandler | ADR-002 | Zero, negative, non-integer, unknown account | 4xx response; no rows changed |
| NFR-01 | Database schema | ADR-006 | Run invariant queries after every test | 0 violations |
| NFR-02 | Whole system | ADR-004 | Load test at five user levels | Results table |
| NFR-03 | AuthorizationService | ADR-006 | Stop the database during requests | 0 invariant violations after restart |
