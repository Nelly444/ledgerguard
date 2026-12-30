# PRD: LedgerGuard Card Authorization Engine (Version 1)

## 1. Introduction

LedgerGuard is a backend API that decides whether a transaction is approved or declined.

When a transaction is approved, the engine places an **authorization hold**: it reserves the amount so it cannot be spent twice. A **reversal** cancels a hold and frees the money. Every decision is written to a **ledger**, an append-only history that is never edited or deleted.

The engine must handle money, retries and concurrent requests correctly.

## 2. Goals

- Approve or decline each request based on the account's available balance.
- Never approve more than the available balance, even when requests arrive at the same moment.
- Never act twice on the same request when a client retries it.
- Allow an approved hold to be reversed exactly once.
- Keep a complete, unchangeable record of every decision.

## 3. Terms

| Term | Meaning |
|---|---|
| Account | Holds a balance. Identified by its account ID. |
| Balance | The money in the account. It does not change in version 1, because there are no captures. |
| Hold | An amount reserved by an approved authorization. |
| Available balance | Balance minus the total of all active holds. |
| Minor units | The smallest unit of a currency. 1050 means $10.50. |
| Idempotency key | A unique value the client sends so that a retried request is processed once. |

## 4. User Stories

"Typecheck passes" means `./mvnw compile` succeeds in `backend/`. "Tests pass" means `./mvnw verify` succeeds.

### US-001: Set up the project
**Description:** As a developer, I want a running application connected to a database so that features can be built on it.

**Acceptance Criteria:**
- [ ] Spring Boot project in `backend/`, built with the Maven wrapper
- [ ] A Docker Compose file starts PostgreSQL
- [ ] Database migrations run automatically at startup (Flyway)
- [ ] `GET /actuator/health` returns status `UP` when the database is reachable
- [ ] A test starts the application against a real PostgreSQL container (Testcontainers)
- [ ] Typecheck passes
- [ ] Tests pass

### US-002: Create and view accounts
**Description:** As a developer, I want to create accounts with an opening balance so that there is something to authorize against.

**Acceptance Criteria:**
- [ ] `POST /accounts` with an opening balance returns 201 with an account ID
- [ ] `GET /accounts/{id}` returns balance and available balance
- [ ] A negative or non-integer balance returns 400
- [ ] An unknown account ID returns 404
- [ ] Typecheck passes
- [ ] Tests pass

### US-003: Store authorizations and ledger entries
**Description:** As a developer, I need tables for holds and decisions so that they persist.

**Acceptance Criteria:**
- [ ] Migration adds an authorizations table with account, amount, status (`ACTIVE`, `REVERSED`, `DECLINED`) and creation time
- [ ] Migration adds a ledger table with entry type, decision, reason, amount, account ID, authorization ID and creation time (amount, account ID and authorization ID may be empty when unknown)
- [ ] The database rejects any update or delete on the ledger table
- [ ] Typecheck passes
- [ ] Tests pass

### US-004: Authorize a transaction
**Description:** As a merchant system, I want to request an authorization so that I learn whether the account can pay.

**Acceptance Criteria:**
- [ ] `POST /authorizations` accepts an `accountId` and `amountCents`
- [ ] If the amount is less than or equal to the available balance, the response is `APPROVED` and a hold is created
- [ ] If the amount is greater, the response is `DECLINED` with reason `INSUFFICIENT_FUNDS` and no hold is created
- [ ] An unknown `accountId` returns 404 and is not stored as a decline
- [ ] `INSUFFICIENT_FUNDS` is the only decline reason
- [ ] An amount that is zero, negative or not an integer returns 400
- [ ] Every approval and decline adds one ledger entry, in the same database transaction as the decision
- [ ] Typecheck passes
- [ ] Tests pass

### US-005: Handle concurrent authorizations
**Description:** As an account owner, I want simultaneous requests to be checked correctly so that my account cannot be overspent.

**Acceptance Criteria:**
- [ ] The account row is locked while its available balance is checked and the hold is created
- [ ] Test: with a balance of 1000, 20 simultaneous requests of 100 give exactly 10 approvals and 10 declines
- [ ] Typecheck passes
- [ ] Tests pass

