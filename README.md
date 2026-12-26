# Dev_Bank

[![CI](https://github.com/guilo23/Dev_Bank/actions/workflows/ci.yaml/badge.svg)](https://github.com/guilo23/Dev_Bank/actions/workflows/ci.yaml)

[Leia em português](README.pt.md)

A simulated bank with accounts, transfers, cards and loans. Java 21 and Spring Boot API, Vue 3 interface (in Portuguese) and PostgreSQL.

![Account statement with money in, money out and the balance after each entry](docs/conta.png)

## Why it exists

This is a study project. A bank looks like a CRUD, but it forces you to solve problems a CRUD hides: two withdrawals at the same time, a transfer that fails halfway, R$ 100 in 3 installments, a customer trying to see someone else's account. No money or data here is real.

## What you can do

- Sign up, sign in and open checking or savings accounts
- Deposit, withdraw and transfer, with a paginated statement
- Request a credit or debit card, buy in up to 24 installments and pay one installment or the month's bill
- Take a loan, which is credited to the account, and pay its installments

![Cards, with the month's open bill](docs/cartoes.png)

## How to run

You need Git and Docker with Compose.

```bash
git clone https://github.com/guilo23/Dev_Bank
cd Dev_Bank
docker compose up --build
```

When `Started DevBankApplication` appears, open <http://localhost:8080> and sign in as one of the fictional customers. Everyone's password is `demo1234`.

| Email | What they have |
| --- | --- |
| `ana@devbank.demo` | Two accounts, cards, an open bill and a loan |
| `bruno@devbank.demo` | One account |
| `carla@devbank.demo` | One account |

The API documentation is at <http://localhost:8080/swagger-ui.html>. If port 8080 is taken, use `APP_PORT=8081 docker compose up --build`. The other options are in [`.env.example`](.env.example). To erase the database and start over, run `docker compose down --volumes`.

### Without Docker

With JDK 21 installed, the default profile uses an in-memory H2 database with the same customers:

```bash
cd backend
./mvnw spring-boot:run
```

### Tests

```bash
cd backend
./mvnw verify                      # formatting, PMD and backend tests
node --test "src/test/js/*.test.js"  # interface functions, needs Node 22 or newer
./mvnw spotless:apply              # fixes the formatting
```

## Architecture

```mermaid
flowchart LR
    B[Browser<br/>Vue 3] -->|JSON and JWT| C[Controllers]
    subgraph Spring Boot
        C -->|"@PreAuthorize"| P[AccessPolicy]
        C --> S[Services]
        S -->|every balance change| L[LedgerService]
    end
    S --> D[(PostgreSQL)]
    L -->|locks the account and writes| D
```

The backend code is in `backend/src/main/java/com/bia/dev_bank`, split by layer. The interface is in `backend/src/main/resources/static`, and the database schema in `backend/src/main/resources/db/migration`.

## Technical decisions

**Only one place moves money.** Every debit and credit goes through [`LedgerService`](backend/src/main/java/com/bia/dev_bank/service/LedgerService.java), which locks the account, changes the balance and records the transaction together. An account's balance is always the sum of its statement, and the tests check that.

**Pessimistic locks, always in the same order.** The account is read with `SELECT ... FOR UPDATE`, so two simultaneous withdrawals cannot spend the same balance. Transfers lock the accounts in number order, so two in opposite directions never wait for each other. The cost is that operations on the same account queue up.

**Permission declared on every route.** Each endpoint states with `@PreAuthorize` who owns the resource. A test walks through all protected routes and fails if one has no rule. A resource that does not exist answers 403, just like someone else's, so the API does not reveal what exists.

**Cents do not disappear.** Amounts use `BigDecimal`. When a division is not exact, the first installments take the leftover cents: R$ 100 in 3 becomes 33.34 + 33.33 + 33.33.

**An interface with no build step.** Vue is loaded as a browser module kept in the repository, and Spring Boot serves the files. There is no Node, bundler or CORS to set up. In exchange, there is no TypeScript or `.vue` components, and the content security policy needs `unsafe-eval`, because Vue compiles its templates in the browser.

**Flyway owns the schema.** The same migrations run on PostgreSQL and on the H2 used by the tests, and Hibernate only validates. The demo data lives in a separate folder.

## Limitations

- The token is kept in `sessionStorage`, lasts 1 hour and cannot be revoked before that.
- There is no limit on sign-in attempts, email confirmation or password recovery.
- The automated concurrency tests use H2, which is not identical to PostgreSQL.
- Anyone can deposit, choose their card limit and approve their own loan. There is no credit analysis.
- Loan interest is a single rate over the total, with no amortization. There are no late fees.
- Only the format of the CPF (Brazilian taxpayer number) is checked, not its check digits.
- The screens have no automated tests, only the formatting and calculation functions do.

## Next steps

- Run the integration tests against a real PostgreSQL, with Testcontainers
- Limit sign-in attempts
- Accept an idempotency key on transfers, so that resending does not transfer twice
- Test the main interface flows in a browser

## Authors

[Guilherme Alves de Amorim](https://github.com/guilo23) and [Reinan Vieira](https://github.com/reinanmat)

Vue (MIT) and the Archivo font (OFL 1.1) are in `backend/src/main/resources/static/vendor`, with their licenses.

## License

[MIT](LICENSE)
