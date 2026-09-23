# TASK-COMPLETION-001 — Resolver checklists canônicos de Completion

## Status

READY WITH OPEN DEPENDENCIES

## Priority

CRITICAL

## Parent Epic

EPIC-COMPLETION

## Objective

Decidir e documentar quais efeitos obrigatórios compõem Completion por processo.

## Why

PEND-TECH-008 impede modelar conclusão sem inventar autoridade ou requisito.

## Current State

PENDING: FR-013/BR-027 exigem Completion, mas checklist formal está aberto.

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

DECISION: owner; INPUT: contracts dos Epics consumidores.

## Blocking Conditions

Tasks de persistência/conclusão bloqueadas até PEND-TECH-008.

## Implementation Notes

Completion consolida evidência e nunca redefine estados/authority dos efeitos.

## Security Considerations

Checklist deve impedir bypass/premature completion.

## Concurrency / Idempotency Considerations

Registrar invariantes; detalhes de lock permanecem PEND-TECH-009.

## Data / Migration Impact

NONE.

## API Impact

NONE.

## Observability Impact

Definir sinais de incomplete/stuck sem thresholds.

## Testing Expectations

Document review/traceability consistency.

## Acceptance Criteria

- [ ] Checklist por processo é explícito e aprovado.
- [ ] Cada item aponta para authority canônica.
- [ ] Falha opcional vs obrigatória é não ambígua.
- [ ] PEND-TECH-008 é atualizado por autoridade.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Decisão registrada e documentos rastreáveis.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

