# LedgerGuard Project Checklist

Check an item only when the evidence exists.

## Week 1: Problem definition and research

- [x] Project charter: `docs/project-charter.md`
- [x] Functional and non-functional requirements: `docs/requirements.md`
- [x] Transaction lifecycle: `docs/requirements.md`, section 5
- [x] ACID and isolation research: `docs/concurrency-analysis.md`
- [x] Locking comparison: `docs/concurrency-analysis.md`
- [x] Idempotency comparison: `docs/concurrency-analysis.md`
- [x] Hand calculations: `docs/engineering-calculations.md`
- [x] Three architecture concepts and decision matrix: `docs/technology-comparison.md`
- [x] Draft decision records: `docs/design-decisions/`
- [ ] Review the matrix ratings and change any you disagree with
- [ ] Review each ADR and change its status from Proposed to Accepted
- [ ] Create the GitHub repository and commit these files

**Milestone:** you can explain the problem, the constraints, and why the architecture fits.

## Week 2: System design

- [ ] Finalize the architecture and draw the diagram
- [ ] Entity relationship diagram
- [ ] Database schema with constraints
- [ ] Transaction states and allowed transitions
- [ ] API request, response, and error formats
- [ ] Sequence diagram: approve, decline, duplicate, and database failure paths
- [ ] Confirm the consistency invariants
- [ ] Spring Boot and Maven project
- [ ] PostgreSQL running locally with Docker Compose
- [ ] First Flyway migration
- [ ] One integration test that reaches the database

**Milestone:** the design is documented and the application connects to its database.

## Week 3: Implementation

- [ ] Account creation and lookup
- [ ] Available balance calculation
- [ ] Transaction authorization
- [ ] Database transaction handling and rollback
- [ ] Account row locking
- [ ] Idempotency
- [ ] Reversal
- [ ] Append-only ledger and decision history
- [ ] Input validation and error handling
- [ ] Unit tests
- [ ] Database integration tests
- [ ] Record new design decisions

**Milestone:** individual and sequential transactions work, and the core rules are tested.

## Week 4: Testing and validation

- [ ] Configurable transaction simulator
- [ ] Test A: one account, 100 requests of $10, $500 available
- [ ] Test A repeated many times with the same result
- [ ] Test B: one account, random amounts
- [ ] Test C: 100 accounts, 10 requests each
- [ ] Test D: 100 requests, 20% duplicates
- [ ] Test E: artificial database delays
- [ ] Insufficient balance and reversal tests
- [ ] Same request sent 10 times
- [ ] Load tests at 1, 10, 25, 50, and 100 users
- [ ] Throughput, average, p95, and p99 latency recorded
- [ ] CPU, RAM, OS, Java, PostgreSQL, and connection pool settings recorded
- [ ] Failure tests: database down, timeout, restart, invalid operation, failed reversal
- [ ] Test report and list of bottlenecks

**Milestone:** repeatable evidence shows whether the design is correct under load.

## Week 5: Optimization and delivery

- [ ] Find the biggest bottleneck and its cause
- [ ] Implement one or two improvements
- [ ] Rerun the original tests
- [ ] Before-and-after comparison
- [ ] Recheck all invariants
- [ ] Swagger documentation
- [ ] Docker Compose
- [ ] GitHub Actions
- [ ] README and final documentation
- [ ] Publish the repository

**Milestone:** a documented, tested, reproducible project with measured results.

## Optional Week 6

- [ ] Transactional outbox
- [ ] JMS broker (ActiveMQ Artemis)
- [ ] Event consumer
- [ ] Retry handling and dead-letter queue

## Final validation

**Requirements and design**
- [x] Project charter and problem statement
- [x] Functional and non-functional requirements
- [x] Engineering calculations
- [x] Architecture alternatives evaluated
- [ ] Architecture and database diagrams
- [ ] Design decisions reviewed and accepted

**Implementation**
- [ ] Java and Spring Boot application
- [ ] REST APIs documented
- [ ] PostgreSQL integrated
- [ ] Authorization logic
- [ ] Concurrency control
- [ ] Idempotency
- [ ] Reversal

**Testing**
- [ ] Functional tests pass
- [ ] Database integration tests pass
- [ ] 100-request concurrency experiment
- [ ] Duplicate request experiment
- [ ] Database failure scenarios
- [ ] Throughput and latency measured
- [ ] Balance invariants verified

**Optimization and delivery**
- [ ] At least one bottleneck investigated
- [ ] At least one optimization evaluated
- [ ] Before-and-after measurements recorded
- [ ] Docker setup
- [ ] CI pipeline
- [ ] README and engineering documentation
