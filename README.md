# Blob AI — Backend

**Blob AI is an Organizational Intelligence Platform.** It transforms successful
AI-assisted work into reusable organizational capabilities, so teams stop
re-solving the same problems and stop wasting LLM tokens, compute and
engineering time.

> **Core principle:** every successful execution should increase the intelligence
> available for future executions. The system becomes more efficient over time
> because it remembers what has already worked.

This repository contains the **backend only**. It is designed as the foundation
of a commercial multi-tenant SaaS platform that will later support AI agent
runtimes, LLM provider integrations, GitHub automation, a workflow execution
engine, vector memory and a capability marketplace — without rewriting the core
architecture.

---

## Table of contents

- [Technology stack](#technology-stack)
- [Architecture](#architecture)
- [Domain model](#domain-model)
- [Capability deduplication](#capability-deduplication)
- [Security & multi-tenancy](#security--multi-tenancy)
- [Getting started](#getting-started)
- [Configuration](#configuration)
- [API reference](#api-reference)
- [Database](#database)
- [Testing](#testing)
- [Project structure](#project-structure)
- [Roadmap](#roadmap)

---

## Technology stack

| Concern          | Choice                                    |
|------------------|-------------------------------------------|
| Language         | Java 21                                   |
| Framework        | Spring Boot 3.5.x                         |
| Security         | Spring Security + JWT (jjwt), BCrypt      |
| Persistence      | Spring Data JPA / Hibernate               |
| Database         | PostgreSQL 16                             |
| Migrations       | Flyway                                    |
| Cache / sessions | Redis (wired, reserved for future use)    |
| Build            | Maven                                     |
| Containerization | Docker / Docker Compose                   |

---

## Architecture

The backend follows **Clean Architecture** and **Domain-Driven Design**, with
strict layering and one package per bounded context.

```
HTTP  →  Controller  →  Service  →  Repository  →  Database
             │             │            │
           DTOs      business logic   Spring Data JPA
                     + authorization
```

Guiding rules (enforced throughout the codebase):

- **No business logic in controllers.** Controllers validate input DTOs and
  delegate to services.
- **Authorization lives in the service layer**, not the controller. Every
  tenant-scoped operation passes through `OrganizationAccessService`.
- **Flyway owns the schema.** Hibernate runs with `ddl-auto: validate` — it
  never mutates production tables, it only asserts that entity mappings match the
  migrated schema.
- **Consistent API contract.** Every endpoint returns an `ApiResponse<T>`
  envelope; all errors flow through a single `GlobalExceptionHandler`.

---

## Domain model

Each domain is an isolated package (`controller` / `service` / `repository` /
`domain` / `dto`).

| Domain           | Responsibility                                                                 |
|------------------|-------------------------------------------------------------------------------|
| **User**         | Accounts, platform role, BCrypt-hashed credentials.                            |
| **Organization** | Tenants. Membership (`organization_members`) is the authority for isolation.  |
| **Project**      | A connected software project (Spring Boot app, React app, mobile app, …).     |
| **Agent**        | Global specialized AI workers (Backend, DevOps, Security, Database, QA).       |
| **Execution**    | Immutable record of an agent task: status, duration, token usage, outcome.    |
| **Workflow**     | Reusable, ordered problem-solving processes (schema + reference in place).     |
| **Capability**   | Proven reusable intelligence — the platform's core intellectual property.      |

---

## Capability deduplication

Capabilities are the core IP, and the platform **evolves them instead of letting
them multiply**. Before a capability is created, `CapabilityService` runs a
deduplication pipeline:

1. **Exact name match** — names are normalized (lower-cased, accent/punctuation
   stripped, stop-words removed, tokens sorted) and compared. A per-tenant unique
   index on `normalized_name` is the database backstop, even under races.
2. **Category match** — same-category candidates are gathered for comparison.
3. **Semantic (lexical) similarity** — token-set (Jaccard) overlap of names, with
   a lower threshold when categories agree.

If a match is found, the existing capability is **evolved** — usage count and
metrics accumulate, and a new `capability_versions` row is written only when a
*meaningful* improvement (new description or workflow) arrives.

```
Existing:  "Spring Boot JWT Authentication"   (SECURITY)
Incoming:  "JWT Authentication with Spring Security"  (SECURITY)
Result:    → no duplicate created; existing capability evolved, usage_count++
```

The matcher is defined behind an **extensible interface**:

```java
public interface CapabilitySimilarityChecker {
    Optional<SimilarityMatch> findBestMatch(String name, String category, List<Capability> existing);
    enum MatchType { EXACT_NAME, SEMANTIC_LEXICAL, VECTOR }
}
```

The current implementation is `LexicalCapabilitySimilarityChecker`. The
`VECTOR` match type is reserved so a future embedding/vector-search
implementation can plug in **without touching the capability service**.

---

## Security & multi-tenancy

- **Stateless JWT authentication.** `POST /api/auth/register` and
  `POST /api/auth/login` return a signed bearer token; every other request is
  authenticated by the `JwtAuthenticationFilter`.
- **BCrypt** password hashing; plaintext passwords are never stored or logged.
- **Role-based access control** with three roles:

  | Role                 | Scope        | Meaning                                   |
  |----------------------|--------------|-------------------------------------------|
  | `SYSTEM_ADMIN`       | platform     | Cross-tenant super-user.                  |
  | `ORGANIZATION_OWNER` | organization | Owns and administers an organization.     |
  | `MEMBER`             | both         | Standard user.                            |

- **Tenant isolation is enforced at the service layer.** `OrganizationAccessService.assertMember(...)` /
  `assertOwner(...)` gate every organization-scoped read and write, so a caller
  can never touch data belonging to an organization they are not a member of.
  `SYSTEM_ADMIN` bypasses tenant boundaries by design.

---

## Getting started

### Prerequisites

- JDK 21+
- Maven 3.9+
- Docker & Docker Compose (for PostgreSQL and Redis)

### 1. Start infrastructure

```bash
docker compose up -d postgres redis
```

This starts PostgreSQL on `localhost:5432` and Redis on `localhost:6379` with
the default development credentials (`blobai` / `blobai`).

### 2. Run the application

```bash
mvn spring-boot:run
```

On startup, Flyway applies all migrations and Hibernate validates that the
entity mappings match the schema. The API is then available at
`http://localhost:8080`.

### 3. Try it

```bash
# Register
curl -s -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"dev@blobai.com","password":"s3cretpw!","fullName":"Dev User"}'

# Use the returned accessToken as a bearer token
curl -s http://localhost:8080/api/agents \
  -H 'Authorization: Bearer <accessToken>'
```

---

## Configuration

All configuration is environment-driven; **no secrets are hardcoded**. The local
defaults in `application.yml` are development conveniences only.

| Variable         | Description                              | Default (dev)            |
|------------------|------------------------------------------|--------------------------|
| `DB_URL`         | JDBC URL                                 | `jdbc:postgresql://localhost:5432/blobai` |
| `DB_USERNAME`    | Database user                            | `blobai`                 |
| `DB_PASSWORD`    | Database password                        | `blobai`                 |
| `REDIS_HOST`     | Redis host                               | `localhost`              |
| `REDIS_PORT`     | Redis port                               | `6379`                   |
| `JWT_SECRET`     | HMAC signing key (**≥ 32 bytes**)        | dev-only placeholder     |
| `JWT_ACCESS_TTL` | Access-token lifetime (ISO-8601)         | `PT1H`                   |
| `SERVER_PORT`    | HTTP port                                | `8080`                   |

> **Production:** always set a strong `JWT_SECRET` and real database credentials
> via the environment. The application refuses to start if `JWT_SECRET` is
> shorter than 32 bytes.

---

## API reference

All responses use the envelope:

```json
{ "success": true, "data": { }, "error": null, "timestamp": "2026-07-22T12:00:00Z" }
```

Errors:

```json
{ "success": false, "data": null,
  "error": { "code": "VALIDATION_ERROR", "message": "Request validation failed",
             "fieldErrors": { "email": ["email must be a valid address"] } },
  "timestamp": "2026-07-22T12:00:00Z" }
```

| Method & path                   | Auth | Description                                            |
|---------------------------------|------|--------------------------------------------------------|
| `POST /api/auth/register`       | —    | Create an account, return a bearer token.              |
| `POST /api/auth/login`          | —    | Authenticate, return a bearer token.                   |
| `POST /api/organizations`       | ✔    | Create an org (creator becomes `ORGANIZATION_OWNER`).  |
| `GET  /api/organizations/{id}`  | ✔    | Get an organization the caller belongs to.             |
| `POST /api/projects`            | ✔    | Create a project in an organization.                   |
| `GET  /api/projects`            | ✔    | List projects (`?organizationId=…`, paginated).        |
| `GET  /api/projects/{id}`       | ✔    | Get a project.                                         |
| `GET  /api/agents`              | ✔    | List platform agents (paginated).                      |
| `POST /api/capabilities`        | ✔    | Create **or evolve** a capability (dedup applied).     |
| `GET  /api/capabilities`        | ✔    | List capabilities (`?organizationId=…`, paginated).    |
| `GET  /api/capabilities/search` | ✔    | Search capabilities (`?organizationId=…&query=…`).     |
| `POST /api/executions`          | ✔    | Record an execution.                                   |
| `GET  /api/executions/{id}`     | ✔    | Get an execution.                                      |

Paginated endpoints accept standard Spring `page`, `size` and `sort` parameters
and return a `PageResponse` (`content`, `page`, `size`, `totalElements`,
`totalPages`, `first`, `last`).

---

## Database

Schema is defined entirely by Flyway migrations in
`src/main/resources/db/migration`.

| Migration | Contents                                                                    |
|-----------|-----------------------------------------------------------------------------|
| `V1`      | `users`, `organizations`, `organization_members`                            |
| `V2`      | `projects`, `agents`, `workflows`                                           |
| `V3`      | `capabilities`, `capability_versions`, `capability_usage_history`           |
| `V4`      | `executions`                                                                |
| `V5`      | Seed the default specialized agents                                         |

Design conventions applied across all tables:

- **UUID primary keys** (`gen_random_uuid()`).
- **`created_at` / `updated_at`** audited timestamps.
- **Soft deletion** (`deleted_at`) where appropriate; executions and usage
  history are immutable and therefore hard records.
- **Foreign keys** with appropriate `ON DELETE CASCADE` / `SET NULL` semantics.
- **Partial unique indexes** for active-row uniqueness (e.g. email, org slug,
  per-tenant capability `normalized_name`).
- **Indexes** on all tenant and lookup columns.

---

## Testing

Fast, infrastructure-free unit tests cover the critical business logic:

```bash
mvn test
```

| Test                                       | Verifies                                                        |
|--------------------------------------------|----------------------------------------------------------------|
| `AuthServiceTest`                          | Password hashing, duplicate-email rejection, login fail-closed.|
| `LexicalCapabilitySimilarityCheckerTest`   | Exact / semantic matching and category thresholds.             |
| `CapabilityServiceTest`                    | New-vs-evolve dedup, usage accumulation, versioning.           |
| `OrganizationAccessServiceTest`            | Tenant isolation and role enforcement.                         |

---

## Project structure

```
com.blobai
├── auth            # authentication, JWT, Spring Security config
├── user            # user account + role
├── organization    # tenants, membership, access guard
├── project         # connected software projects
├── agent           # global specialized AI workers
├── execution       # agent task records
├── workflow        # (schema/reference in place)
├── capability      # core IP: capabilities, versions, usage, dedup
├── common          # ApiResponse, exceptions, base entities, utils
└── infrastructure  # cross-cutting infrastructure
```

---

## Roadmap

The foundation is intentionally built so these can be added without reworking
the core:

- Capability usage recording driven by execution completion.
- Vector/embedding-based capability similarity (`MatchType.VECTOR`).
- Workflow execution engine and endpoints.
- Organization member management (invite / list / remove).
- Refresh tokens and token revocation.
- Redis-backed caching.
- AI agent runtime, LLM provider integrations, GitHub automation.
- Capability marketplace and enterprise deployments.

---

## License

Proprietary. © Blob AI. All rights reserved.
