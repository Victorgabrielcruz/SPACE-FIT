# Phase 10 — Cross-Validation Report

**Date:** 2026-09-21  
**Phase status:** COMPLETE  
**Repository status assessed:** working tree with pre-existing owner/Phase 8–9 changes preserved  
**Implementation changes performed:** none

## Executive Summary

Phase 10 cross-validated the approved baseline against the application, 41 Flyway migrations, configuration, versioned infrastructure, tests, operational documents and the existing Graphify graph.

The repository has a substantial implemented current platform: Identity registration/login/session/admin, Customer, Catalog/stock, Cart, Favorites, Storefront Content, Newsletter, current Checkout/Order/Payment, counter sales and durable messaging primitives. That implemented platform is not the same thing as the approved post-sale baseline.

The approved Order lifecycle, external-delivery acceptance, Cancellation, Return, Exchange, Refund obligation ledger, derived refund projection, Completion seals, Notification for the new flows and password recovery remain absent or conflicting. The current Order persists `PENDING_PAYMENT → PAID|CANCELLED`; the baseline requires payment approval to lead to `IN_PREPARATION → SHIPPED → DELIVERED`. The current database requires `delivery_fee` and includes `PaymentStatus.REFUNDED`, both contrary to the decided target model.

Production readiness is not demonstrated. The production topology is a design, not proven provisioned infrastructure. No repository evidence establishes an edge/reverse-proxy IP rate limit or an application rate limit by normalized identity for public Identity endpoints. Existing registration and login are therefore exposed without the decided layered abuse protection. Backup/restore, staging, monitoring delivery, legal gates and provider operations remain unvalidated.

Current test execution produced mixed evidence:

- frontend: **22 test files / 70 tests passed**;
- backend: **553 tests executed; 514 passed, 1 failed, 38 errored, 0 skipped**;
- `ArchitectureVerificationTest` passed;
- Flyway successfully validated and applied all **41 migrations** in full-context tests;
- the backend build failed because several sliced test contexts omit tables now required by global mappings/Modulith, plus one independent Catalog authorization assertion returned `400` instead of the expected `403`.

The audit result is therefore intentionally inconsistent: the Phase 10 investigation is complete, while the product is **not release-ready** and the security work orders remain open.

## Scope

The validation covered the following capabilities by domain rather than by file alone:

| Capability | Cross-validated state |
|---|---|
| Identity | Implemented for registration, registration status, login/logout, session, users, roles and audit; password recovery absent; public abuse protection incomplete |
| Customer | Implemented for current profile, address and admin-query flows |
| Catalog / stock | Implemented for the current catalog, inventory, reservation and movement model; post-sale causal movement semantics conflict with the baseline |
| Cart / Favorites | Implemented for current customer-owned flows |
| Storefront Content | Implemented; in-process metrics exist without proven export/alert delivery |
| Newsletter | Public subscription implemented |
| Checkout / Order | Current checkout/payment order implemented; canonical fulfillment, cancellation and completion absent/conflicting |
| Payment | Current charge attempts, provider adapters, inbox/recovery and webhooks implemented; Refund ledger absent |
| Cancellation / Return / Exchange / Refund | NOT IMPLEMENTED as the approved durable processes |
| Notification / Reporting | No corresponding application module; queues/designs do not prove consumers or projections exist |
| Messaging | Outbox/inbox primitives and local/AWS transports implemented; allocation between internal Modulith and external outbox is partly conflicting |
| Infrastructure / operations | Designed in documentation; only messaging IaC is versioned; provisioning, backup/restore, edge protection and production validation are not evidenced |
| Security | Current session/CSRF/authority controls are partial; future financial and recovery gates remain open; public Identity layered rate limiting is absent |

No Phase 8 or Phase 9 work was repeated and no application code, migration, schema, business rule, architecture or security control was changed.

## Sources

Primary/canonical sources included:

- `AGENTS.md`, `docs/README.md` and `support/README.md`;
- `support/assessments/audit/phase-9-missing-documentation-report.md`, especially **Input for Phase 10**;
- all FRs, NFRs, BRs, UCs and `docs/02-requirements/traceability-matrix.md`;
- ADR-001 through ADR-007, architecture, events, messaging, data-model and module-status documents;
- API, security, quality/testing, infrastructure and operations documentation;
- conflicts, pending decisions, risks, technical debt and the Phase 6 decision register;
- Phase 7–9 audit reports and the historical Payment validation evidence, used only with their declared historical/evidentiary status;
- all backend controllers and relevant application/domain/infrastructure code;
- all 41 SQL migrations, inspected directly because of TD-003;
- application profiles, `.env.example`, Docker Compose and `infra/aws/spacefit-messaging.yaml`;
- current test sources and the execution results generated during this phase;
- `graphify-out/graph.json` and the existing Graphify reflections.

Support material was treated as historical, reference, draft, legacy or evidence according to `support/README.md`; it was not promoted to canonical truth.

## Validation Method

The cross-validation used the following distinctions throughout:

```text
requirements / BRs / UCs / accepted ADRs = expected behavior
code / migrations / configuration / IaC = implemented or versioned behavior
tests = executable assertions
executed tests = current execution evidence
pending decisions = unresolved choices
conflicts = known divergences
support documents = evidence/reference/history according to classification
```

For each capability, the analysis followed `expected → architecture → component/API → data → implementation → test → execution evidence`. Names alone were not accepted as proof. Graphify was used first for structural navigation and then critical claims were confirmed directly in the repository. SQL was always checked directly.

Graphify vocabulary expansion used: `requirements, rules, cases, architecture, modules, migrations, tests, security, infrastructure, identity, payment, refund`. The graph contained 9,481 nodes and 26,804 links, but mixed canonical and legacy material, so every critical conclusion was source-verified.

## Requirements Validation Matrix

### Functional requirements

