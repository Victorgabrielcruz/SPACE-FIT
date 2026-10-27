# TASK-SECURITY-VALIDATION-006 — Validar concorrência, fault injection e reconciliação

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-SECURITY-VALIDATION

## Objective

Exercitar races e falhas sistêmicas que atravessam domínios, mensageria e Completion.

## Why

`@Transactional` e testes unitários não provam invariantes distribuídas/recovery.

## Current State

NOT VALIDATED para fluxo alvo.

## Target State

Cenários reproduzíveis demonstram efeito único, recovery e detecção/reconciliação.

## Scope

cancel×ship/cancel; refund×refund/webhook; duplicate messages; worker crash; lease expiry; Notification failure; stock compensation; Completion.

## Out of Scope

Carga destrutiva ou definir políticas pendentes.

## Traceability

FR-002/007-009/013; NFR-002/004/006/007/009/013; ADR-001/003/004/007; PEND-TECH-008-010; SEC-WO-001; RISK-FIN-002-006; RISK-OPS-001; RISK-ARCH-001.

## Likely Affected Components

Order/Cancellation/Payment/Refund/Catalog/Messaging/Notification/Completion; reconciliation jobs.

## Dependencies

HARD: capability controls, MESSAGING-RELIABILITY-005, COMPLETION-003, OPERATIONS-READINESS-004, staging.

## Blocking Conditions

Blocked até fluxos e ambiente representativo.

## Implementation Notes

Plano deve controlar fault points e cleanup de dados sintéticos.

## Security Considerations

Provar fail-safe e ausência de side effects duplicados.

## Concurrency / Idempotency Considerations

Todos os pares listados e lock-order consistency.

## Data / Migration Impact

NONE além de fixtures isoladas.

## API Impact

NONE.

## Observability Impact

Correlation, stuck/aging, duplicate suppression e reconciliation result.

## Testing Expectations

Concurrency, fault injection, restart, idempotency e reconciliation.

## Acceptance Criteria

- [ ] Cada cenário possui invariantes/expected outcomes explícitos.
- [ ] Falhas não geram efeitos financeiros/stock duplicados.
- [ ] Recovery/reconciliation é demonstrado.
- [ ] Resultados são reproduzíveis.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Harness, run logs redigidos e relatório de invariantes.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.


## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.
