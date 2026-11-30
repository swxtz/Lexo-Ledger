# Project Roadmap - Lexo Ledger

This document outlines the development milestones, architectural goals, and engineering deliverables for **Lexo Ledger**, a high-concurrency core banking and double-entry ledger API built with Java, Spring Boot 4.2, PostgreSQL, Redis, and RabbitMQ.

---

## Phase 1: Foundation and Data Modeling
**Status:** In Progress

* [x] Initialize Spring Boot 4.2 project with Maven and Virtual Threads enabled.
* [x] Configure local infrastructure via Docker Compose (PostgreSQL, Redis, RabbitMQ).
* [x] Implement Flyway database migrations (`V1__create_initial_schema.sql`) for `users`, `wallets`, `transactions`, and `ledger_entries`.
* [ ] Map JPA entities with strict precision (`NUMERIC(19,4)`) and optimistic locking (`@Version`).
* [ ] Configure global exception handling returning RFC 9457 Problem Details (`application/problem+json`).
* [ ] Expose OpenAPI / Swagger UI documentation for REST endpoints.

---

## Phase 2: Authentication and Wallet Management
**Status:** Planned

* [ ] Configure stateless Spring Security with OAuth2 Resource Server and JWT validation.
* [ ] Implement user registration (`POST /api/v1/auth/register`) with BCrypt password hashing and automatic wallet initialization.
* [ ] Implement user authentication (`POST /api/v1/auth/login`) issuing signed JWT access tokens.
* [ ] Build wallet balance retrieval (`GET /api/v1/wallets/me`) scoped to the authenticated principal.
* [ ] Build paginated ledger statement endpoint (`GET /api/v1/wallets/me/statement`).

---

## Phase 3: Core Ledger Engine and Concurrency Control
**Status:** Planned

* [ ] Implement external deposit flow (`POST /api/v1/deposits`) generating single `CREDIT` ledger entries.
* [ ] Implement peer-to-peer transfer engine (`POST /api/v1/transfers`) enforcing double-entry bookkeeping (`DEBIT` + `CREDIT` summing to zero).
* [ ] Enforce pessimistic write locks (`SELECT ... FOR UPDATE`) ordered deterministically by `wallet_id` to prevent race conditions and deadlocks.
* [ ] Enforce domain invariants: non-negative balances, minimum transfer amount (`0.01`), and self-transfer prevention.

---

## Phase 4: Idempotency and Asynchronous Events
**Status:** Planned

* [ ] Implement Redis-backed idempotency filter requiring the `Idempotency-Key` header on all state-mutating financial endpoints.
* [ ] Cache original HTTP status codes and response payloads in Redis with a 24-hour TTL.
* [ ] Configure RabbitMQ exchanges, queues, and dead-letter queues (`DLQ`) for domain events.
* [ ] Publish `TRANSFER_COMPLETED` events using `@TransactionalEventListener(phase = AFTER_COMMIT)` to guarantee dual-write consistency.

---

## Phase 5: Integration Testing and Observability
**Status:** Planned

* [ ] Set up Testcontainers with real PostgreSQL, Redis, and RabbitMQ instances for integration testing.
* [ ] Write end-to-end tests covering deposits, transfers, and ledger balance reconciliation.
* [ ] Write multi-threaded concurrency stress tests (`ExecutorService` + `CountDownLatch`) verifying zero overdrafts under parallel requests.
* [ ] Write idempotency verification tests ensuring duplicate requests do not double-charge accounts.
* [ ] Configure structured JSON logging with `X-Correlation-Id` propagation and expose Prometheus metrics via Spring Boot Actuator.

---

## Future Enhancements (Post-MVP)
* [ ] Implement transactional outbox pattern with scheduled polling or CDC (Debezium) for guaranteed event delivery.
* [ ] Add compensation/reversal transactions (`CHARGEBACK`) without mutating historical ledger entries.
* [ ] Introduce Redis-based distributed rate limiting per authenticated user.
* [ ] Add multi-currency support with exchange rate snapshots per transaction.