
# Lexo Ledger

A high-concurrency core banking and double-entry ledger API built with Java, Spring Boot 4.2, PostgreSQL, Redis, and RabbitMQ.

Lexo Ledger models real-world financial transaction processing, focusing on strict ACID consistency, deterministic deadlock prevention, idempotent write operations, and reliable post-commit event publishing.

---

## Architecture Overview

```text
[Client]
   |  POST /api/v1/transfers (Header: Idempotency-Key)
   v
[Idempotency Filter (Redis)] --(Cached Key?)--> Return Stored HTTP Response
   | (New Key)
   v
[TransferService (@Transactional)]
   |-- 1. Acquire Pessimistic Write Locks (Ordered by Wallet UUID)
   |-- 2. Validate Domain Invariants (Balance >= Amount, Distinct Wallets)
   |-- 3. Persist Transaction Record (COMPLETED)
   |-- 4. Append Double-Entry Ledger Records (DEBIT + CREDIT = 0)
   |-- 5. Update Consolidated Wallet Balances
   |-- 6. Commit PostgreSQL Transaction
          |
          v (@TransactionalEventListener AFTER_COMMIT)
[RabbitMQ Broker] --> Exchange: wallet.events --> Routing Key: transfer.completed.v1

```

---

## Core Engineering Highlights

* **Double-Entry Bookkeeping:** Every peer-to-peer transfer produces an immutable `Transaction` and two balanced `LedgerEntry` records (`DEBIT` and `CREDIT`) whose algebraic sum equals zero. Historical ledger entries are append-only and never mutated.
* **Concurrency & Deadlock Prevention:** Wallet balances are protected using pessimistic row-level locks (`SELECT ... FOR UPDATE`). Locks are acquired in deterministic ascending order of `wallet_id` to eliminate circular wait conditions (deadlocks) under heavy parallel load.
* **Idempotent Financial Writes:** State-mutating endpoints require a UUID v4 `Idempotency-Key` header. Responses and status codes are cached in Redis for 24 hours, ensuring network retries never trigger duplicate debits.
* **Dual-Write Consistency:** Domain events are dispatched to RabbitMQ via `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)`, preventing ghost messages if a database transaction rolls back.
* **Standardized Error Contracts:** All validation and domain exceptions conform to **RFC 9457 (`application/problem+json`)** using Spring's native `ProblemDetail`.
* **High-Throughput I/O:** Runs on Java Virtual Threads (`spring.threads.virtual.enabled=true`) with Spring Web MVC.

---

## Tech Stack

* **Language & Runtime:** Java 25+ (Virtual Threads enabled)
* **Framework:** Spring Boot 4.2 (Web MVC, Data JPA, Security, OAuth2 Resource Server, Actuator)
* **Database & Migrations:** PostgreSQL 17, Flyway
* **Cache & Distributed Locking:** Redis 7
* **Message Broker:** RabbitMQ (AMQP 0-9-1)
* **API Documentation:** SpringDoc OpenAPI (Swagger UI)
* **Testing:** JUnit 5, AssertJ, Testcontainers (PostgreSQL, Redis, RabbitMQ)

---

## Data Model

```mermaid
erDiagram
    USERS ||--|| WALLETS : "owns (1:1)"
    WALLETS ||--o{ TRANSACTIONS : "originates (1:N)"
    WALLETS ||--o{ TRANSACTIONS : "receives (1:N)"
    TRANSACTIONS ||--|{ LEDGER_ENTRIES : "records (1:N)"
    WALLETS ||--o{ LEDGER_ENTRIES : "tracks (1:N)"

    USERS {
        uuid id PK
        varchar full_name
        varchar document UK
        varchar email UK
        varchar password_hash
        timestamptz created_at
    }

    WALLETS {
        uuid id PK
        uuid user_id FK, UK
        numeric balance
        bigint version
        timestamptz updated_at
    }

    TRANSACTIONS {
        uuid id PK
        uuid idempotency_key UK
        varchar type
        varchar status
        numeric amount
        uuid payer_wallet_id FK
        uuid payee_wallet_id FK
        timestamptz created_at
    }

    LEDGER_ENTRIES {
        uuid id PK
        uuid transaction_id FK
        uuid wallet_id FK
        varchar entry_type
        numeric amount
        numeric balance_after
        timestamptz created_at
    }

```

---

## API Endpoints

| Method | Endpoint | Auth | Required Headers | Description |
| --- | --- | --- | --- | --- |
| `POST` | `/api/v1/auth/register` | Public | — | Registers a user and initializes a BRL wallet with `0.00` balance |
| `POST` | `/api/v1/auth/login` | Public | — | Authenticates credentials and issues a signed JWT Bearer token |
| `GET` | `/api/v1/wallets/me` | Bearer | `Authorization` | Retrieves the authenticated user's wallet details and balance |
| `GET` | `/api/v1/wallets/me/statement` | Bearer | `Authorization` | Returns paginated ledger entries (`?page=0&size=20`) |
| `POST` | `/api/v1/deposits` | Bearer | `Authorization`, `Idempotency-Key` | Credits external funds into the authenticated wallet |
| `POST` | `/api/v1/transfers` | Bearer | `Authorization`, `Idempotency-Key` | Executes an atomic peer-to-peer transfer between wallets |

---

## Getting Started

### Prerequisites

* Java 25+ JDK
* Maven 3.9+ (or use the included `./mvnw` wrapper)
* Docker and Docker Compose

### Running Locally

1. **Clone the repository:**
```bash
git clone [https://github.com/swxtz/lexo-ledger.git](https://github.com/swxtz/lexo-ledger.git)
cd lexo-ledger

```


2. **Start infrastructure services (PostgreSQL, Redis, RabbitMQ):**
```bash
docker compose up -d

```


3. **Run the application:**
```bash
./mvnw spring-boot:run

```


4. **Access local endpoints:**
* **API Base URL:** `http://localhost:8080`
* **Swagger UI:** `http://localhost:8080/swagger-ui.html`
* **Actuator Health:** `http://localhost:8080/actuator/health`
* **RabbitMQ Management:** `http://localhost:15672`



---

## Running Tests

Integration and concurrency stress tests use **Testcontainers** to spin up real PostgreSQL, Redis, and RabbitMQ instances automatically. Ensure the Docker daemon is running before executing the test suite:

```bash
./mvnw test

```

### Key Verification Scenarios Covered

* **End-to-End Reconciliation:** Deposits, peer-to-peer transfers, and historical balance reconstruction from `ledger_entries`.
* **Parallel Race Condition Stress Test:** Concurrent transfers executed via `ExecutorService` and `CountDownLatch` confirming zero negative balances and accurate rejection (`422 Unprocessable Entity`) once funds are depleted.
* **Idempotency Replay:** Duplicate transfer requests sharing the same `Idempotency-Key` return the original response without re-debiting the payer.
* **Transactional Rollback Isolation:** Simulated failures prior to database commit verify that no events are leaked to RabbitMQ.

---

## Project Roadmap

See [ROADMAP.md](ROADMAP.md) for current implementation progress and upcoming milestones.

---

## License

This project is licensed under the MIT License. See the [LICENSE](https://www.google.com/search?q=LICENSE) file for details.

```

```