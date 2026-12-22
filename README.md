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

## API

| Method | Path | What |
|---|---|---|
| `POST` | `/api/temples/{templeId}/items` | Create an item: `name`, `price`, `active` and an optional `dailyLimit` |
| `PUT` | `/api/temples/{templeId}/items/{itemId}` | Update an item. Leaving out `dailyLimit` removes the limit; 409 `DAILY_LIMIT_BELOW_ORDERS` if more is already ordered for today or a later date |
| `GET` | `/api/temples/{templeId}/items`, `/api/temples/{templeId}/items/{itemId}` | List or read items |
| `POST` | `/api/temples/{templeId}/orders` | Place an order: `devoteeName`, `phone`, `counter`, `collectionDate`, `items[{itemId, quantity}]`. The server computes the total. 409 `DAILY_LIMIT_EXCEEDED` if an item would go over its limit for that collection date |
| `GET` | `/api/temples/{templeId}/orders?collectionDate=&status=&phone=&size=&cursor=` | Search orders, newest first. Every filter is optional; `status` is `PLACED` or `CANCELLED`; `size` is 1 to 100 (default 20). For the next page, repeat the search with `cursor` set to `nextCursor` |
| `GET` | `/api/orders/{orderId}` | Read an order |
| `POST` | `/api/orders/{orderId}/cancel` | Cancel an order and free its daily limit. Repeating it changes nothing |
| `GET` | `/api/temples/{templeId}/daily-collection?date=` | Quantity and amount per item, and the total, for orders placed on that date in Indian Standard Time. Cancelled orders are left out |

Three temples are created by the first migration: 1 Sabarimala, 2 Vaikom, 3 Ambalappuzha.
Dates are calendar dates in Indian Standard Time.

```bash
curl -X POST localhost:8080/api/temples/1/items -H 'Content-Type: application/json' \
  -d '{"name":"Aravana","price":100,"active":true,"dailyLimit":500}'
curl -X POST localhost:8080/api/temples/1/orders -H 'Content-Type: application/json' \
  -d '{"devoteeName":"Meera","phone":"9847012345","counter":"Pamba","collectionDate":"2027-01-10","items":[{"itemId":1,"quantity":2}]}'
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
| P1 | Items and Orders API | [#1](../../pull/1) |
| P2 | Order Search | [#2](../../pull/2) |
| P3 | Daily Limits | [#3](../../pull/3) |
| P4 | Cancellation and Daily Collection | [#4](../../pull/4) |
