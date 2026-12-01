# Bank Account System

A Spring Boot REST API for basic banking: customers, savings and current accounts, deposits, withdrawals, transfers and account statements.

**Tech stack:** Java 17, Spring Boot, Spring Data JPA (Hibernate), MySQL, Maven, Postman

## Features

- Create and fetch bank customers, with request validation (name, email format, 10-digit phone) and duplicate email checks
- Open a **savings** or **current** account with an auto-generated account number
- **Deposit** and **withdraw** with account rules:
  - Savings accounts must keep a minimum balance of 500
  - Current accounts can go below zero, up to their overdraft limit
- **Transfer** between two accounts. The whole transfer succeeds or nothing is saved, and both accounts are locked while it runs, so two requests cannot change the same balance at the same time
- **Statement**: transaction history of an account, newest first
- Global exception handling with clear JSON error messages

## Database design

Three tables created through JPA entities:

| Table | Purpose |
|---|---|
| `customers` | Bank customers |
| `accounts` | Savings and current accounts, stored in one table using single-table inheritance |
| `transactions` | Every deposit, withdrawal and transfer, with the balance after each step |

## API endpoints (9)

### Customers

| Method | URL | Description |
|---|---|---|
| POST | `/api/customers` | Create a customer |
| GET | `/api/customers` | List all customers |
| GET | `/api/customers/{id}` | Get one customer |

### Accounts and transactions

| Method | URL | Description |
|---|---|---|
| POST | `/api/accounts` | Open a savings or current account |
| GET | `/api/accounts/{id}` | Get one account |
| POST | `/api/accounts/{id}/deposit` | Deposit money |
| POST | `/api/accounts/{id}/withdraw` | Withdraw money |
| POST | `/api/transfers` | Transfer between two accounts |
| GET | `/api/accounts/{id}/transactions` | Account statement, newest first |

## Sample requests

**Open a savings account**

```
POST /api/accounts
{"customerId":1,"type":"SAVINGS","openingBalance":1000}
```

**Open a current account with an overdraft limit**

```
POST /api/accounts
{"customerId":1,"type":"CURRENT","openingBalance":200,"overdraftLimit":1000}
```

**Deposit**

```
POST /api/accounts/1/deposit
{"amount":500,"note":"Salary"}
```

**Transfer**

```
POST /api/transfers
{"fromAccountId":1,"toAccountId":2,"amount":300}
```

Response:

```json
{
  "fromAccountId": 1,
  "toAccountId": 2,
  "amount": 300.00,
  "fromBalanceAfter": 1000.00,
  "toBalanceAfter": 500.00
}
```

## Error responses

| Status | When |
|---|---|
| 400 Bad Request | Invalid input, for example a negative amount |
| 404 Not Found | Account or customer does not exist |
| 409 Conflict | Duplicate customer email |
| 422 Unprocessable Entity | Business rule broken, for example insufficient funds or a transfer to the same account |

Example (withdrawing too much from a savings account):

```json
{
  "timestamp": "2026-12-01T08:56:30.331716365",
  "status": 422,
  "error": "Unprocessable Entity",
  "message": "Insufficient funds: the balance cannot go below 500.00"
}
```

## Project structure

```
src/main/java/com/example/bankaccountsystem
├── config
├── controller
├── dto
├── entity
├── exception
├── repository
└── service
sql/check_phase3.sql   # queries to check the data in MySQL
```

## How to run

1. Install Java 17, Maven and MySQL.
2. Create the database:
   ```sql
   CREATE DATABASE bank_account_simulator;
   ```
3. Set your database password as an environment variable. It is not stored in the code:
   ```bash
   export DB_PASSWORD=your_password
   ```
4. Check `src/main/resources/application.properties` and change `spring.datasource.username` to your MySQL user.
5. Start the app:
   ```bash
   ./mvnw spring-boot:run
   ```
6. The API runs at `http://localhost:8080`. Test it with Postman using the sample requests above.

## Testing

All endpoints were tested in Postman, including the error cases (negative amount, missing account, transfer to the same account, insufficient funds and overdraft limit). The saved data was checked in MySQL Workbench using `sql/check_phase3.sql`.

## Roadmap

- [x] Phase 2: customers, accounts and transactions entities, customer endpoints
- [x] Phase 3: open account, deposit, withdraw, transfer, statement, exception handling
- [ ] Phase 4: login and roles with Spring Security

## Author

Manoj Sahani