| ID | Expected | Implementation | Data | API | Tests | Security | Status | Evidence |
|---|---|---|---|---|---|---|---|---|
| FR-001 | Paid Order follows `IN_PREPARATION → SHIPPED → DELIVERED`, owner-controlled | Current event service changes `PENDING_PAYMENT` to `PAID`; no canonical fulfillment handlers | `orders.checkout_order` constraint permits `PENDING_PAYMENT`, `PAID`, `CANCELLED` | Only create checkout, get owned order and create payment attempt | Current checkout/payment tests pass; no canonical fulfillment tests | No tested owner transition boundary for the target flow | **CONFLICTING / NOT IMPLEMENTED** | ADR-001; BR-001/032; `V202609131310__order_payment_events.sql`; `OrderPaymentEventService` |
| FR-002 | Durable whole-order cancellation before shipping with lock, Refund and stock compensation | No Cancellation process/module | No Cancellation/Completion tables; no `ONLINE_SALE_REVERSAL` type | No cancellation endpoint | None | SEC-WO-001 open | **NOT IMPLEMENTED / RELEASE BLOCKER FOR FLOW** | ADR-001/003; CONF-002/006; source and migration search |
| FR-003 | Explicit, versioned acceptance of externally agreed delivery; no automated fee | Server computes configured `delivery-fee` and includes it in Payment/Order; no policy-version acceptance | `delivery_fee NOT NULL`; `total=subtotal+delivery_fee` | Checkout response exposes `deliveryFee`; request has no explicit agreement version | Current server-fee tests pass, proving the conflicting behavior | Server remains financial authority, but target consent/audit evidence is absent | **CONFLICTING** | ADR-005; CONF-003; `OrderCheckoutApplicationService`; order migration; frontend contract |
| FR-004 | Customer creates/observes Return with item quantities and durable states | No Return process/module | No Return/ReturnItem tables | No endpoint | None | Ownership/IDOR controls absent because flow is absent | **NOT IMPLEMENTED** | ADR-003; CONF-007 |
| FR-005 | Owner receives, inspects and resolves returned items | No inspection/resolution flow | No structured disposition or reason persistence | No endpoint | None | Privilege and mass-assignment tests absent | **NOT IMPLEMENTED** | BR-013–019; ADR-003 |
| FR-006 | Owner-approved equivalent Exchange with reservation and single fulfillment | No Exchange process/module | No Exchange tables; no `EXCHANGE_FULFILLMENT` stock type | No endpoint | None | Concurrency/idempotency controls absent | **NOT IMPLEMENTED** | BR-020–022; ADR-003; CONF-006/007 |
| FR-007 | Persist Refund obligation before external execution; durable attempts and recovery | Current Payment attempts are charge attempts, not Refund obligations | No Refund/RefundAttempt tables | No Refund endpoint | Current charge recovery tests pass but are not Refund evidence | SEC-WO-001 open; core financial blockers unmet | **NOT IMPLEMENTED / RELEASE BLOCKER** | ADR-002/007; CONF-005; RISK-FIN-001–006 |
| FR-008 | Immutable Refund allocations to causes/items | No allocation model | No RefundAllocation table/constraints | No API | None | Over-refund and client-authority controls absent | **NOT IMPLEMENTED / RELEASE BLOCKER** | BR-008/009/023/026; ADR-002 |
| FR-009 | Durable Notification for relevant post-sale outcomes | No Notification module/consumer | No notification schema/tables | No Notification API | No applicable tests | Email/provider/content controls absent | **NOT IMPLEMENTED** | module status; PEND-TECH-003/010 |
| FR-010 | Operational contact path remains available independently of automation | No new-flow operational-contact implementation found | No corresponding persisted process | No applicable endpoint | None | No abuse/PII evidence | **NOT IMPLEMENTED / NOT VALIDATED** | FR-010; direct API/source inventory |
| FR-011 | Neutral, single-use, email-code password recovery | No recovery service/model/endpoints | No recovery process/code tables | No forgot/request/validate/reset endpoints | None | SEC-IDENT-001 open; no layered rate limiting | **NOT IMPLEMENTED / RELEASE BLOCKER FOR FLOW** | ADR-006; CONF-008–010; Identity source/migration inventory |
| FR-012 | Refund summary derived from immutable Refunds | `PaymentStatus.REFUNDED` remains reserved in code/schema | No Refund ledger from which to derive projection | No projection endpoint | None | Financial authority cannot be proven | **CONFLICTING / NOT IMPLEMENTED** | BR-025; TD-001; `PaymentStatus`; payment migration |
| FR-013 | Unique immutable Cancellation/Return completion only after all effects | No completion seals or guards | No completion tables/unique constraints | No API | None | Premature completion gate untested | **NOT IMPLEMENTED / RELEASE BLOCKER** | BR-027; SEC-WO-001 |

### Non-functional requirements

| ID | Expected | Implementation | Data | API | Tests | Security | Status | Evidence |
|---|---|---|---|---|---|---|---|---|
| NFR-001 | Idempotent critical requests/events/webhooks/retries | Present for parts of Cart, checkout, charge attempts, outbox consumers and webhook request IDs; absent for future flows | Unique request/event keys exist in current schemas | Current APIs use request IDs in several flows | Current Order/Payment duplicate tests passed | Webhook timestamp freshness absent; target flows absent | **PARTIALLY ALIGNED** | messaging/payment/order migrations and executed tests |
| NFR-002 | Transactional concurrency control for critical races | Locks/optimistic versions exist in current Catalog/Payment/Order; target races not implemented | Current constraints and lock queries exist | Current flows only | Current Payment/Order concurrency-related tests passed; target race tests absent | No evidence for cancel×ship, refund×refund, recovery races | **PARTIALLY ALIGNED** | repositories/migrations; SEC evidence matrix |
| NFR-003 | Durable async work and recovery | Outbox, processed-message and Payment inbox/recovery exist; internal/external allocation drifts | `messaging.outbound_message`, `processed_message`, Payment inbox | Not directly exposed | Current messaging/payment tests passed; several module contexts error without `event_publication` | Future obligations absent; monitoring incomplete | **PARTIALLY ALIGNED / CONFLICTING** | ADR-004; CONF-011; test execution |
| NFR-004 | Auditable, immutable history without sensitive data | Identity audit and append-only stock history exist; future post-sale audit absent | Audit constraints/triggers and movement history exist | Admin audit API exists | Current audit/domain tests passed; operational redaction unvalidated | RISK-SEC-008 open | **PARTIALLY ALIGNED / NOT VALIDATED IN DEPLOYMENT** | identity/catalog migrations; risk registry |
| NFR-005 | Server-side authorization, ownership and minimization | Current customer ownership and method security broadly present; public abuse controls absent; admin security test exposed ordering issue | Ownership data exists | Current protected APIs exist; no future-flow APIs | Identity/Customer/Cart security tests passed; Catalog security test failed | RISK-SEC-002/003/006/007 remain open | **PARTIALLY ALIGNED** | security configuration; Surefire reports |
| NFR-006 | Conservative financial safety and reconciliation | Current charge path derives amount server-side and reconciles provider; Refund authority/ledger absent | Charge attempt/inbox data only | Current charge API only | Current Payment suite passed; no Refund tests | SEC-WO-001 and PEND-SEC-001 open | **NOT IMPLEMENTED FOR REFUND / RELEASE BLOCKER** | ADR-002/007; security matrix |
| NFR-007 | Observable critical work with actionable alerts/runbooks | Storefront in-process metrics and Payment DLQ alarm definition exist | No durable observability store evidenced | — | No alert-delivery or operational exercise evidence | Abuse/rate-limit monitoring absent | **PARTIALLY ALIGNED / NOT OPERATIONALLY VALIDATED** | monitoring doc; `StorefrontContentMetrics`; AWS template |
| NFR-008 | Privacy/retention aligned with approved policy | Data-minimization controls exist in parts; retention policy unresolved | No consolidated retention enforcement | — | No production evidence | PEND-DATA-001 and legal review open | **PARTIALLY ALIGNED / BLOCKED BY DECISION** | PEND-DATA-001; RISK-LEGAL-001 |
| NFR-009 | Protected, recoverable, periodically tested production backup | Architecture describes PostgreSQL/WAL/B2 and snapshots; no backup automation/provisioning evidence | No backup schema implication | — | No restore exercise evidence | Workers-after-restore rule documented only | **DESIGNED / NOT PROVISIONED / NOT VALIDATED** | ADR-007; backup-restore doc; CONF-012 |
| NFR-010 | Isolated staging with provider/secrets/test data | No concrete staging provisioning selected | — | — | No staging execution evidence | PEND-INFRA-001 | **NOT IMPLEMENTED / BLOCKED** | production architecture; PEND-INFRA-001 |
| NFR-011 | Legal gate before real purchases | No approval evidence | — | — | No validation evidence | Release gate remains open | **NOT VALIDATED / BLOCKED** | PEND-LEGAL-001/002; RISK-LEGAL-001 |
| NFR-012 | Secure, server-authoritative password recovery under concurrency | Flow absent | No persistence/counters | No endpoints | None | SEC-IDENT-001 unmet | **NOT IMPLEMENTED / RELEASE BLOCKER FOR FLOW** | ADR-006; security requirements |
| NFR-013 | Traceable tests and execution evidence for critical invariants | Test inventory is extensive, but future controls have none and current backend suite is red | Migration tests exist but some sliced contexts are stale | Endpoint tests exist for current APIs | Frontend green; backend 1 failure + 38 errors | Security evidence remains partial | **PARTIALLY ALIGNED / CURRENT RELEASE GATE FAILED** | current Phase 10 execution; security evidence matrix |

