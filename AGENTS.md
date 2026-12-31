# LedgerGuard

A card authorization engine. It approves or declines simulated transactions and keeps account balances correct when many requests arrive at once.

## Sources of truth

1. `tasks/prd-card-authorization.md`: what to build
2. `docs/design-decisions/`: why it is built that way
3. `CHECKLIST.md`: progress

If they disagree, the PRD wins. Point out the conflict instead of picking silently.

## How to work

- Work on one user story at a time, in PRD order. Do not start the next one until asked.
- Explain each part in plain words before writing it. Then write it and stop for questions.
- Keep changes small. Do not add features, dependencies, or refactors that the story does not need.
- Ask before changing a design decision or a database rule.
- Use a separate branch for each story.
- Show the diff and wait for approval before every commit. Never push without being asked.
- Check off an item only after its test has run and passed. Report failures as they are.

## Stack

- Java 25, Spring Boot, Maven wrapper
- PostgreSQL in Docker, Flyway migrations
- Spring JDBC (`JdbcClient`). No JPA or Hibernate.
- JUnit 5, Mockito, Testcontainers

## Commands

These work once US-001 is done. Maven and `psql` are not installed on this machine.

Run them from the `backend/` folder.

- Start the database: `docker compose up -d`
- Run the app: `./mvnw spring-boot:run`
- Run all tests: `./mvnw verify`
- Run one test class: `./mvnw test -Dtest=ClassName`

## Rules that must never break

- `available = posted balance - held balance`
- `0 <= held balance <= posted balance`
- Held balance equals the sum of all `ACTIVE` authorizations for the account.
- There is at most one authorization per idempotency key, across all accounts.
- Lock the account row with `SELECT ... FOR UPDATE` before checking or changing its holds. This includes reversals.
- Save the authorization, held balance, and ledger entry in one database transaction.
- Send the response only after the commit succeeds.
- Never edit or delete a ledger entry.

## Code conventions

- Money is a `long` in whole cents. Names end in `Cents` or `_cents`. Never use `double` or `float`. USD only.
- Controllers handle HTTP. Services hold business rules. Repositories hold SQL.
- Use query parameters in SQL. Never build SQL by joining strings.
- Every schema change is a new Flyway migration. Never edit a committed migration.
- Enforce data rules in the database as well as in Java.

## Tests

- Every acceptance criterion about behavior needs a test.
- Database and locking tests use real PostgreSQL through Testcontainers. Do not use H2 or mock the database.
- Concurrency tests start all requests together and repeat the run.
- Never weaken, skip, or delete a test to make the build pass.

## Out of scope

Captures, cards and card status, spending limits, fraud detection, API authentication, a frontend, microservices, message brokers, and other currencies.
