# Addresses API

A small Spring Boot service that stores and serves user addresses, backed by an in-memory H2
database. See [`EXPLANATION.md`](./EXPLANATION.md) for the full write-up of the refactor, design
decisions, assumptions and proposed next steps.

## Requirements

- Java 17 (LTS)
- Maven 3.9+
- Docker (optional, for the containerized run)

## Running

```bash
# Tests
mvn clean test

# Locally (http://localhost:8080)
mvn spring-boot:run

# Containerized
docker build -t address-service .
docker run -p 8080:8080 address-service
# or
docker compose up --build
```

## API

Base path: `/api/v1`

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/api/v1/addresses` (also `/addresses`) | List all addresses |
| `GET` | `/api/v1/addresses/{id}` (also `/addresses/{id}`) | Get a single address (`404` if unknown) |
| `GET` | `/api/v1/users/{userId}/addresses?type=INVOICE\|SHIPPING` (also `/{userId}/addresses`) | List a user's addresses, optional type filter |
| `POST` | `/api/v1/addresses` (also `/addresses`) | Create an address (`201` with `Location` header) |

Health: `GET /actuator/health`

### Create example

```bash
curl -X POST http://localhost:8080/api/v1/addresses \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "11111111-2222-3333-4444-555555555555",
    "addressName": "new home",
    "street": "10 Test Street",
    "city": "Amsterdam",
    "postalCode": "1011AB",
    "region": "NH",
    "country": "NL",
    "type": "SHIPPING"
  }'
```

### Error shape

All errors return a consistent JSON body:

```json
{
  "timestamp": "2026-06-17T14:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/addresses",
  "fieldErrors": { "city": "must not be blank" }
}
```