## Business Rules / Use Cases Validation

### Business rules

| Rules | Result | Evidence |
|---|---|---|
| BR-001–007 | Canonical paid-order/cancellation/stock-compensation semantics are not implemented. Current payment rejection releases reservation and marks Order `CANCELLED`, which is not the durable customer Cancellation process. | `OrderPaymentEventService`; order migration; absence of Cancellation and `ONLINE_SALE_REVERSAL` |
| BR-008–012 | Refund commitment, eligible-balance and conservative unknown-result rules are not implemented for Refund. Current charge recovery is useful but is not equivalent. | no Refund model/migration/API; Payment recovery tests |
| BR-013–019 | Return quantity commitment, inspection, disposition, seven-day calculation and causal restock are absent. The admin stock endpoint can currently submit `RETURN` with a supplied reference, so the backend does not enforce linkage to an approved physical Return process. | `AdminStockController.record`; `InventoryApplicationService.record`; `StockMovementType.RETURN` |
| BR-020–023 | Exchange acceptance/economic equivalence/fulfillment and item-derived Refund values are absent. | source/migration/API inventory |
| BR-024/026–028 | External delivery agreement, one Refund per Return, Completion seals and chargeback ambiguity handling are absent/conflicting. | order schema/API; no target models |
| BR-025 | Violated by the retained `REFUNDED` Payment state and absent derived Refund projection. | TD-001; payment enum/migration |
| BR-029–031 | Password-recovery neutrality, one-time code and sanitized audit cannot be enforced because the flow does not exist. | Identity controllers/models/migrations |
| BR-032 | Canonical exclusion of pickup code is documented, but the current Order still does not implement the replacement delivery lifecycle. | ADR-001; CONF-001; order implementation |

Current business rules are generally server-side for implemented Cart, Customer ownership, catalog pricing, checkout amount derivation and Payment processing. Frontend values are not accepted as authoritative Payment amounts. That partial strength does not prove the absent post-sale rules.

### Use cases

| UC | Result | Key missing or conflicting evidence |
|---|---|---|
| UC-001 — fulfill paid Order | **NOT IMPLEMENTED** | no canonical states, owner transition API or tests |
| UC-002 — accept external delivery | **CONFLICTING** | persisted fee and no versioned external-agreement acceptance |
| UC-003 — cancel before shipping | **NOT IMPLEMENTED** | no process, lock, Refund or compensation |
| UC-004 — request/track Return | **NOT IMPLEMENTED** | no model/API/ownership tests |
| UC-005 — inspect/resolve Return | **NOT IMPLEMENTED** | no owner workflow or structured disposition |
| UC-006 — authorize/fulfill Exchange | **NOT IMPLEMENTED** | no process/reservation/fulfillment movement |
| UC-007 — create/execute/reconcile Refund | **NOT IMPLEMENTED / BLOCKED** | no obligation ledger/attempt/allocation; SEC-WO-001 open |
| UC-008 — notify/contact | **NOT IMPLEMENTED for new flows** | no Notification module/provider |
| UC-009 — recover password | **NOT IMPLEMENTED / BLOCKED** | no endpoints/process/code/e-mail/rate limits; SEC-IDENT-001 open |
| UC-010 — complete post-sale process | **NOT IMPLEMENTED / BLOCKED** | no Completion seals or invariant checks |

## Architecture Validation

All seven ADRs are marked `Aceito`; acceptance defines the expected target, not current implementation.

| ADR | Cross-validation result |
|---|---|
| ADR-001 | **NOT IMPLEMENTED / CONFLICTING** — current Order is a checkout/payment snapshot, not the canonical fulfillment and separate post-sale process model. |
| ADR-002 | **NOT IMPLEMENTED** — no Refund obligation ledger, attempts or allocations; `PaymentStatus.REFUNDED` remains as legacy/reserved drift. |
| ADR-003 | **NOT IMPLEMENTED / CONFLICTING** — no Return/Exchange processes and missing causal stock movement types; generic admin `RETURN` remains available. |
| ADR-004 | **PARTIALLY ALIGNED / DRIFT** — Payment→Order uses Spring Modulith; external events use outbox/SNS. Identity↔Customer registration is nevertheless coordinated through `BusinessMessagePublisher`/outbox even in the modular monolith, confirming that CONF-011 needs publication-by-publication resolution. |
| ADR-005 | **CONFLICTING** — implementation persists and charges `delivery_fee`. |
| ADR-006 | **NOT IMPLEMENTED** — password recovery absent. |
| ADR-007 | **PARTIAL / NOT RELEASE-VALIDATED** — current Payment has recovery/reconciliation primitives and runbooks exist, but future financial flows, backup/restore, staging, alert delivery and release evidence are absent. |

`ArchitectureVerificationTest` passed in the current execution, providing evidence for the package/module rules it actually asserts. It does not assert semantic compliance with the seven ADRs.

## API Validation

The canonical implemented-endpoint inventory in `docs/04-api/api.md` is broadly aligned with the controllers at method/path level for current Auth, Customer, Catalog, Cart, Favorites, Storefront Content, Newsletter, Checkout, Order/Payment and admin APIs.

Explicit outcomes:

- **DOCUMENTED BUT NOT IMPLEMENTED:** all planned Cancellation, Return, Exchange, Refund, Completion and password-recovery contracts are correctly labeled planned/pending rather than falsely documented as live.
- **IMPLEMENTED BUT NOT DOCUMENTED:** no material current controller family was found outside the documented inventory; the document intentionally summarizes large admin families instead of enumerating every method.
- **CONTRACT MISMATCH:** the delivery-fee checkout contract is documented as current but explicitly conflicts with FR-003/ADR-005; error envelopes remain inconsistent under TD-002.
- **SECURITY MISMATCH:** `CatalogEndpointSecurityTest.customerCannotCreateProducts` expected `403` but observed `400`, showing request validation can occur before the specific admin authority denial in that test setup.
- **ABSENT CONTRACTS:** no API exists for canonical fulfillment transitions, Cancellation, Return, Exchange, Refund or password recovery.

