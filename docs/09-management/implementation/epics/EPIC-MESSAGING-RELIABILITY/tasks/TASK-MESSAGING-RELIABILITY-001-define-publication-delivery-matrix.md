# TASK-MESSAGING-RELIABILITY-001 — Definir matriz canônica de publicação e entrega

## Status

DONE

## Priority

CRITICAL

## Parent Epic

EPIC-MESSAGING-RELIABILITY

## Objective

Classificar cada publicação crítica como INTERNAL/Modulith ou EXTERNAL/outbox e definir owner, dedupe, retry, DLQ e recovery.

## Why

CONF-011/PEND-TECH-010 registram possível dupla entrega e ausência de matriz.

## Current State

Matriz documental executada e revisada na Sprint 5. As primitivas e migrações de runtime continuam PARTIAL / CONFLICTING e pertencem às Tasks posteriores; DONE desta Task não significa mecanismos alinhados no código.

## Target State

Matriz aprovada garante um mecanismo primário por publicação e explicita recovery/ordering.

## Scope

Inventário de eventos atuais/futuros, trust boundary, payload, mechanism, idempotency, retry/DLQ e decisão canônica.

## Out of Scope

Alterar código, transformar todo evento em outbox ou escolher infraestrutura AWS.

## Traceability

NFR-001/003/004/007/013; ADR-004; PEND-TECH-010; CONF-011; RISK-ARCH-001; EPIC-MESSAGING-RELIABILITY.

## Likely Affected Components

docs/03-architecture/events.md/messaging.md; Spring Modulith listeners; BusinessMessagePublisher/outbox; consumers.

## Dependencies

DECISION: PEND-TECH-010 (DECIDED em 2026-09-29); capability Epics fornecem eventos futuros, sem criar contratos antes de suas Tasks.

## Blocking Conditions

Decisão arquitetural aprovada na [matriz](../../../../../03-architecture/event-publication-decisions.md). Nenhum blocker residual pertence à revisão documental; gaps de implementação foram atribuídos às Tasks posteriores e preservados na evidência.

## Implementation Notes

Não usar draft Notification como fonte canônica.

## Security Considerations

Minimizar payload/PII e mapear replay/duplicate handling.

## Concurrency / Idempotency Considerations

Definir ordering somente onde requisito exigir.

## Data / Migration Impact

NONE.

## API Impact

NONE; contratos internos/externos documentais.

## Observability Impact

Definir sinais sem thresholds; PEND-OPS-001.

## Testing Expectations

Architecture/event contract review e consistency checks.

## Acceptance Criteria

- [x] Toda publicação crítica tem classificação/owner
- [x] Nenhuma publicação usa dupla entrega sem decisão
- [x] Retry/DLQ/recovery explícitos
- [x] PEND-TECH-010 atualizado sem suposição.

## Definition of Done

- [x] Escopo documental aprovado executado sem ampliar decisões pendentes.
- [x] Critérios de aceite e verificações aplicáveis aprovados.
- [x] Migrations existentes inspecionadas; contratos e segurança revisados. Nenhuma migration ou API mudou.
- [x] Documentação/rastreabilidade atualizadas; Graphify atualizado após documentação relevante.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Matriz aprovada e revisada com links aos eventos/capabilities; [evidência da execução](../../../../../../support/evidence/architecture/task-messaging-reliability-001-2026-09-29.md).

## Handoff Notes

Esta Task documental concluída satisfaz o predecessor de `MESSAGING-RELIABILITY-002` e a entrada arquitetural de `ORDER-ALIGNMENT-002`. A decisão do owner e esta matriz não executam migrações ou validação operacional.

