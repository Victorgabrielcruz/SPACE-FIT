# TASK-RETURN-005 — Originar resultados causais de Return

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-RETURN

## Objective

Converter resolução autorizada em causas idempotentes para Refund, Stock, Exchange, Notification e Completion aplicáveis.

## Why

BR-019/023/026/027 exigem efeitos separados e condicionais; nenhum wiring existe.

## Current State

NOT IMPLEMENTED.

## Target State

Cada outcome aprovado é originado uma vez, preserva autoridade do consumidor e pode ser reconciliado.

## Scope

Contracts/events, causal keys, publication boundary, consumers e projection of outcome progress.

## Out of Scope

Executar efeitos nos domínios consumidores ou considerar todo Return automaticamente refundable/reintegrable.

## Traceability

FR-005-009/013; NFR-004/006/007/013; BR-019-023/026/027; UC-005-010; ADR-003/004; PEND-TECH-008-010; CONF-005-007/011; SEC-WO-001; RISK-FIN-001-005; RISK-ARCH-001.

## Likely Affected Components

Return application/events; Messaging; Payment Refund; Catalog Stock; Exchange; Notification; Completion.

## Dependencies

HARD: RETURN-004, REFUND-004, STOCK-COMPENSATION-003, EXCHANGE-001, NOTIFICATION-001, COMPLETION-001; ARCH: MESSAGING-RELIABILITY.

## Blocking Conditions

Blocked até contratos consumidores, checklist e publication boundary aprovados.

## Implementation Notes

Reintegração só após recebimento/inspeção e decisão de vendabilidade; request não gera efeitos.

## Security Considerations

Outcome é server-side e autorizado; payload mínimo e auditável.

## Concurrency / Idempotency Considerations

Unique cause per outcome; duplicate/out-of-order delivery safe.

## Data / Migration Impact

POSSIBLE: event registry/outbox e outcome references.

## API Impact

NONE.

## Observability Impact

Aging/result delivery/reconciliation metrics.

## Testing Expectations

Integration, duplicate/out-of-order, retry, restart, failure isolation e reconciliation.

## Acceptance Criteria

- [ ] Somente resolução autorizada origina efeitos.
- [ ] Cada causa é única e correlacionável.
- [ ] Falha/duplicata não altera a resolução nem duplica efeito.
- [ ] Completion recebe evidência, não autoridade duplicada.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Contract/integration/idempotency tests e registros causais.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.


## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.

## Dependência satisfeita — Sprint 10

COMPLETION-001 DONE e [checklist definido](../../../../../03-architecture/completion-checklists.md). Permanecem os outros HARDs e contratos/outcomes de runtime da Task. Nenhuma promoção automática para Ready.
