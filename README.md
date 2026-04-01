# Finance Data Processing and Access Control Backend

Spring Boot backend for a finance dashboard assessment. The project demonstrates API design, data modeling, CRUD workflows, aggregation logic, validation, role-based access control, persistence, and documentation in a compact structure that is easy to review.

## Stack

- Java 21
- Spring Boot 3
- Spring Web
- Spring Data JPA
- Bean Validation
- H2 file database
- React + Vite frontend
- MockMvc tests

## Features Implemented

- User and role management
- Financial records CRUD
- Record filtering by date, category, and type
- Dashboard summary APIs with totals, category breakdown, recent activity, and monthly trends
- Role-based access control
- Input validation and error handling
- Persistent database storage
- React dashboard frontend wired to the same backend APIs
- Seeded demo users and records

## Role Matrix

- `VIEWER`: can read financial records
- `ANALYST`: can read records and access dashboard summaries
- `ADMIN`: can manage users and perform full record CRUD

## Authentication

To keep the assignment focused on backend logic rather than password flows, authentication is intentionally simplified:

1. Call `POST /auth/login` with a username.
2. Receive a bearer token.
3. Send `Authorization: Bearer <token>` on protected routes.

Seeded usernames:

- `viewer1`
- `analyst1`
- `admin1`
- `inactive1`

## API Overview

### Health

- `GET /health`

### Auth

- `POST /auth/login`

### Users

- `GET /users`
- `POST /users`
- `PATCH /users/{userId}`

### Financial Records

- `GET /records`
- `GET /records/{recordId}`
- `POST /records`
- `PATCH /records/{recordId}`
- `DELETE /records/{recordId}`

Supported filters for `GET /records`:

- `type`
- `category`
- `startDate`
- `endDate`
- `limit`
- `offset`

### Dashboard

- `GET /dashboard/summary`

Supported filters:

- `startDate`
- `endDate`

## Setup

### Run locally

```bash
mvn spring-boot:run
```

This serves:

- backend APIs on `http://localhost:8080`
- compiled React frontend on `http://localhost:8080/`

### Run tests

```bash
mvn test
```

### Frontend development mode

```bash
cd frontend
npm install
npm run dev
```

The Vite dev server runs at `http://localhost:5173` and proxies API calls to the Spring Boot backend on port `8080`.

### Rebuild frontend for Spring Boot

```bash
cd frontend
npm run build
```

This writes the production assets into `src/main/resources/static`, which Spring Boot serves directly.

## Hosting

This repository is now prepared for single-service deployment with Docker:

- [Dockerfile](c:/Users/MANOJ/zorvyn/Dockerfile)
- [render.yaml](c:/Users/MANOJ/zorvyn/render.yaml)
- [application.yml](c:/Users/MANOJ/zorvyn/src/main/resources/application.yml)

### Recommended quick deploy: Render

Why this is the easiest fit:

- Spring Boot API and React frontend are served together from one app
- Docker build is already configured
- Persistent disk support lets the H2 file survive restarts
- Health check is already exposed at `/health`

### Render deploy flow

1. Push this repo to GitHub.
2. Create a new Blueprint on Render.
3. Point Render to this repo.
4. Render will read `render.yaml` and create the web service automatically.
5. Once deployed, open your Render service URL.

The app will serve:

- React frontend at `/`
- API at `/auth`, `/records`, `/users`, `/dashboard`
- Swagger at `/swagger-ui/index.html`

### Environment setup already handled

- `PORT` is read by Spring Boot
- `APP_DATA_DIR` controls where the H2 database file is stored
- Render is configured to mount a persistent disk at `/app/data`

### Important production note

For demo hosting, H2 with a persistent disk is acceptable.

For stronger production-style hosting, you should switch from H2 to PostgreSQL because:

- H2 is better for assignment/demo setups than real multi-user production workloads
- PostgreSQL gives stronger reliability, concurrent access handling, and better hosting portability

If you want, I can do the PostgreSQL migration next and make this fully cloud-database ready.

### API docs

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Postman collection: [finance-backend.postman_collection.json](c:/Users/MANOJ/zorvyn/postman/finance-backend.postman_collection.json)
- React dashboard: `http://localhost:8080/`

## Example Requests

### Login as admin

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"admin1\"}"
```

### Create a financial record

```bash
curl -X POST http://localhost:8080/records \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"amount\":499.99,\"type\":\"EXPENSE\",\"category\":\"Software\",\"recordDate\":\"2026-04-02\",\"notes\":\"Annual license\"}"
```

### Fetch dashboard summary

```bash
curl http://localhost:8080/dashboard/summary \
  -H "Authorization: Bearer YOUR_TOKEN"
```

## Design Notes

- The project uses a simple controller-service-repository split so business rules stay out of the HTTP layer and remain easy to test.
- H2 file storage was chosen to keep setup friction low while still demonstrating real persistence across restarts.
- Authentication is intentionally mock-style and username based because the assignment emphasizes backend structure, access control, and data flow more than password management.
- Custom token resolution was used instead of full Spring Security to keep the implementation small and easy for reviewers to follow.
- Dashboard aggregation is handled in the service layer so summary logic is explicit and readable rather than hidden inside controller code.

## Quick Evaluation Flow

1. Run `mvn spring-boot:run`
2. Open Swagger UI at `http://localhost:8080/swagger-ui/index.html`
3. Login with `admin1` using `POST /auth/login`
4. Copy the returned token into Swagger's `Authorize` dialog or import the Postman collection
5. Test `/users`, `/records`, and `/dashboard/summary`

## Validation and Error Handling

- Request body validation returns `422 Unprocessable Entity`
- Missing or invalid tokens return `401 Unauthorized`
- Permission violations return `403 Forbidden`
- Missing records or users return `404 Not Found`
- Duplicate usernames return `409 Conflict`
- Invalid date ranges return `400 Bad Request`

Errors return a structured JSON payload with timestamp, status, message, and details.

## Data Persistence

The application uses an H2 file database stored under `./data/finance-db`. This keeps setup lightweight while still demonstrating real persistence across restarts.

## Project Structure

```text
frontend/                     React app source, Vite config, and build tooling
src/main/java/com/zorvyn/finance
  config/       Bootstrapping, MVC config, exception handling, seed data
  controller/   REST endpoints
  domain/       JPA entities and enums
  dto/          Request and response models
  exception/    Custom API exception
  repository/   Spring Data repositories
  security/     Current-user resolution
  service/      Business logic, auth, RBAC, summaries
src/main/resources/static
  Built React frontend served by Spring Boot
src/test/java/com/zorvyn/finance
  FinanceBackendApplicationTests.java
```

## Assumptions and Tradeoffs

- Authentication is mock-style and username-based by design for assessment speed.
- H2 was chosen instead of PostgreSQL or MySQL to keep setup friction low.
- Spring Security was intentionally not added because custom token handling was enough to demonstrate backend access control clearly.
- Soft delete, password hashing, rate limiting, and pagination metadata were left out to avoid unnecessary complexity.

## Assignment Mapping

- User and role management: `/users` endpoints with admin-only access
- Financial records management: `/records` CRUD and filters
- Dashboard summaries: `/dashboard/summary`
- Access control logic: role checks enforced in controllers through a shared authorization service
- Validation and reliability: Bean Validation, structured errors, and guarded invalid operations
- Persistence: H2 + JPA entities and repositories
