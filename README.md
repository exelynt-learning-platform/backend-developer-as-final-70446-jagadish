# Resource Booking System

A secure RESTful Resource Booking System built with **Spring Boot (Java 17)**, **Spring Security**, **JWT**, and **JPA/Hibernate** backed by **MySQL** (or PostgreSQL).

It allows `USER`s to view available resources and create/manage their own reservations, while `ADMIN`s have full CRUD access to resources and reservations.

---

## Table of Contents

- [Features](#features)
- [Tech Stack](#tech-stack)
- [Architecture / Project Structure](#architecture--project-structure)
- [Prerequisites](#prerequisites)
- [Setup & Run (MySQL)](#setup--run-mysql)
- [Setup & Run (PostgreSQL)](#setup--run-postgresql)
- [Configuration & Environment Variables](#configuration--environment-variables)
- [Seed Users](#seed-users)
- [API Documentation (Swagger)](#api-documentation-swagger)
- [Authentication Flow](#authentication-flow)
- [API Endpoints](#api-endpoints)
- [Role-Based Access Control (RBAC)](#role-based-access-control-rbac)
- [Filtering, Pagination & Sorting](#filtering-pagination--sorting)
- [Running Tests](#running-tests)
- [Evaluation Criteria Mapping](#evaluation-criteria-mapping)

---

## Features

- **JWT Authentication** via `POST /api/auth/login`.
- **BCrypt** password hashing (never store plain text).
- **RBAC** with `ADMIN` and `USER` roles.
- **Stateless** JWT-based security (no HTTP sessions).
- **Resource CRUD** (`ADMIN` only for write; `USER` read-only).
- **Reservation CRUD** with full ownership enforcement.
- Reservation statuses: `PENDING`, `CONFIRMED`, `CANCELLED`.
- Reservation **price as a decimal** (`BigDecimal`) computed from the resource price per hour and duration.
- **Filtering** by status, minimum price, and maximum price.
- **Pagination** via `page` and `size`.
- **Sorting** via optional `sortBy` and `sortDir`.
- **Ownership**: `USER` can only see their own reservations; `ADMIN` sees all.
- **Validation** with meaningful error responses.
- **Swagger/OpenAPI** documentation.
- **Seed users** (`ADMIN` + `USER`) for quick testing.

---

## Tech Stack

| Layer    | Technology                         |
|----------|------------------------------------|
| Language | Java 17                            |
| Framework| Spring Boot 3.2.5                  |
| Security | Spring Security + JWT (jjwt 0.11.5)|
| Persistence | Spring Data JPA / Hibernate     |
| Database | MySQL (default), PostgreSQL, H2 (tests) |
| Docs     | SpringDoc OpenAPI (Swagger UI)     |
| Build    | Maven                              |
| Tests    | JUnit 5, Spring Boot Test, Spring Security Test |

---

## Architecture / Project Structure

Clean separation of **Controller → Service → Repository** layers plus DTO, Security, Config and Exception packages.

```
src/main/java/com/booking/
├── config/
│   ├── SecurityConfig.java        # Security filter chain, password encoder
│   ├── OpenApiConfig.java         # Swagger/OpenAPI configuration
│   └── DataInitializer.java       # Seeds users and sample resources
├── controller/
│   ├── AuthController.java        # /api/auth/login, /api/auth/register
│   ├── ResourceController.java    # /api/resources CRUD
│   └── ReservationController.java # /api/reservations
├── dto/                           # Request/Response records
├── entity/                        # User, Resource, Reservation
├── enums/                         # Role, ReservationStatus
├── exception/                     # Custom exceptions + GlobalExceptionHandler
├── repository/                    # Spring Data JPA interfaces
├── security/                      # JWT service/filter, entry points, principals
└── service/                       # Business logic (Auth, Resource, Reservation)
```

---

## Prerequisites

- **JDK 17+**
- **Maven 3.8+**
- **MySQL 8+** (or **PostgreSQL 13+**)

---

## Setup & Run (MySQL)

1. Create the database (optional — the app can auto-create it):
   ```sql
   CREATE DATABASE IF NOT EXISTS resource_booking;
   ```

2. Build and run:
   ```bash
   export JAVA_HOME=$(/usr/libexec/java_home -v 17)   # or your JDK 17 path
   mvn clean package
   mvn spring-boot:run
   ```

   Or run the jar directly:
   ```bash
   java -jar target/resource-booking-system-0.0.1-SNAPSHOT.jar
   ```

3. The app starts at `http://localhost:8080`.

> The recommended default uses MySQL with credentials `root/root`. Override these with environment variables (see below) or edit `src/main/resources/application.properties`.

---

## Setup & Run (PostgreSQL)

To use PostgreSQL, uncomment the PostgreSQL datasource block in `application.properties` (and comment out the MySQL block), or simply set the environment variables:

```bash
export DB_URL="jdbc:postgresql://localhost:5432/resource_booking"
export DB_USERNAME=postgres
export DB_PASSWORD=postgres
export DRIVER_CLASS=org.postgresql.Driver

mvn spring-boot:run
```

---

## Configuration & Environment Variables

All values can be overridden via environment variables:

| Environment Variable | Default | Description |
|----------------------|---------|-------------|
| `DB_URL` | `jdbc:mysql://localhost:3306/resource_booking?...` | JDBC URL |
| `DB_USERNAME` | `root` | Database username |
| `DB_PASSWORD` | `root` | Database password |
| `SERVER_PORT` | `8080` | App HTTP port |
| `JWT_SECRET` | (Base64 dev value) | **At least 256-bit** Base64-encoded secret. **Change in production!** |
| `JWT_EXPIRATION_MS` | `86400000` (24h) | JWT validity in milliseconds |

Example:
```bash
export DB_URL="jdbc:mysql://localhost:3306/resource_booking"
export DB_USERNAME=myuser
export DB_PASSWORD=secret
export JWT_SECRET="<your-base64-256-bit-secret>"
mvn spring-boot:run
```

**JPA/Hibernate config** (`application.properties`):
- `spring.jpa.hibernate.ddl-auto=update` — auto-creates/updates tables from entities.
- `spring.jpa.open-in-view=false` — best practice (no OSIV).

---

## Seed Users

The app seeds the following users **only if the `users` table is empty**:

| Username | Password      | Role  | Full Name           |
|----------|---------------|-------|---------------------|
| `admin`  | `admin123`    | ADMIN | System Administrator |
| `user`   | `password123` | USER  | Regular User        |

It also seeds 4 sample resources (rooms, a vehicle, equipment) when the `resources` table is empty.

---

## API Documentation (Swagger)

Once running, open the interactive docs:

- **Swagger UI:** http://localhost:8080/swagger-ui.html
- **OpenAPI JSON:** http://localhost:8080/v3/api-docs

---

## Authentication Flow

1. **Login:**
   ```bash
   curl -X POST http://localhost:8080/api/auth/login \
     -H "Content-Type: application/json" \
     -d '{"username":"user","password":"password123"}'
   ```
   Response:
   ```json
   {
     "access_token": "<JWT>",
     "token_type": "Bearer",
     "username": "user",
     "role": "ROLE_USER"
   }
   ```

2. **Use the token** for every authenticated request:
   ```bash
   curl http://localhost:8080/api/resources \
     -H "Authorization: Bearer <JWT>"
   ```

> **Security note:** The `USER` identity for a reservation is always taken from the authenticated JWT — the reservation request body has **no** user id field. A user can never book on behalf of someone else.

---

## API Endpoints

### Authentication

| Method | Endpoint               | Access | Description          |
|--------|------------------------|--------|----------------------|
| POST   | `/api/auth/login`      | Public | Authenticate & get JWT |
| POST   | `/api/auth/register`   | Public | Register a new user (role USER) |

### Resources

| Method | Endpoint           | Access       | Description                  |
|--------|--------------------|--------------|------------------------------|
| GET    | `/api/resources`   | ADMIN, USER  | List resources (paginated)   |
| GET    | `/api/resources/{id}` | ADMIN, USER | Get one resource         |
| POST   | `/api/resources`   | ADMIN        | Create resource              |
| PUT    | `/api/resources/{id}` | ADMIN     | Update resource              |
| DELETE | `/api/resources/{id}` | ADMIN     | Delete resource              |

### Reservations

| Method | Endpoint                          | Access      | Description |
|--------|-----------------------------------|-------------|-------------|
| GET    | `/api/reservations`               | ADMIN, USER | List (ADMIN all, USER own) — filter/paginate/sort |
| GET    | `/api/reservations/{id}`          | ADMIN, USER | Get one (USER: own only)   |
| POST   | `/api/reservations`               | ADMIN, USER | Create reservation (identity from JWT) |
| POST   | `/api/reservations/{id}/cancel`   | ADMIN, USER | Cancel reservation (USER: own only) |
| PATCH  | `/api/reservations/{id}/status`   | ADMIN       | Update status (CONFIRMED/CANCELLED...) |
| DELETE | `/api/reservations/{id}`          | ADMIN       | Delete reservation |

---

## Role-Based Access Control (RBAC)

| Action                           | ADMIN | USER |
|----------------------------------|-------|------|
| View resources                   | ✅    | ✅   |
| Create/Update/Delete resources   | ✅    | ❌   |
| Create a reservation             | ✅    | ✅   |
| View all reservations            | ✅    | ❌   |
| View only own reservations       | —     | ✅   |
| Cancel own reservation           | ✅    | ✅   |
| Update ANY reservation status    | ✅    | ❌   |
| Delete any reservation           | ✅    | ❌   |

Enforcement is applied at **three layers**:
1. **URL security** (any request must be authenticated).
2. **Method security** (`@PreAuthorize("hasRole('ADMIN')")`) on write operations.
3. **Service-layer ownership checks** — a `USER` trying to access another user's reservation receives `403 Forbidden`.

---

## Filtering, Pagination & Sorting

`GET /api/reservations` supports:

```text
page      → zero-based page number (default 0)
size      → page size (default 10, max 200)
sortBy    → field to sort by (default createdAt)
sortDir   → asc | desc (default asc)
status    → PENDING | CONFIRMED | CANCELLED
minPrice  → minimum reservation price (decimal)
maxPrice  → maximum reservation price (decimal)
```

Example:
```bash
curl "http://localhost:8080/api/reservations?status=CONFIRMED&minPrice=50&maxPrice=500&page=0&size=10&sortBy=startTime&sortDir=desc" \
  -H "Authorization: Bearer <ADMIN_JWT>"
```

---

## Running Tests

Tests run against an in-memory **H2** database (no external DB needed).

```bash
mvn test
```

Coverage includes:
- JWT generation, validation, role embedding, tamper detection.
- Login success/failure.
- Unauthenticated / invalid-token → `401`.
- RBAC: USER denied resource write ops → `403`.
- Ownership: USER cannot see/cancel another user's reservation → `403`.
- ADMIN can update status and see all reservations.
- Filtering, pagination, sorting.
- Validation (past start time, negative price) → `400`.

---

## Evaluation Criteria Mapping

| # | Criterion                                  | Implementation Location |
|---|--------------------------------------------|-------------------------|
| 1 | JWT + BCrypt                               | `security/JwtService.java`, `AuthService` |
| 2 | RBAC ADMIN/USER                            | `SecurityConfig`, `@PreAuthorize`, service checks |
| 3 | Security (stateless, protected endpoints)  | `SecurityConfig` (stateless JWT filter) |
| 4 | CRUD resources & reservations              | `ResourceController`, `ReservationController` |
| 5 | Reservation ownership (USER own / ADMIN all) | `ReservationService.enforceAccess` |
| 6 | Validation (fields, price, status, times)  | DTO validation + `GlobalExceptionHandler` |
| 7 | Filtering (status, min/max price)          | `ReservationService` (JPA Specification) |
| 8 | Pagination & sorting                       | `Pageable` + `sortBy`/`sortDir` |
| 9 | Database (JPA relationships, persistence)  | Entities + `application.properties` |
| 10| REST design (methods, status codes)        | Controllers + error handler |
| 11| Error handling                             | `GlobalExceptionHandler` |
| 12| Code quality / layered structure           | Controller / Service / Repository / DTO / Security |
| 13| Testing (security & authorization)         | `src/test` (H2) |
