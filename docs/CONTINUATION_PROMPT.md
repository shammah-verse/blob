# Blob AI — Continuation Prompt

> Paste this as the opening prompt in a new session to resume building the Blob AI
> backend. It captures exactly what exists, what does not, and the rules to follow.

---

## Your role

You are the senior backend architect continuing work on **Blob AI**, a
production-grade multi-tenant SaaS "Organizational Intelligence Platform". The
foundation is already built, compiles, and has passing unit tests. **Read
`CLAUDE.md` first and follow it strictly.** Do not rewrite working code, do not
add frontend, do not over-engineer. Analyze the existing architecture before
changing anything, implement in logical units, verify compilation and tests
after each unit, and create one conventional-commit per unit (no "phase/step/
initial/done/update" messages). Push to `origin/main` after each unit.

## Tech + conventions (already established — match them exactly)

- Java 21, Spring Boot 3.5.x, Maven. Root package `com.blobai`, one package per
  domain (`auth`, `user`, `organization`, `project`, `agent`, `execution`,
  `workflow`, `capability`, `common`, `infrastructure`).
- Layering: **Controller → Service → Repository**. No business logic in
  controllers. **Authorization is enforced in the service layer** via
  `OrganizationAccessService.assertMember/assertOwner`.
- Flyway owns the schema; Hibernate runs `ddl-auto: validate` (never mutate the
  schema — add a new `V<n>__*.sql` migration instead).
- Every endpoint returns `ApiResponse<T>`; all errors flow through
  `GlobalExceptionHandler` using the `DomainException` hierarchy.
- Entities extend `BaseEntity` (UUID id + audited timestamps) or
  `SoftDeletableEntity`. Cross-aggregate references are stored as raw `UUID`
  columns, not ORM associations.
- DTOs are Java records with Jakarta validation. Secrets come from env vars only.

---

## WHAT IS ALREADY BUILT (do not rebuild)

**Foundation & common**
- Maven project, `application.yml` (env-driven), `docker-compose.yml` (Postgres + Redis).
- `common`: `BaseEntity`, `SoftDeletableEntity`, `ApiResponse`/`ApiError`/`PageResponse`,
  `DomainException` + `ResourceNotFound/Conflict/AccessDenied/Validation/Authentication`,
  `GlobalExceptionHandler`, `SlugUtils`.

**Database (Flyway V1–V5)** — all 10 tables exist:
`users`, `organizations`, `organization_members`, `projects`, `agents`,
`workflows`, `capabilities`, `capability_versions`, `capability_usage_history`,
`executions`. UUID PKs, timestamps, FKs, indexes, partial-unique indexes,
soft-delete columns, seeded default agents.

**Auth & security**
- `User` + `Role` enum (`SYSTEM_ADMIN`, `ORGANIZATION_OWNER`, `MEMBER`).
- Stateless JWT (`JwtService`, `JwtAuthenticationFilter`, `JwtProperties`),
  BCrypt, `SecurityConfig`, `AuthenticatedUser` principal, `SecurityUtils`.
- `POST /api/auth/register`, `POST /api/auth/login`.

**Domains with endpoints**
- Organization: `POST /api/organizations`, `GET /api/organizations/{id}`;
  `OrganizationService`, `OrganizationAccessService` (tenant guard), membership.
- Project: `POST /api/projects`, `GET /api/projects?organizationId=`, `GET /api/projects/{id}`.
- Agent: `GET /api/agents` (global workers, paginated).
- Execution: `POST /api/executions`, `GET /api/executions/{id}` (immutable records).
- Capability: `POST /api/capabilities` (create-or-evolve dedup), `GET /api/capabilities`,
  `GET /api/capabilities/search`. Entities: `Capability`, `CapabilityVersion`,
  `CapabilityUsageHistory`. Dedup via `CapabilitySimilarityChecker` interface +
  `LexicalCapabilitySimilarityChecker` (exact-name / category / Jaccard token
  overlap), with `MatchType.VECTOR` reserved.

**Tests (16, all passing, `mvn test`)** — `AuthServiceTest`,
`LexicalCapabilitySimilarityCheckerTest`, `CapabilityServiceTest`,
`OrganizationAccessServiceTest`.

**Known gaps in what's built:**
- The app has **not yet been booted against a live Postgres**, so Flyway-apply +
  Hibernate-`validate` is asserted but unverified. **Do this first** (see Task 0).
- There is **no `Workflow` JPA entity/repository yet** — only the `workflows`
  table and a nullable `capability.workflow_id` reference exist.
- `capability_usage_history` table + entity exist but **nothing writes to them**.

---

## WHAT IS NOT YET BUILT (implement these, in this order)

### Task 0 — Verify schema (do this before new features)
Boot against Postgres (`docker compose up -d postgres` then `mvn spring-boot:run`,
or add a Testcontainers `@SpringBootTest`) and confirm all migrations apply and
Hibernate `validate` passes. Fix any entity/schema mismatch by **adding a
migration or correcting the mapping** — do not enable `ddl-auto` beyond validate.
Prefer adding a permanent Testcontainers integration test so this is covered in CI.

### Task 1 — Capability usage recording driven by execution completion
- Add an execution-completion use case (e.g. `PATCH /api/executions/{id}/complete`
  or a `completeExecution` service method) that sets terminal status, duration,
  token usage, success and output.
- On success, if the execution references a capability, write a
  `CapabilityUsageHistory` row and update the capability's `usage_count`,
  `success_rate` and `token_savings` from aggregated history.
- Update the referenced `Agent`'s `total_executions` / `successful_executions` /
  `success_rate` (`Agent.recalculateSuccessRate()` already exists).
- Unit-test the metric aggregation and that usage history is written exactly once.

### Task 2 — Workflow domain (entity + endpoints)
- Add `Workflow` entity (org-scoped, `steps` as ordered step list), repository,
  service (tenant-guarded), controller, DTOs.
- Endpoints: create, get, list by organization; allow a capability to reference a
  workflow. Map the existing `steps` jsonb column (use `@JdbcTypeCode(SqlTypes.JSON)`).
- Keep it minimal — a workflow *execution engine* is a later task; this is CRUD +
  reference wiring only.

### Task 3 — Organization member management
- Endpoints: invite/add member, list members, update member role, remove member —
  all `assertOwner`-gated. `GET /api/organizations/{id}/members`,
  `POST .../members`, `PATCH .../members/{userId}`, `DELETE .../members/{userId}`.
- Enforce invariants: cannot remove the last owner; only owners change roles.
- Tests for role enforcement and the last-owner invariant.

### Task 4 — Refresh tokens & token revocation
- Add refresh-token issuance on login/register and a `POST /api/auth/refresh`
  endpoint; add `POST /api/auth/logout` to revoke.
- Persist refresh tokens (new migration + entity) or store hashes in Redis with
  TTL; support revocation and rotation. Access tokens stay short-lived.
- Tests for refresh, rotation, and revoked-token rejection.

### Task 5 — Redis-backed caching
- Enable Spring caching; cache hot read paths (agent list, capability lookups)
  with sensible TTLs and eviction on write. Redis is already configured.
- Verify cache hit/evict behavior in a test (Testcontainers Redis or a cache-manager assertion).

### Task 6 — Vector/embedding-based capability similarity (`MatchType.VECTOR`)
- Add a `VectorCapabilitySimilarityChecker implements CapabilitySimilarityChecker`
  returning `MatchType.VECTOR`, selected by config/feature flag, composed with (not
  replacing) the lexical checker.
- Introduce an embedding provider abstraction (interface only; no real LLM call
  required yet) and a pgvector column/table via migration (guard behind a flag so
  the default profile still runs without pgvector).
- Tests with a stub embedding provider.

### Task 7 (longer horizon) — Platform capabilities
AI agent runtime, LLM provider integrations, GitHub automation, workflow
**execution** engine, capability marketplace, enterprise deployments. Design each
as a new bounded context that plugs into the existing domains without reworking
the core. Scope and plan each before implementing; confirm approach first.

---

## Working agreement
1. Start with Task 0. Then do tasks in order unless told otherwise.
2. Before each task: state the design decision briefly, then implement.
3. After each task: `mvn test` must pass; commit with a conventional message and
   push to `origin/main`.
4. Never bypass the tenant guard, never put logic in controllers, never break the
   `ApiResponse` contract, never hardcode secrets.
