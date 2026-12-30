# LedgerGuard: Technology and Architecture Comparison

## 1. Architecture concepts

**A. Layered modular monolith.** One Spring Boot application with controllers, services, and repositories. One PostgreSQL database.

```
Client -> Controller -> Service -> Repository -> PostgreSQL
```

**B. Microservices.** Separate account, authorization, and transaction services, each with its own data.

```
Client -> Authorization Service -> Account Service -> Account DB
                 |
                 +-> Transaction Service -> Transaction DB
```

**C. Event-driven.** Requests become events that consumers process later.

```
Client -> API -> Message broker -> Authorization consumer -> PostgreSQL
```

### Decision matrix

Ratings go from 1 (poor) to 5 (good). For time and complexity, 5 means the least time and the least complexity. The ratings are judgments, not measurements.

| Criterion | Weight | A. Monolith | B. Microservices | C. Event-driven |
|---|---|---|---|---|
| Implementation time | 5 | 5 | 2 | 2 |
| Complexity | 4 | 5 | 1 | 2 |
| Data consistency | 5 | 5 | 2 | 2 |
| Performance | 3 | 4 | 3 | 4 |
| Maintainability | 3 | 4 | 3 | 3 |
| Testing | 4 | 5 | 2 | 2 |
| **Weighted score (max 120)** | | **114** | **50** | **57** |

**Choice: A.** The hold, the authorization record and the ledger entry must change together. In one database, one transaction does that. In B, the same change crosses services. In C, the client would have to wait for a decision made later. See ADR-003.

## 2. Data consistency concepts

| Concept | How it works | Strength | Cost |
|---|---|---|---|
| Calculate active holds | Sum ACTIVE authorizations on each request | One source of truth | Work grows with the number of active holds |
| Maintain held balance | Store the running total on the account | Fast check on one row | Two places must change together |
| Maintain available balance | Store only spendable funds | Simplest check | Posted funds and holds are no longer visible separately |

**Choice: maintain held balance.** The sum is still used in tests to verify the stored total. See ADR-006.

## 3. Technology choices

| Need | Choice | Alternative | Reason |
|---|---|---|---|
| Language | Java 25 | - | Set by the project constraints |
| Framework | Spring Boot | Plain Java HTTP server | Provides REST, transactions, and test support |
| Database | PostgreSQL | MySQL, H2 | Row locks, check constraints, and good documentation |
| Data access | Spring JDBC (`JdbcClient`) | JPA / Hibernate | The SQL and the locks stay visible |
| Migrations | Flyway | Liquibase | Plain SQL files |
| Build | Maven | Gradle | Set by the roadmap |
| Unit tests | JUnit 5, Mockito | TestNG | Included in Spring Boot's test starter |
| Database tests | Testcontainers | H2 in memory | Tests run on real PostgreSQL, so locking behaves the same |
| Load tests | k6 | Apache JMeter | Test scripts are small text files that fit in Git |
| API documentation | OpenAPI / Swagger | Hand-written | Generated from the code |
| CI | GitHub Actions | Jenkins | No server to run |

Expected cost: $0.
