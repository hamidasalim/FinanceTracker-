# FinTrack API

A Spring Boot REST API for tracking company expenses by department, with JWT login and user roles.

**[Live demo](https://financretrackfront.netlify.app)** · **[Frontend code](https://github.com/hamidasalim/FinanceTrackFront)**

![Expenses page](https://raw.githubusercontent.com/hamidasalim/FinanceTrackFront/main/docs/expenses.png)

## Features

- Register and log in with JWT
- Admin, manager and employee roles. New accounts are employees, and only an admin can change roles
- Departments with budgets and members
- Employees submit expenses, and can edit or delete their own while they are pending
- Admins and managers approve or deny them, and approved amounts count towards the department's budget
- Filter expenses by user, department or category

**Built with:** Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA, PostgreSQL, Maven, Docker

## Run it locally

You need Java 21, Maven and PostgreSQL.

```bash
createdb fintrack_db
export DB_USERNAME=postgres
export DB_PASSWORD=your-password
export JWT_SECRET=$(openssl rand -hex 32)
mvn spring-boot:run
```

The API runs at http://localhost:8080. An empty database is filled with three departments and three local test users (`admin`, `manager` and `employee`, all with the password `password`).

| Variable | Purpose | Default |
|---|---|---|
| `DB_URL` | JDBC address | `jdbc:postgresql://localhost:5432/fintrack_db` |
| `DB_USERNAME` | Database user | `postgres` |
| `DB_PASSWORD` | Database password | empty |
| `JWT_SECRET` | Signs login tokens, 32+ characters | **required** |
| `PORT` | Server port | `8080` |

`mvn test` needs the same variables and a running database.

## Main endpoints

| Method | Route | Purpose |
|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login` | Create an account, get a token |
| GET | `/api/users/me` | Current user |
| GET, POST | `/api/departments` | List or create departments |
| PUT, DELETE | `/api/departments/{id}` | Update or delete a department |
| GET | `/api/departments/budget-overview` | Budget overview |
| GET | `/api/expenses` | List expenses |
| POST | `/api/expenses/submit` | Submit an expense |
| PUT, DELETE | `/api/expenses/{id}` | Update or delete an expense (employees: only their own pending ones) |
| PATCH | `/api/expenses/{id}/approve` | Approve an expense (admin or manager) |
| PATCH | `/api/expenses/{id}/deny` | Deny an expense (admin or manager) |

Send the token as `Authorization: Bearer <token>` on everything except `/api/auth`.