Current customer ownership is derived server-side for Customer, Cart, Favorites and Order retrieval/payment attempts. No claim is made for ownership in absent future APIs.

## Data Validation

Flyway contains **41 SQL files**: cart 2, catalog 10, customer 2, favorites 1, identity 13, messaging 2, newsletter 1, order 2, payment 6, sales 1 and storefront-content 1.

The full test context validated and applied all 41 migrations on PostgreSQL 18 Testcontainers. Direct SQL inspection found:

- normalized and uniquely indexed Identity e-mail; server session and audit tables;
- current Catalog stock/reservation/movement constraints;
- messaging outbox and `(consumer_name,event_id)` processed-message primary key;
- current Order checkout tables and global Spring Modulith `event_publication` table;
- Payment, charge attempts, encrypted attempt instructions, Pix instructions and webhook inbox/recovery;
- no Cancellation, Return, Exchange, Refund, Completion, Notification or Reporting tables.

`docs/03-architecture/data-model.md` is explicitly `NEEDS REVIEW` for descriptive catalog entries and materially differs from Flyway:

- it lists `reporting`, `notification` and `shared` schemas that migrations do not create;
- its Flyway-location list omits current favorites/messaging/newsletter and includes nonexistent foundation/reporting/notification locations;
- it describes `orders.customer_order`, `order_item`, delivery snapshot, ticket and pickup-code tables while Flyway has `checkout_order`/`checkout_order_item` and no such target tables;
- it describes `provider_instruction`, while the implementation uses `attempt_instruction`, plus additional Pix/webhook/recovery structures.

These discrepancies are documentary drift, not authority over the schema. Migrations were not edited.

## Security Validation

| Area | Specified | Implemented/configured | Tested/executed | Release validated |
|---|---|---|---|---|
| Session, CSRF, password hashing, generic login failure | Yes | Server-side JDBC session, CSRF, BCrypt and deny-by-default exist | Relevant Identity tests passed | No deployment evidence |
| Current customer ownership | Yes | Present in current Customer/Cart/Favorites/Order flows | Several endpoint/integration tests passed | Not validated in production |
| Admin privilege boundaries | Yes | Method authorities broadly present | One Catalog security assertion failed (`400` vs `403`) | No |
| Role change revokes active authority | Required by risk response | Capability exists, but `replaceRoles` does not invalidate sessions | No end-to-end revocation test | No; RISK-SEC-002 persists |
| Public Identity abuse protection | Explicit Phase 10 owner decision | No edge IP limiter and no application identity limiter | No limiter tests | No |
| Password recovery controls | FR-011/NFR-012/SEC-IDENT-001 | Flow absent | No tests | No; gate open |
| Current Payment webhook authenticity | Required | HMAC, body/query consistency, inbox and provider lookup exist | Webhook and reconciliation tests passed | Public provider/staging validation absent |
| Webhook replay freshness | Required risk area | Timestamp is signed and stored but no age/window check exists; exact `request_id` duplicates are suppressed | No stale-timestamp test | No |
| Refund financial controls | SEC-WO-001 | Not implemented | No Refund tests | No; release blocker |

`SEC-WO-001` and `SEC-IDENT-001` remain open. Documentation, current charge tests or this audit do not close them.

### Identity Abuse Protection

The decided initial MVP strategy is:

```text
edge/reverse proxy rate limit by IP
+
application rate limit by normalized identity
```

No CAPTCHA/Turnstile requirement was inferred. Its absence is **not** a finding.

#### Control-state matrix

| Protection | Required | Specified | Implemented | Configured | Provisioned | Tested | Validated |
|---|---|---|---|---|---|---|---|
| Edge/proxy IP rate limit | Yes | Owner decision; production architecture contains a design | No repository implementation | No versioned proxy/WAF/CDN rule | No evidence | No | No |
| Identity-based rate limit | Yes | Owner decision; SEC-IDENT requires distributed limiting for recovery | No limiter/counter/window | No properties or shared store | No evidence | No | No |
| Login account lockout | Complementary only | Yes | DB-backed failed-attempt counter and `locked_until` | Defaults exist | Application-level when deployed | Unit tests passed | Not an IP/identity rate limiter and not production-validated |
| Normalized e-mail uniqueness | Complementary only | Yes | `NormalizedEmail`, pre-check and unique `lower(email)` index | Yes | Database behavior when deployed | Unit test passed; DB migration slice errored in global run | Does not replace rate limiting |
| Abuse monitoring | Yes | Operations/monitoring expected | No limiter metrics/alerts; login service emits no dedicated abuse metric | No | No | No | No |

#### Endpoint exposure

Public Identity endpoints are `GET /auth/csrf`, `POST /auth/register`, `GET /auth/registrations/{userId}`, `POST /auth/login` and `GET /auth/session`; logout is authenticated. No forgot-password, recovery-code request/validation or reset endpoint exists.

None of the public endpoints is protected by a confirmed rate limiter. Registration and login are protected by validation/CSRF semantics applicable to browser clients, but those are not abuse-volume controls.

#### Registration abuse answers

1. **Edge/proxy IP limit:** absent.
2. **Designed/configured/provisioned:** Cloudflare/reverse-proxy limiting appears only in the production design; it is neither versioned as deployable configuration nor proven provisioned.
3. **Identity limit:** absent.
4. **Protected endpoints:** none by rate limiting.
5. **Identifier normalization:** e-mail is trimmed/lowercased with `Locale.ROOT` through `NormalizedEmail`.
6. **Concurrency safety:** database uniqueness prevents two persisted users with the same normalized e-mail, but the check-then-hash-then-insert path can perform duplicated expensive work and no limiter serializes attempts.
7. **Multiple instances:** uniqueness and login counters use PostgreSQL, but no distributed rate-limit algorithm/state exists.
8. **Shared rate-limit storage:** absent.
9. **Observability:** no registration/login abuse counter, limiter rejection metric or alert was found.
10. **Tests:** normalization, registration and account lockout tests exist; limiter/adversarial abuse tests do not.
11. **Execution evidence:** those current unit/security tests passed; no rate-limit evidence exists.
12. **Mass registration today:** yes, an attacker can submit many distinct valid e-mails, causing BCrypt work, user/customer persistence and outbox/customer-registration processing.
13. **Distributed focus on one identity:** yes, multiple IPs bypass any origin limit. For an existing account, registration returns early; concurrent first registration can still cause repeated hashing/race work. Login attempts share the DB account counter but can deliberately lock the victim.
14. **Excessive e-mail:** current registration sends no e-mail and password recovery is absent, so no current provider e-mail amplification was found. A future provider would be exposed if connected without the decided limiter.
15. **Complementary DB constraints:** normalized e-mail check, unique lower-case index, nonnegative failed-attempt check and optimistic version exist.
16. **Impact:** development remains usable; staging cannot validate the control because PEND-INFRA-001 and the limiters are absent; production exposure of public Identity endpoints is blocked by the missing decided layered protection.

