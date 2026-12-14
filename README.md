# ledger-service

[![CI](https://github.com/hamza-java-dev/ledger-service/actions/workflows/ci.yml/badge.svg)](https://github.com/hamza-java-dev/ledger-service/actions/workflows/ci.yml)

A small **double-entry ledger** in Spring Boot: accounts, transfers, holds and a reconciliation check.

Every transfer writes two postings that sum to zero, so money is never created or lost. Retries are safe through idempotency keys, customer accounts can never go below zero even under parallel requests, and a reconciliation endpoint proves the books balance.

**Stack:** Java 21 · Spring Boot 3.5 · PostgreSQL 17 · Flyway · JPA/Hibernate · Testcontainers · Docker · GitHub Actions

## How a transfer is booked

```mermaid
sequenceDiagram
    participant C as Client
    participant S as ledger-service
    participant DB as PostgreSQL

    C->>S: POST /transfers (Idempotency-Key: k1)
    S->>S: validate amount for the currency (no rounding)
    rect rgb(235, 245, 255)
    note over S,DB: one database transaction
    S->>DB: lock both accounts, always in id order (SELECT ... FOR UPDATE)
    S->>DB: key k1 already used? same request: return it, other request: 409
    S->>DB: check available balance, update both balances
    S->>DB: insert transfer + debit posting (-amount) + credit posting (+amount)
    end
    S-->>C: 201 Created (or 200 + Idempotent-Replayed: true on a retry)
```

## What it handles

| Problem | How it is handled |
|---|---|
| Client retries after a timeout | `Idempotency-Key` is unique per transfer. The same key with the same request returns the original transfer (`200`, `Idempotent-Replayed: true`) and moves no money |
| Same key reused for a different request | A SHA-256 fingerprint of the request is stored; a mismatch returns `409 IDEMPOTENCY_KEY_REUSED` |
| Two retries arriving at the same moment | Both lock the same account rows, so the second one waits and then finds the first. If two inserts still race, the unique key catches it and the loser returns the winner's transfer |
| Parallel spending from one account | Account rows are locked with `SELECT ... FOR UPDATE`; 20 parallel 10.00 transfers from a 100.00 account give exactly 10 successes |
| Deadlocks between A→B and B→A | Accounts are always locked in id order |
| Floating point and rounding errors | `BigDecimal` only. Amounts with more decimals than the currency allows (`10.005 USD`, `1.5 JPY`) are rejected, never rounded |
| Card-style authorisations | Holds reserve funds (`available = balance - held`), then are captured into a transfer or released. Capturing twice returns the same transfer |
| Bugs that bypass the code | Database checks: customer balance minus held can never go negative, amounts must be positive, debit and credit accounts must differ |
| Proving the books balance | `GET /reconciliation` checks that postings sum to zero per currency, every balance equals its postings, and every `held` equals its active holds |

Account types: `CUSTOMER` accounts can never go negative. `INTERNAL` accounts (funding, settlement, fees) can, which is how money enters the ledger: fund a customer by transferring from an internal account.

## Run it locally

Requirements: JDK 21+, Maven, Docker.

```bash
docker compose up -d postgres      # PostgreSQL on localhost:5433
mvn spring-boot:run
```

Or run everything in containers:

```bash
docker compose --profile app up --build
```

### Try it

```bash
# an internal funding account and two customers
FUND=$(curl -s -X POST localhost:8080/accounts -H 'Content-Type: application/json' \
  -d '{"name":"Funding USD","currency":"USD","type":"INTERNAL"}' | jq -r .id)
ALICE=$(curl -s -X POST localhost:8080/accounts -H 'Content-Type: application/json' \
  -d '{"name":"Alice","currency":"USD","type":"CUSTOMER"}' | jq -r .id)
BOB=$(curl -s -X POST localhost:8080/accounts -H 'Content-Type: application/json' \
  -d '{"name":"Bob","currency":"USD","type":"CUSTOMER"}' | jq -r .id)

# fund Alice, then send 30.25 to Bob (run the second call twice: the retry moves no money)
curl -s -X POST localhost:8080/transfers -H 'Content-Type: application/json' -H 'Idempotency-Key: fund-1' \
  -d "{\"debitAccountId\":\"$FUND\",\"creditAccountId\":\"$ALICE\",\"amount\":100.00,\"currency\":\"USD\"}"
curl -s -X POST localhost:8080/transfers -H 'Content-Type: application/json' -H 'Idempotency-Key: pay-1' \
  -d "{\"debitAccountId\":\"$ALICE\",\"creditAccountId\":\"$BOB\",\"amount\":30.25,\"currency\":\"USD\"}"

curl -s localhost:8080/accounts/$ALICE
curl -s localhost:8080/reconciliation
```

## API

| Method | Path | Description |
|---|---|---|
| `POST` | `/accounts` | Open an account (`CUSTOMER` or `INTERNAL`) |
| `GET` | `/accounts/{id}` | Balance, held and available amounts |
| `GET` | `/accounts/{id}/postings` | Statement, newest first, paged (`?page=0&size=20`) |
| `POST` | `/transfers` | Move money; requires `Idempotency-Key` (1-100 of `A-Z a-z 0-9 _ -`) |
| `GET` | `/transfers/{id}` | One transfer |
| `POST` | `/holds` | Reserve funds on an account |
| `GET` | `/holds/{id}` | One hold |
| `POST` | `/holds/{id}/capture` | Turn a hold into a transfer to `creditAccountId` |
| `POST` | `/holds/{id}/release` | Give the reserved funds back |
| `GET` | `/reconciliation` | Ledger health check |

Errors use RFC 7807 problem details with a `code`, for example:

```json
{"status":422,"title":"Unprocessable Entity","detail":"Account 3f2a... has 40.00 available, 50.00 requested","code":"INSUFFICIENT_FUNDS"}
```

Codes: `INVALID_AMOUNT`, `INVALID_CURRENCY`, `INVALID_IDEMPOTENCY_KEY`, `SAME_ACCOUNT`, `NOT_FOUND`, `CURRENCY_MISMATCH`, `INSUFFICIENT_FUNDS`, `IDEMPOTENCY_KEY_REUSED`, `HOLD_NOT_ACTIVE`.

## Tests

```bash
mvn test      # unit tests: amount rules per currency, account balances, request fingerprints
mvn verify    # + integration tests against real PostgreSQL (Testcontainers, needs Docker)
```

`LedgerFlowIT` covers transfers, retries, reused keys, overdrafts, currency mismatches, invalid amounts, holds and statements. `ConcurrentTransfersIT` covers parallel spending, opposite-direction transfers and parallel retries of one request. After every integration test the reconciliation check must report a balanced ledger.

## Not covered

Currency exchange between accounts, hold expiry, and idempotency keys on hold placement. Each would be a small addition on top of the same locking and posting model.

## License

MIT
