# TASK-QUALITY-GATE-001 — Execution Evidence

> **Classificação documental:** EVIDENCE / CURRENT FOR THE RECORDED WORKTREE. Este registro comprova a execução da Task no estado identificado abaixo; não substitui nova execução após mudanças posteriores e não fecha o backend quality gate completo.

## Identification

- **Phase:** 16 — Sprint Execution
- **Sprint:** Sprint 1
- **Task:** `TASK-QUALITY-GATE-001` — Alinhar bootstrap de Payment nos JPA test slices
- **Epic:** `EPIC-QUALITY-GATE`
- **Priority:** `CRITICAL`
- **GitHub Issue:** [#147](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/147)
- **Branch:** `feat/estruct-front`
- **Base HEAD:** `89e70f1347cfeb8742ce92f22bdc937f7b5b9cdb`
- **Execution date:** 2026-09-22, America/Sao_Paulo
- **Initial canonical/Project status:** `READY` / `Ready`
- **Final canonical/Project status:** `REVIEW` / `In review`

## Readiness

- Docker/Testcontainers was the only execution dependency and was available through Docker Desktop `28.3.3`.
- No HARD dependency, blocking PEND, conflict or architectural decision prevented the Task from starting.
- `NFR-013`, accepted `ADR-007`, `TD-003`, Phase 11 group A and the Task specification defined the boundary.
- There is no business rule or business use case implemented by this Task; it repairs the transversal test foundation.
- Security boundary: retain the real Payment mappings and migrations; do not exclude financial entities or create a divergent fixture.

## Root Cause and Change

The five affected `@DataJpaTest` contexts configured Flyway with 30 non-Payment migrations while Spring loaded the application's global JPA persistence unit. Hibernate therefore validated `PaymentEntity`/`PaymentAttemptEntity` against a database without `payment.payment` and stopped each context.

The correction adds `classpath:db/migration/payment` to the Flyway locations of:

- `CartDatabaseMigrationTest`;
- `CatalogDatabaseMigrationTest`;
- `CustomerDatabaseMigrationTest`;
- `IdentityDatabaseMigrationTest`;
- `IdentityTransactionalIntegrationTest`.

The contexts now run the six existing Payment migrations in addition to their previous 30 migrations. Hibernate continues with `spring.jpa.hibernate.ddl-auto=validate`, so the production mappings remain part of the test contract. No production migration, schema, application behavior or API contract changed.

## Environment

- Windows 11 `amd64`;
- Java `24.0.2` (Oracle);
- Maven `3.9.16`;
- Spring Boot `4.1.1`;
- Testcontainers `2.0.5`;
- PostgreSQL container `postgres:18-alpine` (`18.6` reported at runtime);
- Docker Desktop server `28.3.3`.

## Commands and Results

### Environment dependency

```powershell
docker info --format '{{.ServerVersion}}'
```

Result: `28.3.3`.

### Directed baseline before the change

```powershell
.\mvnw.cmd "-Dtest=CartDatabaseMigrationTest,CatalogDatabaseMigrationTest,CustomerDatabaseMigrationTest,IdentityDatabaseMigrationTest,IdentityTransactionalIntegrationTest" test
```

Result: `BUILD FAILURE`; `Tests run: 33, Failures: 0, Errors: 33, Skipped: 0`. The first context failure and the repeated context failures reported `Schema validation: missing table [payment.payment]` after Flyway applied 30 migrations.

### Directed validation after the change

```powershell
.\mvnw.cmd "-Dtest=CartDatabaseMigrationTest,CatalogDatabaseMigrationTest,CustomerDatabaseMigrationTest,IdentityDatabaseMigrationTest,IdentityTransactionalIntegrationTest" test
```

Result: `BUILD SUCCESS`; `Tests run: 33, Failures: 0, Errors: 0, Skipped: 0`. The logs show 36 migrations validated/applied in each affected context, including `payment create schema`, `payment create tables`, Pix instructions, webhook inbox, webhook reconciliation and attempt recovery. Hibernate initialized the global persistence unit successfully.

### Backend regression suite

```powershell
.\mvnw.cmd test
```

Result: `BUILD FAILURE`; `Tests run: 553, Failures: 1, Errors: 5, Skipped: 0`, therefore `547` passed. This is an improvement from the historical/current pre-change `514` passes and `38` errors without claiming a complete green gate.

The remaining non-approved results are outside this Task and match the preserved plan:

- 5 errors in `CartModuleIntegrationTest`, `CatalogModuleIntegrationTest`, `NewArrivalsIntegrationTest`, `CustomerModuleIntegrationTest` and `IdentityModuleIntegrationTest`, each caused by `relation "event_publication" does not exist`; this is the scope of `TASK-QUALITY-GATE-002`.
- 1 failure in `CatalogEndpointSecurityTest.customerCannotCreateProducts`: expected `403`, observed `400`; the normative cause remains `UNVERIFIED` and belongs to conditional `TASK-QUALITY-GATE-003`.

No failure introduced by the `TASK-QUALITY-GATE-001` change was observed.

## Files Changed

- five affected JPA test configurations listed above;
- `docs/06-quality/testing-strategy.md`, documenting the global JPA scan/bootstrap contract;
- the canonical Task and global task index, reconciled to `REVIEW`;
- this evidence and its support index entry;
- generated `graphify-out/` artifacts from `graphify update .`.

## Graphify

Graphify was queried before source inspection and used to locate the Task, Payment aggregate/mappings and affected tests. After the change, `graphify update .` rebuilt the graph with `12120` nodes and `29605` edges; a follow-up query returned the Task, `PaymentEntity` and `CartDatabaseMigrationTest` in the updated graph.

`TD-003` remains open: all 41 SQL files still contributed no semantic nodes because `tree_sitter_sql` is unavailable. The Payment SQL migrations were therefore inspected directly. This limitation does not invalidate the runtime test evidence.

## Requirements, Decisions and Gates

- `NFR-013`: this document preserves executable test evidence and residual gaps.
- `ADR-007`: the complete release gate is not claimed; only this bootstrap defect is ready for review.
- `TD-003`: unchanged/open.
- `SEC-WO-001`: `OPEN / RELEASE BLOCKER`.
- `SEC-IDENT-001`: mandatory/unsatisfied.
- all 17 PENDs and 12 conflicts remain unchanged; none was resolved by inference.

## Acceptance and Residual Risk

- The known 33 Payment-bootstrap errors no longer occur: satisfied by the directed 33/33 result.
- Production migrations remain unchanged: satisfied; only test annotation properties changed.
- Intended mappings remain validated: satisfied by successful Hibernate schema validation against the existing Payment migrations.
- The backend quality gate remains red for 5 errors and 1 failure assigned to separate planned Tasks.
- Hikari shutdown warnings were observed while Testcontainers databases were closing; they did not produce test failures and are not reclassified by this Task.

## Cold Handoff

`TASK-QUALITY-GATE-001` is implemented and ready for review, not `DONE`. The next Sprint task by canonical order is `TASK-QUALITY-GATE-002` / Issue `#148`; it appears executable now because it has no HARD dependency or decision blocker, but it was deliberately not started in this execution. Its scope is the five `event_publication` bootstrap errors preserved above.
