# FinLedger API

[![CI](https://github.com/xg0m/finledger-api/actions/workflows/ci.yml/badge.svg)](https://github.com/xg0m/finledger-api/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot-3.4-6DB33F?logo=springboot&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Ready-2496ED?logo=docker&logoColor=white)
![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)

Transactional **Double-Entry Financial Ledger REST API** built with **Java 21**, **Spring Boot 3**, **Spring Data JPA**, **Bean Validation**, **PostgreSQL/H2**, and **JUnit 5**.

Demonstrates core enterprise backend patterns expected in banking, fintech, and ERP engineering teams: **idempotent transfers (`Idempotency-Key`)**, **atomic double-entry journal postings**, **optimistic concurrency control (`@Version`)**, and **clean layered architecture**.

---

## Architecture

```mermaid
flowchart LR
    CLIENT["API Consumer / Payment Service"] -->|"POST /api/v1/transfers<br/>Idempotency-Key: uuid"| CTRL["LedgerController<br/>(@Valid DTOs + Exception Handler)"]
    CTRL --> SVC["LedgerService<br/>(@Transactional Atomic Posting)"]
    SVC --> ACC[("accounts<br/>(@Version Optimistic Lock)")]
    SVC --> JRN[("ledger_entries<br/>(Immutable Debit/Credit Rows)")]
    SVC --> IDEM[("transfers<br/>(Unique Idempotency Key)")]
```

---

## Key Features

- **Idempotent Money Transfers**: Supplying the same `idempotencyKey` replays the original committed transfer without double-charging accounts.
- **Double-Entry Bookkeeping**: Every transfer atomically writes paired `DEBIT` and `CREDIT` ledger entries inside a single `@Transactional` boundary.
- **Overdraft & Currency Guards**: Rejects insufficient balances, self-transfers, negative amounts, and mismatched currencies with structured HTTP 400/409 error payloads.
- **Automated Integration Tests (`JUnit 5` + `MockMvc`)**: Verifies account creation, idempotent retry safety, overdraft rejection, and immutable ledger balance reconciliation.

---

## API Endpoints

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/v1/accounts` | Open an account with initial balance & currency |
| `GET` | `/api/v1/accounts/{id}` | Retrieve account details & current balance |
| `POST` | `/api/v1/transfers` | Execute idempotent double-entry transfer |
| `GET` | `/api/v1/accounts/{id}/entries` | Retrieve immutable debit/credit statement |

---

## Quick Start

```bash
git clone https://github.com/xg0m/finledger-api.git
cd finledger-api
mvn test
mvn spring-boot:run
```
