# ORDER-ALIGNMENT-005 — Sprint 9 execution evidence

## Baseline / Scope

2026-09-30; planning HEAD `371fd77d86e3f1d7d8714ff32b6052602596b0f8`, branch `feat/sprint-09`, upstream corresponding origin. Sprint 8 complete; 79 unique Tasks: 15 Done, only 005 Ready, 13 open dependencies, 50 Blocked. Commitment solely #140. Legal owner decision already persisted; no product/architectural decision invented.

## Implementation / local decisions

GET own Order adds persisted deliveryAcceptance without actor/correlation exposure. Existing timestamps/total retained. Shared TypeScript contract distinguishes canonical states from PAID read compatibility; optional additive fields accept older responses and checkout replay after fulfillment. Storefront separates completion of financial polling from Order lifecycle, permits manual refresh and presents actual timestamps and historical accepted notice/version/provisional status. PAID adapter invents no shipment/delivery facts.

Admin dashboard remains mock payment summary: dedicated DashboardPaymentSummaryStatus and adapter explicitly distinguish it from canonical Order. No administrative Order integration invented. Payment legacy predicate retains replay protection, never writes PAID as new target. Old OrderConfirmed/pickup documentation classified OBSOLETE, not activated. Durable internal facts remain Spring Modulith Registry; production Notification/Reporting consumers remain NOT IMPLEMENTED in their Tasks. No schema changes.

## Invariants / proportional validation

Existing PostgreSQL end-to-end test now executes DELIVERY checkout with acceptance, Fake Payment approval via existing transport/Registry, IN_PREPARATION, authorized SHIPPED/DELIVERED, own/foreign GET, retries and duplicate Payment. Historical total/notice/version/instant remain stable, reservation consumed once. Test-only durable listeners prove one completed Registry publication per shipped/delivered fact with event/order/actor/correlation/time; three audited actions (acceptance, ship, delivery). No test listener added to production.

| Validation | Observed result |
| --- | --- |
| Focal backend API + integrated flow | 12 tests, 0 failures/errors/skips; BUILD SUCCESS |
| Full backend, Java 24/target21, PostgreSQL Testcontainers | 633 tests, 0 failures/errors/skips; BUILD SUCCESS, 4:08 |
| Frontend five relevant files | 17 tests PASS: payment view 5, checkout client 4, dashboard adapter 1, dashboard repository 5, commercial retry 2 |
| storefront/admin typecheck | PASS, including final shared contract type change |
| Lint altered TS/TSX | PASS |
| Real local storefront + synthetic tracking API | SHIPPED timestamps/historical provisional v0 notice visible; Atualizar pedido then DELIVERED with recorded delivery time. Initial StrictMode generated two reads; backend test proves IN_PREPARATION independently. |

Commands: Maven `-Dtest=OrderPaymentControllerTest,OrderPaymentEndToEndIntegrationTest,OrderPaymentEventIntegrationTest,OrderFulfillmentEndpointSecurityTest test`, then `test`; frontend `corepack pnpm exec vitest run` for the five files, `corepack pnpm --filter @space-fit/storefront typecheck`, equivalent admin command, and eslint scoped to altered files. Exact executed logs retained locally as `sprint-09-focused-backend.log` / `sprint-09-full-backend.log`; all four focal classes verified in log and summaries against Surefire XML. Reusable UI harness `sprint-09-ui-harness.mjs` uses only 127.0.0.1:9199 synthetic data; Vite 5189, no external payment operation.

## Failures / limitations

No new functional failure in Sprint 9. Surefire shutdown timeout/Hikari closed-container warnings retained; all tests completed with zero failures. Preexisting general frontend typecheck fixture errors in `packages/api-client/src/customer/customer-client.test.ts:30,35` remain outside scope (mock one-argument tuple accessed at index 1); relevant storefront/admin checks pass. UI synthetic check is presentation evidence, not real provider/staging evidence. No external webhook, secret, charge, refund, deploy or Phase 18 performed.

## AC / DoD / Dependencies

Four AC verified: active legacy usages explicit adapters; docs match implemented contract; Payment-to-delivery integrated; ownership/authorized transitions/security regressions pass. Five DoD verified by code/tests/API/events/traceability/Graphify and Git/Issue/Project reconciliation; no new migration required. All five Order Tasks complete technically; Cancellation/Return/Refund/Completion remain independent approved capabilities with PEND-TECH-004–009 blockers. No new Task/Issue created, no legal gate closed.

Graphify update and focused explain/query are recorded with metrics in Phase 17. SQL parser limitation remains; predecessor migration behavior covered directly by PostgreSQL regression, never inferred from graph absence. Git Phase16 implementation and Phase17 review are separate commits; final hashes in Sprint plan/review, not duplicated prospectively here. CONF-011/RISK-ARCH-001 OPEN; cleanup PROPOSED; SEC-WO-001 release blocker; RELEASE NOT READY.
