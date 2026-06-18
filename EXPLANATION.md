# Addresses API – Refactor & Enhancement

This document explains how I analysed the intern's code, what I changed and why, the new
functionality I added, how the service is containerized, the assumptions I made, and how I would
take this beyond an MVP.

---

## 1. Analysis of the original code & prioritized list of changes

The original code worked, but it concentrated several performance, maintainability and security
problems into a single `@Controller` class. Below is the prioritized list of changes I identified.
Everything in **Priority 1–3** has been implemented within the time box.

### Priority 1 – Performance: filter in the database, not in memory

**Problem.** `GET /{userId}/addresses` loaded the _entire_ `addresses` table with
`SELECT * FROM addresses`, copied it into a new `ArrayList`, then removed non-matching rows with a
manual `Iterator` loop, and finally looped again to filter by type:

```java
userAddresses.addAll(getAllAddresses());
Iterator<AddressesResource> iter = userAddresses.iterator();
boolean userFound = false;
while (!userFound) { ... iter.remove(); ... }
```

This is `O(n)` in both time and memory for _every_ request and does not scale: with a million
addresses, fetching one user's records reads a million rows. The `while (!userFound)` loop is also
confusingly named (it never actually tracks "found") and is easy to break.

**Fix.** Push filtering down to SQL with parameterized `WHERE` clauses
(`WHERE user_id = ?`, optionally `AND address_type = ?`) and add an index on `user_id`. The
database returns only the rows we need. See `AddressRepository`.

**Why it matters.** Lower latency, far less memory/GC pressure, and the work scales with the
result size instead of the table size.

### Priority 2 – Security: parameterized queries everywhere

**Problem.** The original read path happened to use a constant query, but the codebase set no
pattern for safe queries, and the new write endpoint is a classic SQL-injection target.

**Fix.** All queries (reads and the new insert) use `JdbcTemplate` with bound parameters (`?`),
never string concatenation. Input is also validated before it reaches the database (see Priority 4).

**Why it matters.** Prevents SQL injection, the most damaging and common API vulnerability for a
data-backed service.

### Priority 3 – Maintainability: introduce a layered architecture

**Problem.** A single `AddressesController` did everything: created the schema, seeded data,
mapped rows, and implemented business logic. It also used both field injection (`@Autowired`) and
constructor injection of the same `JdbcTemplate`, ran DDL/seed SQL in its constructor, used
`@Controller` + `@ResponseBody` instead of `@RestController`, and used `@RequestMapping` without an
HTTP method (so the read endpoints accepted _any_ verb, including POST/DELETE).

**Fix.** Split responsibilities into conventional layers:

| Layer       | Class                                                 | Responsibility                                |
| ----------- | ----------------------------------------------------- | --------------------------------------------- |
| Web         | `AddressController`                                   | HTTP routing, status codes, (de)serialization |
| Web         | `GlobalExceptionHandler`                              | Maps exceptions → consistent error bodies     |
| Service     | `AddressService`                                      | Business logic, id generation                 |
| Persistence | `AddressRepository`                                   | Parameterized SQL access                      |
| Model       | `Address`, `AddressType`                              | Immutable domain types                        |
| DTO         | `CreateAddressRequest`, `AddressResponse`, `ApiError` | Public API contract                           |

Other clean-ups:

- `@RestController` + explicit `@GetMapping` / `@PostMapping` (verbs are now constrained).
- Constructor injection only (immutable, test-friendly, no reflection-only fields).
- DDL and seed data moved out of Java into Spring Boot's `schema.sql` / `addresses_data.sql` (run once at
  startup), so the controller is no longer responsible for database setup.
- DTOs are separate from the persistence model, so the storage schema and the public contract can
  evolve independently. Records make them immutable and concise.

**Why it matters.** Clear seams make the code testable, easier to reason about, and safe to change.

### Priority 4 – Robustness: input validation & consistent error handling

**Problem.** The original code had no validation and no error handling. A bad `type` value, a
malformed body, or any DB error would surface as a raw 500 with a stack trace, and
`AddressType.valueOf(...)` would throw on unexpected data.

**Fix.**

- Bean Validation (`jakarta.validation`) on `CreateAddressRequest` (`@NotBlank`, `@Size`, `@NotNull`).
- A `@RestControllerAdvice` (`GlobalExceptionHandler`) that returns a single, structured `ApiError`
  JSON shape for `400` (validation / malformed / bad enum), `404` (unknown address), and `500`.
- The `type` query parameter is bound directly to the `AddressType` enum, so invalid values produce
  a clean `400` instead of leaking through.

**Why it matters.** Predictable, machine-readable errors for clients and no internal detail leakage.

### Priority 5 – API design & versioning

**Problem.** Routes such as `/{userId}/addresses` sit at the root and can collide with other
top-level paths; there was no versioning.

**Fix.** Namespaced, versioned routes under `/api/v1`, with the user route nested under
`/users/{userId}/addresses`. (This is a breaking change to the contract – see _Assumptions_.)

### Priority 6 – Tests

**Problem.** No tests existed, so any refactor was risky.

