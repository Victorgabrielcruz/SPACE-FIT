# TASK-OPERATIONS-READINESS-002 — Implementar métricas, dashboards e alertas acionáveis

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-OPERATIONS-READINESS

## Objective

Instrumentar e configurar observabilidade aprovada para fluxos críticos.

## Why

Operação não possui evidência de alertas acionáveis, abuse monitoring ou fila/reconciliation coverage.

## Current State

PARTIALLY IMPLEMENTED/NOT VALIDATED.

## Target State

Operators detectam e triageiam abuso, failures, aging, duplicates, provider and reconciliation anomalies.

## Scope

Instrumentation/config, dashboards, alerts/routes, correlation, redaction and alert tests.

## Out of Scope

Inventar thresholds ou incident runbooks completos.

## Traceability

FR-007/009/011/013; NFR-004/006-010/013; ADR-004/006/007; PEND-OPS-001; CONF-011; SEC-WO-001; SEC-IDENT-001; RISK-OPS-001.

## Likely Affected Components

Actuator/logging/metrics/tracing; queue/worker/provider/Identity/financial dashboards; alerting infrastructure.

## Dependencies

HARD/DECISION: OPERATIONS-READINESS-001; INFRASTRUCTURE-READINESS-002; capability instrumentation tasks.

## Blocking Conditions

Blocked for final config until signals/thresholds/owners decided and environment exists.

## Implementation Notes

Prefer low-cardinality identifiers and correlation IDs; no secrets/PII.

## Security Considerations

Abuse/replay/forgery/denial signals and protected dashboards.

## Concurrency / Idempotency Considerations

Metrics for claims/leases, duplicate suppression, races and stuck work.

## Data / Migration Impact

NONE/POSSIBLE observability config only.

## API Impact

NONE.

## Observability Impact

Primary outcome.

## Testing Expectations

Instrumentation unit/integration, alert trigger/recovery, dashboard query and redaction.

## Acceptance Criteria

- [ ] Approved signals are emitted and queryable.
- [ ] Alerts route to recorded owners and are exercised.
- [ ] Sensitive data is absent.
- [ ] Gaps/false-positive tuning remain traceable.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Dashboard/alert definitions and executed trigger evidence.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

## Reconciliação Sprint 11

OPS001/#131 DONE documental: [catálogo e processo](../../../../../08-operations/monitoring.md) disponíveis. Esta Task permanece BLOCKED por infraestrutura, instrumentação das capabilities, valores/roteamento aprovados e validação operacional de alertas. PEND-OPS-001 continua PENDING. Nenhuma Sprint atribuída; AC/DoD e dependências originais preservados.

