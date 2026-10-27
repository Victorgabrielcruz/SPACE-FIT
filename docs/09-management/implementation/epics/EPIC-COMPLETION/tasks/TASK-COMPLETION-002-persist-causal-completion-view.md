# TASK-COMPLETION-002 — Persistir visão causal de Completion

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-COMPLETION

## Objective

Implementar representação persistente dos selos/checkpoints aprovados sem duplicar sources of truth.

## Why

A auditoria confirmou ausência de modelo, constraints e prova de conclusão.

## Current State

NOT IMPLEMENTED.

## Target State

Completion referencia evidências imutáveis de cada efeito obrigatório e rejeita dados inconsistentes.

## Scope

Domain/read model, migration aditiva, consumer ports/events, constraints/indexes e audit.

## Out of Scope

Executar Refund/Stock/Notification ou redefinir checklists.

## Traceability

FR-013; NFR-002/004/006/008/013; BR-027; UC-003/010; ADR-001/003/004/007; PEND-TECH-008/010; CONF-005-007; TD-003; SEC-WO-001; RISK-FIN-006.

## Likely Affected Components

Novo Completion persistence/model; causal event consumers; Flyway.

## Dependencies

HARD/DECISION: COMPLETION-001; HARD: outcomes de Cancellation/Return/Refund/Stock/Notification; ARCH: MESSAGING-RELIABILITY.

## Blocking Conditions

Checklist COMPLETION-001 DONE; permanecem contracts/outcomes causais das capabilities e mensageria.

## Implementation Notes

Armazenar referências/selos, não cópias autoritativas dos estados.

## Security Considerations

Integridade server-side, audit e dados mínimos.

## Concurrency / Idempotency Considerations

Unique constraint por process/effect; duplicate/out-of-order safe.

## Data / Migration Impact

REQUIRED.

## API Impact

NONE/POSSIBLE read-only status.

## Observability Impact

Incomplete/stale/checkpoint conflicts.

## Testing Expectations

Persistence, migration, contract, duplicate/out-of-order e restart.

## Acceptance Criteria

- [ ] Cada selo é único e causal.
- [ ] Dados não podem declarar efeito inexistente.
- [ ] Visão pode ser reconstruída/reconciliada.
- [ ] Authorities originais permanecem canônicas.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Migrations e testes de causalidade/idempotência.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.


## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.

## Dependência satisfeita — Sprint 10

COMPLETION-001 DONE e [checklist definido](../../../../../03-architecture/completion-checklists.md). Permanecem os outros HARDs e contratos/outcomes de runtime da Task. Nenhuma promoção automática para Ready.