#### Account enumeration and login abuse

Login uses generic `InvalidCredentialsException` for unknown, inactive, locked and bad-password cases. Registration explicitly maps an existing normalized e-mail to `409 EMAIL_ALREADY_REGISTERED`, so registration currently reveals whether an e-mail is registered. Account lockout is DB-backed and works across instances, but it can be weaponized for targeted denial of service and does not limit traffic from one IP or many IPs. RISK-SEC-003 therefore remains open and now also traces to the explicit public-endpoint layered-protection decision.

No thresholds were selected or endorsed. Numeric suggestions in the production architecture are not treated as approved controls.

## Financial Flow Validation

```text
Current implemented path:
Checkout → Order(PENDING_PAYMENT) → Payment charge attempt
         → APPROVED → reservation consumed → Order(PAID)
         → REJECTED → reservation released → Order(CANCELLED)

Approved target extension:
Order fulfillment → Cancellation / Return / Exchange
                  → Refund obligation/attempt/allocation
                  → causal stock compensation → Notification → Completion
```

Current strengths confirmed by code and passing tests:

- catalog price, stock reservation, total and Payment amount are derived server-side;
- Order and Payment ownership checks use the session customer;
- checkout request/fingerprint and payment-attempt request IDs provide current-flow idempotency;
- Payment uses pessimistic/optimistic controls and unique active-attempt/provider-reference constraints;
- invalid HMAC or body mismatch does not enter the webhook inbox;
- exact webhook request IDs are deduplicated and reconciliation queries the provider rather than trusting webhook status;
- current Payment/Order integration, recovery and webhook tests passed in this execution.

Unmet target invariants:

- no Refund balance exists, so “refund never exceeds eligible amount” cannot be enforced;
- no cancel×ship, cancel×cancel, refund×refund, refund×webhook or Return/Exchange concurrency controls exist;
- no causal `ONLINE_SALE_REVERSAL` or `EXCHANGE_FULFILLMENT` movement exists;
- generic admin `RETURN` is not bound to an approved received/sellable ReturnItem;
- no durable obligation, completion seal or reconciliation for Refund exists;
- webhook freshness/replay window is absent even though exact request-ID dedupe exists;
- the current `CANCELLED` after rejected charge must not be mistaken for the approved Cancellation aggregate/process.

The frontend is not current Payment amount authority, but that fact does not validate future Refund authority.

## Messaging Validation

Implemented evidence:

- Spring Modulith events for Payment→Order and other internal reactions;
- `messaging.outbound_message` transactional outbox;
- `messaging.processed_message` duplicate suppression;
- local and AWS transport implementations;
- Payment webhook inbox with claim/retry fields;
- SNS/SQS CloudFormation for Customer/Identity registration, Reporting, Notification and Payment-processing queues/DLQs.

Divergences and gaps:

- Identity→Customer and Customer→Identity registration use `BusinessMessagePublisher`/outbox/SQS-style coordination even though both modules are in the same modular monolith; this confirms semantic drift against ADR-004 rather than proving double-delivery of the same publication;
- the Reporting and Notification queues do not prove corresponding application consumers/modules exist;
- no deployment evidence confirms the AWS stack is provisioned;
- no end-to-end DLQ notification/redrive evidence exists;
- future Cancellation/Return/Refund/Completion events and idempotent consumers are documented but not implemented;
- module integration tests that load Modulith without the Order migration error because `event_publication` is missing.

CONF-011 and PEND-TECH-010 remain open; no publication was reassigned in this phase.

## Configuration Validation

| Area | Documented | Repository state | Classification |
|---|---|---|---|
| Flyway/JPA | Flyway owns schema; `ddl-auto=validate` | Configured; 41 migrations validated in full context | **ALIGNED**, with stale sliced tests |
| Session/cookie/CORS | Server session, secure cookie and explicit origins | Implemented; local profile relaxes Secure | **PARTIAL / DEPLOYMENT VALIDATION** |
| Payment provider | Fake is safe default; Mercado Pago requires complete config and availability marker | Current resolver behavior and tests align | **ALIGNED FOR CURRENT CODE / NOT PROVIDER-VALIDATED** |
| Messaging | local default; AWS profile requires topic/queue configuration | Implemented config exists; provisioning unknown | **CONFIGURED / NOT PROVISIONED** |
| Rate limiting | Layered edge + identity required | No dependency, property, store or middleware found | **DOCUMENTED/DECIDED CONTROL NOT PRESENT** |
| Reverse proxy/edge | Cloudflare + reverse proxy in design | No Caddy/Nginx/WAF/CDN config in repository | **DESIGNED ONLY** |
| Backup | PostgreSQL/WAL/B2 design | No commands, jobs or IaC found | **DESIGNED ONLY** |
| Numeric rate thresholds | Should depend on threat model/measurement/decision | Production architecture contains concrete examples (`100/10s`, `10/s`, `5/15 min`, `3/15 min`) while PEND-TECH-001/PEND-OPS-001 remain open | **CONFLICTING DOCUMENTATION; NOT APPROVED CONFIG** |

No secret values were included in this report.

## Infrastructure Validation

The approved production architecture document explicitly describes a target that is not yet provisioned. Repository evidence contains:

- Docker Compose for PostgreSQL and LocalStack S3 in local development;
- one AWS CloudFormation template for SNS/SQS queues, DLQs, subscriptions, policies and a Payment DLQ CloudWatch alarm;
- an optional alarm-notification topic ARN, meaning an alarm can exist without notification action;
- no versioned production VPS, database backup, B2, Cloudflare, reverse proxy, TLS, WAF, CDN, staging or host-monitoring provisioning.

Accordingly:

| State | Result |
|---|---|
| Designed | Yes |
| Versioned as IaC | Messaging subset only |
| Configured | Application profiles and template inputs exist; environment values unknown |
| Provisioned | Not evidenced |
| Tested | Local/Testcontainers and unit-level pieces only |
| Validated / production ready | No |

PEND-INFRA-001 continues to block a concrete staging environment. No AWS, proxy, WAF or CDN resource was declared existent merely because it appears in design documentation.

## Operations Validation

Runbook, monitoring and backup/restore documents correctly distinguish design from execution. Operational evidence remains limited:

- Storefront Content records four in-process metric families through Micrometer; fallback `SimpleMeterRegistry` proves neither export nor persistence.
- No Spring Boot Actuator/exporter/scraping configuration was found.
- The Payment DLQ alarm is versioned, but stack provisioning, alarm notification and redrive have not been validated.
- No monitoring exists for registration/login limiter decisions because no limiter exists.
- No backup job, WAL archive automation, off-host copy evidence or restore exercise exists.
- No real-provider rollout, staging exercise, incident exercise or reconciliation operation was performed in this phase.

### CONF-012 determination

