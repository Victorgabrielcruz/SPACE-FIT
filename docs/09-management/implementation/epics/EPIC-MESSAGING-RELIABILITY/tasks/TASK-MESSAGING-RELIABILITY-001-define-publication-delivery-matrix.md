# TASK-MESSAGING-RELIABILITY-001 — Definir matriz canônica de publicação e entrega

## Status

READY

## Priority

CRITICAL

## Parent Epic

EPIC-MESSAGING-RELIABILITY

## Objective

Classificar cada publicação crítica como INTERNAL/Modulith ou EXTERNAL/outbox e definir owner, dedupe, retry, DLQ e recovery.

## Why

CONF-011/PEND-TECH-010 registram possível dupla entrega e ausência de matriz.

## Current State

PARTIALLY IMPLEMENTED / CONFLICTING: primitives existem e o owner aprovou a [alocação canônica](../../../../../03-architecture/event-publication-decisions.md) em 2026-09-29; implementação ainda diverge. A Task permanece por executar/revisar, sem evidência de DoD aceita.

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

Decisão arquitetural aprovada na [matriz](../../../../../03-architecture/event-publication-decisions.md). Não há predecessor HARD ou decisão pendente que impeça esta Task documental; execução, revisão dos critérios e evidência de Task ainda não ocorreram.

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

- [ ] Toda publicação crítica tem classificação/owner
- [ ] Nenhuma publicação usa dupla entrega sem decisão
- [ ] Retry/DLQ/recovery explícitos
- [ ] PEND-TECH-010 atualizado sem suposição.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Matriz aprovada e links aos eventos/capabilities.

## Handoff Notes

Esta Task desbloqueia implementações de messaging somente após DONE com matriz/evidência formal. A decisão do owner não executou a Task nem a atribuiu a Sprint.