**Fix.** Added `AddressControllerTest` (full `@SpringBootTest` + `MockMvc`) covering the happy paths,
type filtering, unknown user/address, invalid enum, address creation + read-back, and validation
failures.

---

## 2. The new endpoint – create an address

```
POST /api/v1/addresses
Content-Type: application/json

{
  "userId": "11111111-2222-3333-4444-555555555555",
  "addressName": "new home",
  "street": "10 Test Street",
  "city": "Amsterdam",
  "postalCode": "1011AB",
  "region": "NH",
  "country": "NL",
  "type": "SHIPPING"
}
```

- **`201 Created`** on success, with a `Location` header pointing at
  `GET /api/v1/addresses/{id}` and the created resource in the body.
- The **`id` is generated server-side** (UUID) – clients cannot set or overwrite it.
- **`400 Bad Request`** with field-level errors when validation fails or the body/enum is invalid.

A companion `GET /api/v1/addresses/{id}` was added so the created resource is retrievable and to
demonstrate the `404` path.

---

## 3. Containerization

A multi-stage `Dockerfile`:

1. **Build stage** (`maven:3.9-eclipse-temurin-17`) resolves dependencies (cached layer) and builds
   the executable jar.
2. **Runtime stage** (`eclipse-temurin:17-jre`) copies only the jar, runs as a **non-root** user,
   exposes `8080`, and defines a `HEALTHCHECK` against the Actuator health endpoint.

```bash
docker build -t address-service .
docker run -p 8080:8080 address-service
# or
docker compose up --build
```

---

## 4. Assumptions

- **In-memory H2 only.** Data is seeded on every startup and is not durable (challenge requirement).
- **Server-generated ids.** `POST` ignores any client-supplied id and assigns a UUID.
- **A user with no addresses returns `200` with `[]`**, not `404` – `404` is reserved for a missing
  single address by id. This matches the original behaviour for the collection endpoint.
- **Breaking API change is acceptable.** Routes moved to `/api/v1/...`. For a real migration I would
  keep the old paths temporarily behind a deprecation notice.
- **Java 17.** The original `pom.xml` targeted Java 21; the build/runtime available here is Java 17
  (an LTS), so I set `java.version` to 17. Bumping back to 21 only requires changing that property
  and the Docker base images.
- **`region` is optional**; all other address fields are required and capped at 255 chars to match
  the column definitions.
- **No authentication** is in scope for the MVP (see further improvements).

---

## 5. Library / framework choices

- **Spring Boot Web + JDBC** – already in the project; `JdbcTemplate` keeps the data layer explicit
  and lightweight without pulling in a full ORM for a single table.
- **`spring-boot-starter-validation`** (Hibernate Validator) – declarative, well-understood request
  validation instead of hand-rolled `if` checks.
- **`spring-boot-starter-actuator`** – a production-standard `/actuator/health` endpoint used by the
  Docker `HEALTHCHECK` (and any future orchestrator readiness/liveness probes).
- **`spring-boot-starter-test`** (JUnit 5 + MockMvc) – the standard Spring testing stack.
- **Java `record`s** – concise, immutable DTOs and domain model with no boilerplate.

No heavier dependencies (JPA/Hibernate, MapStruct, Lombok) were added: for one table they would add
complexity without clear MVP value.

---

## 6. Suggestions for further improvements (prioritized)

1. **Authentication & authorization.** Add Spring Security (e.g. OAuth2/JWT) so a user can only
   read/write their own addresses. Highest priority for anything handling personal data.
2. **A real, durable database + migrations.** Move to PostgreSQL with Flyway/Liquibase managing the
   schema; H2 loses all data on restart and is not production-grade.
3. **Pagination, sorting & filtering on the collection endpoints.** `GET /addresses` returns the
   whole table; add `page`/`size`/`sort` to keep responses bounded as data grows.
4. **Update & delete endpoints (`PUT`/`PATCH`/`DELETE`)** plus optimistic locking for full CRUD.
5. **Richer validation & data quality.** Country/region against ISO 3166, postal-code format per
   country, and uniqueness rules (e.g. one default shipping address per user).
6. **Observability.** Structured JSON logging with correlation ids, Micrometer metrics, and
   distributed tracing.
7. **API documentation.** Add springdoc-openapi to publish an OpenAPI/Swagger UI contract.
8. **Rate limiting & request-size limits** at the gateway/filter level to protect the service.
9. **CI/CD pipeline** running build, tests, static analysis and a container vulnerability scan, plus
   image publishing.
10. **Idempotency for `POST`** (e.g. an `Idempotency-Key` header) to make retries safe.

---

## 7. How to run & try it

```bash
# Run the test suite
mvn clean test

# Run locally
mvn spring-boot:run

# Examples
curl http://localhost:8080/api/v1/addresses
curl "http://localhost:8080/api/v1/users/a1b2c3d4-e5f6-7890-abcd-ef1234567890/addresses?type=INVOICE"
curl -X POST http://localhost:8080/api/v1/addresses \
  -H "Content-Type: application/json" \
  -d '{"userId":"11111111-2222-3333-4444-555555555555","addressName":"new home","street":"10 Test Street","city":"Amsterdam","postalCode":"1011AB","region":"NH","country":"NL","type":"SHIPPING"}'
```