RPO/RTO appear as “initial engineering targets” in `docs/07-infrastructure/production-architecture.md` (`RPO` up to 15 minutes and `RTO` up to 2 hours, with another RPO reference later in the document). `docs/09-management/pending-decisions.md` keeps technology, RPO, RTO and retention unresolved under PEND-OPS-002. `docs/08-operations/backup-restore.md` explicitly classifies the numeric values as non-binding until owner confirmation.

The correct classification remains **CONFLICTING / NEEDS REVIEW**, not DECIDED, CONFIGURED or VALIDATED. No new values were chosen.

## Test Validation

### Current execution

| Suite | Result | Meaning |
|---|---|---|
| Frontend `corepack pnpm test` | 22 files, 70 tests passed | Current frontend unit/contract assertions passed |
| Backend Maven full suite | 553 tests; 514 passed; 1 failure; 38 errors; 0 skipped; build failed | Current backend release gate is not green |
| Architecture | 1 test passed | Asserted module/architecture rules pass |
| Full Flyway context | 41 migrations validated/applied | Migrations are executable together in that test context |

Backend non-passing evidence falls into three groups:

1. **One assertion failure:** Catalog customer create-product security test expected `403` and received `400`.
2. **Sliced JPA migration contexts:** Cart/Catalog/Customer/Identity database tests enable only selected migration locations while global JPA mappings require `payment.payment`; these contexts fail at startup and then cascade through test methods.
3. **Modulith registry contexts:** several module integration tests omit the Order migration that creates `event_publication`; registry startup queries the missing table and fails.

Relevant current tests that did pass include Identity security/authentication units, Order checkout/payment integration, Payment migrations/repository/recovery/queue/webhook reconciliation, and the end-to-end Fake payment flow. Those results are execution evidence only for the tested current behaviors. They do not cover future Cancellation, Return, Exchange, Refund, Completion, password recovery, edge limiting or identity limiting.

No test was changed or suppressed to make the build pass.

## Conflict Review

| Conflict | Phase 10 result |
|---|---|
| CONF-001 | **Persists** — canonical fulfillment absent; current `PAID` model and legacy pickup material remain distinct. |
| CONF-002 | **Persists** — Cancellation process absent. |
| CONF-003 | **Persists and directly confirmed** — `delivery_fee` in SQL/service/API/frontend/tests. |
| CONF-004 | **Persists and directly confirmed** — `REFUNDED` in enum and SQL constraint. |
| CONF-005 | **Persists and directly confirmed** — no Refund ledger/attempt/allocation/completion. |
| CONF-006 | **Persists and directly confirmed** — missing causal movement types; admin `RETURN` remains generic. |
| CONF-007 | **Persists** — Return/Exchange absent. |
| CONF-008 | **Persists as implementation gap** — canonical requirement exists, legacy scope remains historical, implementation absent. |
| CONF-009 | **Capability confirmed, integration still pending** — session invalidation port exists but no reset flow/policy. |
| CONF-010 | **Persists** — no recovery neutrality/limits/storage; current login controls are not substitutes. |
| CONF-011 | **Persists; stronger evidence of drift** — registration uses outbox between internal modules while other internal flows use Modulith. No proof of same-publication double delivery was found. |
| CONF-012 | **Persists** — numeric RPO/RTO in production design conflict with PEND-OPS-002. |

No conflict was closed merely because documentation was reorganized.

## Pending Decision Impact

| Pending decisions | Impact classification |
|---|---|
| PEND-TECH-001–003 | Block definitive password-recovery design/production readiness; do not block documenting or implementing already-decided neutral/server-side foundations. The explicit edge+identity strategy does not decide thresholds. |
| PEND-TECH-004–006 | Block final Refund states/provider contract/idempotency/recovery details and production release; SEC-WO-001 remains the gate. |
| PEND-TECH-007 | Blocks definitive Return state/API vocabulary and resolution catalog. |
| PEND-TECH-008/009 | Block definitive Completion checks and global multi-aggregate lock ordering. |
| PEND-TECH-010 | Blocks final publication-by-publication messaging allocation; does not erase current drift. |
| PEND-OPS-001 | Blocks approved alert/rate thresholds and operational validation, not the finding that controls are absent. |
| PEND-OPS-002 | Blocks definitive backup technology details, RPO/RTO and retention; blocks production continuity validation. |
| PEND-DATA-001 | Blocks definitive retention/disposal policy. |
| PEND-LEGAL-001/002 | Block real-purchase release. |
| PEND-INFRA-001 | Blocks concrete staging and provider/deployment validation. |
| PEND-SEC-001 | Blocks production release of Refund-capable flows; does not block documentation/development/staging. |

No pending parameter was silently resolved.

## Risk Review

| Risk group | Result |
|---|---|
| RISK-FIN-001–006 | **OPEN / RELEASE BLOCKER** — future Refund controls remain absent. Current charge controls are partial evidence only. |
| RISK-OPS-001 | **OPEN** — current metrics and one DLQ alarm definition do not provide complete backlog/worker/outbox/inbox/abuse detection. |
| RISK-DATA-001 | **OPEN** — restore workflow is documented but not exercised/provisioned. |
| RISK-SEC-001 | **OPEN / FLOW RELEASE GATE** — password recovery and its threat model/tests are absent. |
| RISK-SEC-002 | **CONFIRMED / OPEN** — role replacement still does not revoke active session authorities. |
| RISK-SEC-003 | **CONFIRMED / EXPANDED TRACEABILITY** — no IP limiter; DB account lockout can be weaponized; registration also lacks abuse limiting. |
| RISK-SEC-004–008 | **OPEN** — no new evidence justifies closure; Catalog endpoint security failure strengthens the need behind RISK-SEC-007. |
| RISK-ARCH-001 | **OPEN** — publication allocation remains unresolved; no direct same-publication double-delivery proof found. |
| RISK-LEGAL-001 | **OPEN / RELEASE GATE** — no legal approval evidence. |

The public Identity rate-limit gap is traced to RISK-SEC-003 and SEC-IDENT-001 rather than creating a duplicate risk register entry.

## Technical Debt Review

| TD | Result |
|---|---|
| TD-001 | **Persists** — `PaymentStatus.REFUNDED` and SQL constraint remain. |
| TD-002 | **Persists** — module-specific error envelopes remain inconsistent. |
| TD-003 | **Persists** — Graphify lacks semantic coverage for all 41 SQL files because `tree_sitter_sql` is unavailable; direct Flyway inspection was required. |

Missing features, failed tests, risks and conflicts were not reclassified as technical debt.

## New Findings

Findings below are ordered by release/technical impact. “Recommended next step” is planning guidance, not implementation authorization.

### RELEASE BLOCKER

#### F10-SEC-001 — Layered public Identity abuse protection is absent

