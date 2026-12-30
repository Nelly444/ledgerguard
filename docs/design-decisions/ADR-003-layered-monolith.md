# ADR-003: Use a layered modular monolith

**Status:** Proposed

## Problem
We need a structure that keeps financial data consistent and can be built in five weeks.

## Alternatives
- **Layered modular monolith:** one application and one database.
- **Microservices:** separate services for accounts, authorization, and transactions.
- **Event-driven:** requests processed asynchronously through a broker.

## Evaluation
Microservices can scale and deploy separately, but an authorization would span services. Event-driven design separates components, but the client needs a decision right away. The monolith has one deployment and one database transaction.

Weighted scores: monolith 114, event-driven 57, microservices 50 (max 120). See `technology-comparison.md`.

## Selected approach
One Spring Boot application with controller, service, repository, and domain layers. Authorization is a single entity that holds the current state. A separate append-only ledger table records every decision (see [ADR-007](ADR-007-ledger.md)). There is no Transaction table.

## Justification
The hold, its record and the ledger entry must change together. One local database transaction does this. One authorization entity is enough because the lifecycle has only authorization and reversal.

## Validation
- An authorization uses exactly one database transaction.
- Controllers contain no business rules, and services contain no SQL.
- Business rules can be unit tested without starting Spring.