### US-006: Protect against duplicate requests
**Description:** As a merchant system, I want to retry safely so that a network failure does not create a second hold.

**Acceptance Criteria:**
- [ ] `POST /authorizations` without an `Idempotency-Key` header returns 400
- [ ] Repeating a request with the same key and body returns the original response, with no new hold or ledger entry
- [ ] Using the same key with a different body returns 409
- [ ] Idempotency keys are unique across all accounts, enforced by a database constraint
- [ ] Test: 10 simultaneous requests with the same key create exactly one hold and one ledger entry
- [ ] Test: the same key sent at the same time for two different accounts gives one decision and one 409, and the rejected account gets no hold or ledger entry
- [ ] Typecheck passes
- [ ] Tests pass

### US-007: Reverse an authorization
**Description:** As a merchant system, I want to cancel a hold so that the money becomes available again.

**Acceptance Criteria:**
- [ ] `POST /authorizations/{id}/reversal` changes an `ACTIVE` authorization to `REVERSED`
- [ ] The available balance increases by the held amount
- [ ] The account row is locked before the authorization's status is checked
- [ ] Reversing an already reversed authorization returns the same record and changes nothing, with no new ledger entry
- [ ] Reversing a declined authorization returns 409 and records a rejected reversal in the ledger
- [ ] An unknown authorization ID returns 404 and records a rejected reversal
- [ ] No `Idempotency-Key` header is required
- [ ] Test: two simultaneous reversals both return the same `REVERSED` record, release the hold once and add one ledger entry
- [ ] Typecheck passes
- [ ] Tests pass

### US-008: View decision history
**Description:** As a developer, I want to see what was decided and why so that I can audit the engine.

**Acceptance Criteria:**
- [ ] `GET /authorizations/{id}` returns the amount, current status and creation time
- [ ] `GET /accounts/{id}/ledger` returns that account's entries, oldest first
- [ ] Typecheck passes
- [ ] Tests pass

### US-009: Document the project
**Description:** As a new developer, I want to run and understand the project quickly.

**Acceptance Criteria:**
- [ ] README explains how to start the database, run the application and run the tests
- [ ] README has an example request and response for each endpoint
- [ ] README explains how overspending and duplicate requests are prevented
- [ ] Every command in the README has been run and works
- [ ] Typecheck passes

## 5. Functional Requirements

- **FR-1:** All amounts are whole numbers in minor units. Floating-point types are never used for money.
- **FR-2:** The system uses a single currency (USD).
- **FR-3:** An authorization is approved only if the amount is less than or equal to the available balance.
- **FR-4:** Available balance is the balance minus all `ACTIVE` holds, and is never negative.
- **FR-5:** A decision, its hold, its ledger entry and its idempotency record are saved together or not at all.
- **FR-6:** `POST /authorizations` requires an idempotency key, unique across all accounts. Reversals do not.
- **FR-7:** A reversal always releases the full held amount.
- **FR-8:** Ledger entries are never updated or deleted.
- **FR-9:** Every approval, decline, reversal and rejected reversal is recorded.
- **FR-10:** Malformed requests (400, unknown account 404 and 409 key conflicts) and repeated reversals are not decisions and are not recorded in the ledger.

## 6. Non-Goals

Version 1 does not include:

- Captures (charging a held amount)
- Card status checks (blocked, expired)
- Spending limits (per transaction or daily)
- Partial reversals
- Automatic expiry of holds
- Multiple currencies
- A user interface
- User login or API authentication
- Connections to real card networks

Because there is no authentication, the application is for local use only and must not be exposed to the internet.

## 7. Technical Considerations

- Java 25 (installed on the development machine), Spring Boot and PostgreSQL. Check the official documentation for compatible versions before setup.
- Maven wrapper (`./mvnw`), so Maven does not need to be installed.
- PostgreSQL runs in Docker, both for local use and for tests.

## 8. Success Metrics

- All acceptance criteria are covered by automated tests that pass.
- The concurrency tests in US-005, US-006 and US-007 pass on 20 consecutive runs.
- A new reader can start the application and make an authorization by following only the README.

## 9. Open Questions

- Should holds expire automatically in version 2?
- Should captures or spending limits come first in version 2?
