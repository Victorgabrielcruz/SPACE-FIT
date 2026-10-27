# TASK-COMPLETION-001 — Resolver checklists canônicos de Completion

## Status

DONE — Sprint 10, 2026-10-27

## Priority

CRITICAL

## Parent Epic

EPIC-COMPLETION

## Objective

Decidir e documentar quais efeitos obrigatórios compõem Completion por processo.

## Why

PEND-TECH-008 impede modelar conclusão sem inventar autoridade ou requisito.

## Current State

DOCUMENTED / runtime NOT IMPLEMENTED. Checklist consolidado com base nas decisões aprovadas, sem enums ou efeitos novos.

## Target State

Checklist aprovado referencia resultados de authorities canônicas para Cancellation e Return aplicáveis.

## Scope

Evidência/opções, decisão owner, atualização PEND/BR/UC/ADR/traceability.

## Out of Scope

Implementação, escolher locks ou executar efeitos.

## Traceability

FR-002/004/005/008/013; BR-027; UC-003/010; ADR-001/003/007; PEND-TECH-008; CONF-005-007; SEC-WO-001; RISK-FIN-006.

## Likely Affected Components

Documentação Completion, Cancellation, Return, Refund, Stock, Notification.

## Dependencies

DECISION: PEND-TECH-008/009 DECIDED em 2026-10-27; INPUT: Phase 6, FR-013, BR-027, UC-003/010 e ADRs aceitos. Implementação das capabilities não é HARD desta Task documental.

## Blocking Conditions

Nenhum blocker decisório para a consolidação documental: PEND-TECH-008/009 DECIDED, Phase 6/FR/BR/UC/ADRs fornecem predicados. Outcomes de runtime não são predecessores desta revisão documental; nomes/contratos ainda pendentes permanecem reservados sem invenção.

## Implementation Notes

Completion consolida evidência e nunca redefine estados/authority dos efeitos.

## Security Considerations

Checklist deve impedir bypass/premature completion.

## Concurrency / Idempotency Considerations

PEND-TECH-009 DECIDED: aplicar a ordem canônica; esta Task apenas referencia invariantes, sem implementar locks.

## Data / Migration Impact

NONE.

## API Impact

NONE.

## Observability Impact

Definir sinais de incomplete/stuck sem thresholds.

## Testing Expectations

Document review/traceability consistency.

## Acceptance Criteria

- [x] Checklist por processo é explícito e aprovado.
- [x] Cada item aponta para authority canônica.
- [x] Falha opcional vs obrigatória é não ambígua.
- [x] PEND-TECH-008 é atualizado por autoridade.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite e testes aplicáveis aprovados.
- [x] Migrations, contratos e segurança validados quando aplicável.
- [x] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Decisão registrada e documentos rastreáveis.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.


## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.

## Completion Evidence

[Checklist canônico](../../../../../03-architecture/completion-checklists.md) e [evidência AC/DoD](../../../../../../support/evidence/architecture/task-completion-001-2026-10-27.md). Somente escopo documental concluído; runtime e gates de capabilities permanecem abertos.
