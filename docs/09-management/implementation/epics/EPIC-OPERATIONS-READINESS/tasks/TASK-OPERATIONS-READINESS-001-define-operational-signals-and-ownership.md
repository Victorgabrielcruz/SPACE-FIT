# TASK-OPERATIONS-READINESS-001 — Definir sinais, ownership e processo de thresholds

## Status

DONE

## Priority

CRITICAL

## Parent Epic

EPIC-OPERATIONS-READINESS

## Objective

Decidir quais sinais/owners/escalation são necessários e como thresholds serão aprovados por evidência.

## Why

PEND-OPS-001 bloqueia alertas finais; inventar thresholds violaria baseline.

## Current State

Catálogo documental concluído na Sprint 11; runtime e validação operacional continuam parciais/pendentes, conforme fontes verificadas.

## Target State

Catálogo aprovado liga fluxo, signal, owner, severity/escalation e método de tuning sem números inventados.

## Scope

Metrics/logs/traces/audit/alerts inventory for Identity, financial, messaging, providers and infrastructure; decision update.

## Out of Scope

Implementar dashboards/alerts ou escolher números sem dados.

## Traceability

FR-007/009/011/013; NFR-004/006-010/013; ADR-002/004/006/007; PEND-OPS-001; PEND-TECH-003/005/006/010; CONF-011; RISK-OPS-001; RISK-SEC-001-004/006/008; RISK-FIN-002/003/005/006.

## Likely Affected Components

docs/08-operations; observability config; capability metrics contracts.

## Dependencies

INPUT: Phase 6 §8, matriz canônica de publicações e threat models/capability specifications. Owner funcional aprovado: Owner / Technical Operator. PEND-OPS-001 permanece para valores/configuração final nas Tasks posteriores, não como HARD deste inventário/processo.

## Blocking Conditions

Phase 6 §8 e matriz 010 já aprovam sinais proporcionais e Owner / Technical Operator. Escopo/AC exigem inventário, owner ou gap, processo de seleção e redaction, preservando PEND-OPS-001; não exigem escolher thresholds ou implementar alertas. Integralmente executável como documentação.

## Implementation Notes

Record unknown/unavailable signals, do not create false SLOs.

## Security Considerations

Redaction, access, abuse/webhook signals and audit integrity.

## Concurrency / Idempotency Considerations

Include lease/duplicate/retry/aging signals.

## Data / Migration Impact

NONE.

## API Impact

NONE.

## Observability Impact

Esta Task define observability contract.

## Testing Expectations

Documentation review and signal-source verification.

## Acceptance Criteria

- [x] Critical flows have signal and owner or explicit gap.
- [x] Threshold selection process is explicit without invented values.
- [x] PII/secret redaction constraints are documented.
- [x] PEND-OPS-001 is preserved until decision.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite e testes aplicáveis aprovados.
- [x] Migrations, contratos e segurança validados quando aplicável.
- [x] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Approved signal catalog/decision record.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.


## Reavaliação do backlog — 2026-10-27

Classificação A/B/G. Phase 6 §8 e matriz 010 já aprovam sinais proporcionais e Owner / Technical Operator. Escopo/AC exigem inventário, owner ou gap, processo de seleção e redaction, preservando PEND-OPS-001; não exigem escolher thresholds ou implementar alertas. Integralmente executável como documentação. [Checkpoint e evidência](../../../../../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md). Escopo, AC e DoD preservados; nenhuma Sprint atribuída e nenhuma implementação realizada.

## Sprint 11 — evidência documental, 2026-11-04

DONE no escopo de inventário/processo. [Catálogo canônico](../../../../../08-operations/monitoring.md), [evidência AC/DoD](../../../../../../support/evidence/operations/task-operations-readiness-001-2026-11-04.md) e [Sprint 11](../../../../sprints/sprint-11.md). Quatro AC e cinco DoD documentais verificados; nenhum threshold, pessoa/canal, provider, dashboard ou alerta implantado. PEND-OPS-001 continua PENDING; RELEASE NOT READY.