- **Category:** Security / Identity / infrastructure
- **Expected state:** IP limit at edge/proxy plus limit by normalized identity in the application.
- **Observed state:** no edge rule/config/provisioning; no identity limiter/state/window/shared store; no tests or observability.
- **Evidence:** `IdentitySecurityConfiguration`, Auth controllers/services, application properties, Compose, AWS IaC and repository-wide control search.
- **Classification:** REQUIRED / NOT IMPLEMENTED / NOT TESTED / NOT VALIDATED.
- **Related:** owner Phase 10 decision; NFR-005/012/013; SEC-IDENT-001; RISK-SEC-003; PEND-TECH-001; PEND-OPS-001.
- **Recommended next step:** capture the decision in canonical security traceability, design storage/concurrency/metrics without inventing thresholds, then implement and adversarially test in later phases.
- **Release impact:** blocks production exposure of the public Identity MVP endpoints under the decided posture.

#### F10-TEST-001 — Backend release test gate is red

- **Category:** Quality / release evidence
- **Expected state:** required tests execute and pass with traceable results.
- **Observed state:** 553 executed; 1 failure and 38 errors.
- **Evidence:** current Maven/Surefire execution and reports.
- **Classification:** TEST IMPLEMENTED / TEST EXECUTED / TEST FAILED.
- **Related:** NFR-013; RISK-SEC-007.
- **Recommended next step:** in implementation planning, separate/fix sliced migration/Modulith test bootstraps and investigate the security-status mismatch without weakening assertions.
- **Release impact:** blocks a green backend release gate.

#### F10-FIN-001 — Approved post-sale financial chain remains absent

- **Category:** Financial integrity
- **Expected state:** durable Cancellation/Return/Exchange/Refund/Completion with locks, idempotency, reconciliation and causal stock effects.
- **Observed state:** current charge flow only; no target processes or ledger.
- **Evidence:** source/API/migration inventory and requirements matrix.
- **Classification:** NOT IMPLEMENTED.
- **Related:** FR-002/004–010/012/013; NFR-001–007/013; ADR-001–004/007; SEC-WO-001; RISK-FIN-001–006.
- **Recommended next step:** preserve as implementation epics/tasks after pending technical/provider decisions; complete SEC-WO-001 before production release.
- **Release impact:** blocks release of Refund-capable post-sale flows, not documentation or isolated development.

### HIGH

#### F10-SEC-002 — Registration permits enumeration and unbounded mass-account work

- **Category:** Security / abuse
- **Expected state:** neutral observable behavior where required and layered abuse controls.
- **Observed state:** duplicate e-mail returns `409 EMAIL_ALREADY_REGISTERED`; distinct e-mails trigger BCrypt, DB writes and durable customer-registration messages without rate limits.
- **Evidence:** `RegisterCustomerAccount`, Auth exception handler, Identity migration/outbox path.
- **Classification:** IMPLEMENTED BEHAVIOR / SECURITY GAP.
- **Related:** NFR-005/013; RISK-SEC-003; F10-SEC-001.
- **Recommended next step:** include registration in the layered limiter/threat model and decide whether public duplicate semantics must become neutral; preserve unique constraints as complementary controls.
- **Release impact:** high for public production registration; current flow does not send e-mail, so present impact is CPU/data/messaging rather than provider mail cost.

#### F10-SEC-003 — Catalog admin security test observes validation before authority denial

- **Category:** Authorization / test evidence
- **Expected state:** customer access to admin product creation is denied as `403` before business request processing.
- **Observed state:** test received `400`.
- **Evidence:** `CatalogEndpointSecurityTest.customerCannotCreateProducts`; current Surefire report.
- **Classification:** CONFLICTING / TEST FAILED; no unauthorized state mutation was demonstrated.
- **Related:** NFR-005/013; RISK-SEC-007.
- **Recommended next step:** determine filter/method-validation ordering and enforce/test the intended privilege boundary in an implementation phase.
- **Release impact:** blocks current security-test gate and requires review before production release.

#### F10-MSG-001 — Internal registration is allocated to the durable outbox transport boundary

- **Category:** Architecture / messaging
- **Expected state:** internal reactions use Modulith registry; external transport uses outbox; one mechanism per publication.
- **Observed state:** Identity↔Customer registration uses `BusinessMessagePublisher`/outbox despite both modules being internal; other internal flows use Modulith.
- **Evidence:** `RegisterCustomerAccount`, Customer registration handlers/publishers, `messaging.md`, ADR-004.
- **Classification:** ARCHITECTURE DRIFT / PARTIALLY ALIGNED.
- **Related:** ADR-004; CONF-011; PEND-TECH-010; RISK-ARCH-001.
- **Recommended next step:** create the publication/consumer/delivery matrix and decide the intended boundary without introducing dual delivery.
- **Release impact:** high for reliability/duplication semantics; not proof of an already duplicated effect.

#### F10-OPS-001 — Production continuity and operational alerting are unvalidated

- **Category:** Infrastructure / operations
- **Expected state:** protected backup, tested restore, actionable monitoring and known notification paths.
- **Observed state:** designs/runbooks exist; no backup automation, restore exercise, deployed metrics pipeline or confirmed alarm notification.
- **Evidence:** production architecture, backup/monitoring/runbook docs, repository IaC/config search.
- **Classification:** DESIGNED / NOT PROVISIONED / NOT VALIDATED.
- **Related:** NFR-007/009/010/013; ADR-007; RISK-OPS-001; RISK-DATA-001; PEND-OPS-001/002; PEND-INFRA-001.
- **Recommended next step:** resolve pending operational decisions, provision an isolated environment and preserve drill/notification evidence.
- **Release impact:** blocks production-readiness claims.

### MEDIUM

#### F10-WEBHOOK-001 — Signed webhook timestamp has no freshness policy

- **Category:** Security / replay
- **Expected state:** authenticity and replay controls appropriate to the provider contract.
- **Observed state:** timestamp format/HMAC are checked and exact request IDs dedupe, but old timestamps are accepted and no stale-signature test exists.
- **Evidence:** `MercadoPagoOrderSignatureVerifier`, `MercadoPagoOrderWebhookControllerTest`, `JdbcOrderWebhookInbox`.
- **Classification:** PARTIALLY IMPLEMENTED / NOT FULLY TESTED.
- **Related:** NFR-001/005/006/013; RISK-FIN-005; ADR-007.
- **Recommended next step:** confirm official provider semantics, then define/test freshness and retention without inventing a window.
- **Release impact:** current authoritative lookup/idempotency reduce effect risk, but public-provider readiness remains unvalidated.

#### F10-DATA-001 — Descriptive data model materially trails Flyway

- **Category:** Documentation / data
- **Expected state:** descriptive catalog references Flyway accurately or clearly scopes target-only structures.
- **Observed state:** stale schemas, migration locations, Order table names and Payment instruction table names.
- **Evidence:** `data-model.md` versus all migration directories/files.
- **Classification:** DOCUMENTATION DRIFT / NEEDS REVIEW.
- **Related:** TD-003; module status; CONF-001/003–005.
- **Recommended next step:** reconcile the descriptive catalog in a documentation phase while preserving Flyway as structural authority.
- **Release impact:** no direct runtime effect; significant engineer/operator misunderstanding risk.

#### F10-DOC-001 — Numeric rate-limit examples conflict with still-pending parameters

