# tdb-prasadam-backend

Prasadam pre-order service for a temple board: devotees order temple food offerings in advance and collect them at a temple counter on a chosen date.

Spring Boot 3.4.0 · Java 21 · H2 (in-memory, PostgreSQL mode) · Flyway · springdoc OpenAPI

## Run

```bash
mvn spring-boot:run          # http://localhost:8080
```

API docs while it runs: Swagger UI at http://localhost:8080/swagger-ui.html, OpenAPI JSON at
http://localhost:8080/v3/api-docs.

## Test

```bash
mvn test
```

## Error format

Every error response has the same JSON shape:

```json
{ "timestamp": "...", "status": 400, "code": "VALIDATION_FAILED", "message": "...", "path": "/...",
  "fieldErrors": [ { "field": "phone", "message": "must be 10 digits" } ] }
```

## Pull requests

| # | Problem | PR |
|---|---------|----|
| P1 | Items and Orders API | |
| P2 | Order Search | |
| P3 | Daily Limits | |
| P4 | Cancellation and Daily Collection | |
