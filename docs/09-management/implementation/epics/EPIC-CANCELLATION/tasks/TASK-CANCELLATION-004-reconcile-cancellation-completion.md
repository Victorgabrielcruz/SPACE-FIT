# TASK-CANCELLATION-004 — Reconciliar e concluir Cancellation

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-CANCELLATION

## Objective

Tornar o processo recuperável e apto a Completion somente após todos os efeitos obrigatórios.

## Why

FR-013/BR-027 exigem conclusão verificável; hoje não há checklist, recovery ou prova de estabilidade.

## Current State

NOT IMPLEMENTED.

## Target State

Estados intermediários são reconciliáveis; falhas/restart retomam o trabalho; Completion consome evidência causal sem duplicar autoridade.

## Scope

Projeção de progresso, retry/recovery, reconciliation hooks, integração com checklist aprovado e testes de crash/restart.

## Out of Scope

Definir o checklist (PEND-TECH-008) ou implementar efeitos de domínios consumidores.

## Traceability

FR-013; NFR-004/006/007/009/013; BR-027; UC-003/010; ADR-001/003/007; PEND-TECH-008/010; CONF-005/006; SEC-WO-001; RISK-FIN-002/003/006; RISK-OPS-001.

## Likely Affected Components

Cancellation process/read model; Completion port; messaging recovery; operational reconciliation.

## Dependencies

HARD: CANCELLATION-003, COMPLETION-001/002 e efeitos consumidores; RELEASE: OPERATIONS-READINESS.

## Blocking Conditions

COMPLETION-001 DONE, 008 DECIDED; HARD CANCELLATION-003, COMPLETION-002 e efeitos de negócio não implementados. AC estado causal e crash/restart não se prova com checklist.

## Implementation Notes

Completion consolida evidência; não se torna fonte de verdade de Refund/Stock/Notification.

## Security Considerations

Somente transição server-side autorizada; histórico imutável/auditável.

## Concurrency / Idempotency Considerations

Reconciliation e retries são idempotentes; conclusão duplicada rejeitada.

## Data / Migration Impact

POSSIBLE: checkpoints/selos causais.

## API Impact

POSSIBLE: consulta de progresso sem expor detalhes sensíveis.

## Observability Impact

Aging, stuck process, retry e reconciliation outcomes.

## Testing Expectations

Integration, restart, retry, reconciliation, fault injection e premature-completion.

## Acceptance Criteria

- [ ] Processo interrompido pode ser retomado sem duplicação.
- [ ] Completion prematura é rejeitada.
- [ ] Estado consolidado corresponde às autoridades causais.
- [ ] Inconsistências ficam detectáveis/reconciliáveis.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Testes de recovery/reconciliation e trilha de conclusão.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.


## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.

## Dependência satisfeita — Sprint 10

COMPLETION-001 DONE e [checklist definido](../../../../../03-architecture/completion-checklists.md). Permanecem os outros HARDs e contratos/outcomes de runtime da Task. Nenhuma promoção automática para Ready.

## Reavaliação do backlog — 2026-10-27

Classificação A/E/G. COMPLETION-001 DONE, 008 DECIDED; HARD CANCELLATION-003, COMPLETION-002 e efeitos de negócio não implementados. AC estado causal e crash/restart não se prova com checklist. [Checkpoint e evidência](../../../../../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md). Escopo, AC e DoD preservados; nenhuma Sprint atribuída e nenhuma implementação realizada.
