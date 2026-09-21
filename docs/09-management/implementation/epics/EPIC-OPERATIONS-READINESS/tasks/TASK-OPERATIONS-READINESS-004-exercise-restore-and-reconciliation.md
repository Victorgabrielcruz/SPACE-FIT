# TASK-OPERATIONS-READINESS-004 — Executar restore drill e reconciliação pós-restore

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-OPERATIONS-READINESS

## Objective

Demonstrar backup/restore e reconciliação dos estados críticos em staging autorizado.

## Why

Desenho sem drill não prova recoverability nem RPO/RTO.

## Current State

DESIGNED/NOT TESTED/NOT VALIDATED.

## Target State

Backup restaurável é exercitado; inconsistências financeiras/messaging/Completion são detectadas e reconciliadas.

## Scope

Backup setup, restore procedure, integrity checks, outbox/inbox/refund/payment/stock/completion reconciliation and evidence.

## Out of Scope

Declarar production ready ou usar customer data.

## Traceability

NFR-004/006/008-010/013; ADR-004/006/007; PEND-OPS-002; PEND-DATA-001; CONF-012; SEC-WO-001; RISK-DATA-001; RISK-OPS-001; RISK-FIN-002/003/006.

## Likely Affected Components

Database/backups; Flyway; messaging registries; Payment/Refund/Stock/Completion reconciliation; runbooks.

## Dependencies

HARD: OPERATIONS-READINESS-003, INFRASTRUCTURE-READINESS-002/004, capability reconciliation.

## Blocking Conditions

Blocked until backup decision, staging and reconciliation mechanisms exist.

## Implementation Notes

Use synthetic data; inspect migrations directly because TD-003.

## Security Considerations

Encrypted artifacts, access control, no secrets/customer data in evidence.

## Concurrency / Idempotency Considerations

Define quiescence/snapshot semantics; retries after restore cannot duplicate effects.

## Data / Migration Impact

REQUIRED operational data exercise; no schema design in this Task.

## API Impact

NONE.

## Observability Impact

Backup/restore duration/result and reconciliation findings per approved signals.

## Testing Expectations

Restore drill, data integrity, migration compatibility, reconciliation and replay safety.

## Acceptance Criteria

- [ ] Backup is restored into isolated environment.
- [ ] Critical records/invariants are checked.
- [ ] Reconciliation detects/handles duplicates/gaps safely.
- [ ] Observed objectives are reported, not generalized without approval.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Timestamped drill report, redacted logs and reconciliation output.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