- **Category:** Documentation / security operations
- **Expected state:** thresholds derive from threat model, measurement or explicit decision.
- **Observed state:** production architecture states concrete request limits while PEND-TECH-001 and PEND-OPS-001 remain open and the Phase 10 instruction forbids inventing values.
- **Evidence:** production architecture rate-limiting table; pending decisions; monitoring/security requirements.
- **Classification:** CONFLICTING.
- **Related:** F10-SEC-001; PEND-TECH-001; PEND-OPS-001.
- **Recommended next step:** mark examples unapproved or reconcile them after owner/technical decision.
- **Release impact:** can cause unsafe or inconsistent deployment configuration if copied as accepted policy.

### INFORMATIONAL

#### F10-GRAPH-001 — Graph structure is useful but incomplete for SQL and mixes document classes

- **Category:** Tooling/evidence
- **Observed state:** graph navigation found relevant module/test/document nodes, but SQL semantic coverage is absent and canonical/legacy documents both appear.
- **Evidence:** Graphify graph/reflections and direct repository comparison.
- **Classification:** KNOWN LIMITATION.
- **Related:** TD-003.
- **Recommended next step:** repair Graphify runtime/parser and rebuild/validate SQL coverage later.
- **Release impact:** none by itself; requires direct-source verification during audits.

## Release Blockers

1. Backend test gate is red: F10-TEST-001.
2. Public Identity layered rate limiting is absent under the explicit MVP security decision: F10-SEC-001.
3. Password recovery is absent and SEC-IDENT-001 is unsatisfied.
4. Cancellation/Return/Exchange/Refund/Completion are absent; SEC-WO-001/PEND-SEC-001 remain open for Refund-capable production flows.
5. Staging is unresolved/unprovisioned (PEND-INFRA-001), so provider/deployment validation cannot be completed.
6. Backup/restore and operational alert delivery are not provisioned or exercised.
7. Legal gates PEND-LEGAL-001/002 remain open for real purchases.
8. The Catalog authorization test failure requires resolution before claiming the current admin boundary test gate is green.

These blockers have different scopes. They do not block continued documentation or isolated implementation work; they do block the respective production/release claims stated above.

## Documentation Corrections

No canonical file was edited in Phase 10. The cross-validation found objective drift, but correcting it would require deciding how target-state versus current-state catalogs and unapproved numeric examples should be represented. Those differences were recorded instead of silently rewriting Phase 8/9 documentation.

The only file added by this phase is this report.

## Validation Commands

Representative commands actually executed:

| Command | Result |
|---|---|
| `git status --short --branch` | Pre-existing broad Phase 8/9/owner changes identified and preserved. |
| `graphify reflect --if-stale` | Could not start because the installed Graphify launcher points to an unavailable Python executable; existing graph/reflections were used. |
| PowerShell traversal of `graphify-out/graph.json` with expanded terms | 9,481 nodes / 26,804 links; scoped structural matches obtained. |
| `rg`/`Get-Content` targeted source, docs, migrations, configuration, IaC and tests | Direct evidence collected; 41 SQL files counted and inspected where relevant. |
| `.\mvnw.cmd test` in sandbox | Wrapper could not start in the restricted environment. |
| Full Maven `test` via installed Maven outside the sandbox | **BUILD FAILURE** after 553 tests: 1 failure, 38 errors, 0 skipped. |
| `corepack pnpm test` in sandbox | esbuild could not traverse/load config due sandbox access. |
| `corepack pnpm test` outside the sandbox | **PASS**: 22 files, 70 tests. |
| `git diff --check` | Exit `0`; only pre-existing LF→CRLF working-copy warnings were emitted for four tracked files. |

No destructive/security attack, provider call, load test, production operation or real financial transaction was executed.

## Limitations

- **TD-003:** Graphify semantic SQL coverage remains limited for all 41 migrations because `tree_sitter_sql` is unavailable. Absence from the graph was never treated as absence from the database.
- The Graphify CLI launcher was broken in this environment; the existing graph/reflections were queried directly and all critical claims were source-verified.
- No staging or production environment was available; provisioned resources, DNS/TLS, edge controls, secrets, backups, alarm delivery and real provider behavior were not validated.
- Testcontainers provided local PostgreSQL execution evidence, not production database validation.
- Historical Payment evidence remains historical; current test results do not close future Refund or release gates.
- No destructive race/load/abuse exercise was performed.
- Numeric rate-limit, retention, RPO/RTO and provider-policy values remain pending and were not invented.

## Git Diff Summary

At Phase 10 start, the working tree already contained extensive tracked/untracked owner and Phase 8/9 documentation, Graphify and infrastructure changes. They were preserved.

Final `git diff --check` exited `0`. Review of `git diff --stat`, `git diff --name-status` and `git status` confirmed the broad pre-existing reorganization and Graphify changes; none was reverted or rewritten by Phase 10. Because the new report is untracked, ordinary `git diff` does not display its contents, while `git status` includes it through the existing untracked `support/` tree.

Phase 10 intentionally adds only:

- `support/assessments/audit/phase-10-cross-validation-report.md`

Test execution generated/updated ignored build output under `target/`; no application source or generated Graphify artifact was manually edited. The final diff checks are recorded after writing this report.

## Input for Phase 11

Phase 11 — Final Audit should review, without re-performing implementation:

1. completeness and evidence quality of all 26 FR/NFR classifications in this report;
2. scope correctness of the release blockers, especially whole-product versus flow-specific gates;
3. F10-SEC-001/002 and canonical consolidation of the decided IP+identity rate-limit strategy without thresholds;
4. backend test-gate failure groups and whether later implementation evidence resolves them;
5. Catalog authorization-status mismatch and RISK-SEC-007 implications;
6. confirmed architecture drift for Identity↔Customer registration under ADR-004/CONF-011;
7. webhook timestamp freshness against the official, approved provider contract;
8. data-model descriptive drift versus all 41 Flyway migrations;
9. persistence of CONF-001–012, especially CONF-012 and the unapproved numeric RPO/RTO/rate examples;
10. SEC-WO-001 and SEC-IDENT-001 remaining open with no documentation-only closure;
11. infrastructure design versus actual provision/evidence, including staging, backup/restore and alert delivery;
12. open risks, TD-001–003 and the absence of duplicate new register items;
13. final repository diff, documentation links and any objective factual corrections approved after owner review;
14. explicit confirmation that no Phase 10 application implementation occurred.

Phase 11 was not executed.

## Phase 10 Conclusion

**COMPLETE.**

The Phase 10 cross-validation itself is complete: all canonical FRs and NFRs were classified; critical BRs/UCs, ADRs, APIs, migrations, security controls, financial flows, messaging, configuration, infrastructure, operations, conflicts, pending decisions, risks and technical debt were checked against repository evidence; current tests were executed; and material inconsistencies were preserved as findings.

This `COMPLETE` status applies only to the audit phase. It does **not** mean the product is functionally complete, tested green, provisioned, security-validated or release-ready. The most consequential remaining facts are the absent post-sale/Refund/recovery capabilities, missing layered Identity abuse protection, red backend suite, open security/legal/infrastructure gates and lack of operational production evidence.
