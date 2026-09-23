# TASK-MESSAGING-RELIABILITY-005 — Validar redelivery, restart e fronteiras de mensageria

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-MESSAGING-RELIABILITY

## Objective

Produzir evidência de que publicação crítica não usa dupla entrega nem perde/duplica efeito.

## Why

NFR-003 e SEC-WO-001 exigem evidência executada, não apenas primitives.

## Current State

NOT VALIDATED para target flows.

## Target State

Test matrix cobre internal/external paths, crash points, redelivery, ordering e recovery.

## Scope

Architecture tests, integration harness, broker fake/sandbox, restart/fault cases and evidence.

## Out of Scope

Implementar regras funcionais ou testar terceiros/produção sem autorização.

## Traceability

NFR-001/003/013; ADR-004/007; SEC-WO-001/SEC-IDENT-001; CONF-011; RISK-ARCH-001/RISK-OPS-001.

## Likely Affected Components

Messaging tests; Modulith event registry; outbox/inbox; capability handlers; authorized infra.

## Dependencies

HARD: MESSAGING-RELIABILITY-002/003/004; QUALITY-GATE-004; capability publications.

## Blocking Conditions

Bloqueada até mechanisms/handlers existirem; staging evidence depende PEND-INFRA-001.

## Implementation Notes

Separar local deterministic evidence de provisioned transport evidence.

## Security Considerations

Validate forged/tampered payload handling where applicable.

## Concurrency / Idempotency Considerations

Fault injection at commit/publish/ack/restart boundaries.

## Data / Migration Impact

NONE além de fixtures efêmeras.

## API Impact

NONE.

## Observability Impact

Collect correlation and state transitions without secrets.

## Testing Expectations

Architecture, integration, idempotency, fault injection, reconciliation.

## Acceptance Criteria

- [ ] Um mecanismo por publicação é comprovado
- [ ] Crash/restart não perde obrigação
- [ ] Duplicates não duplicam effect
- [ ] Limitations/environment explicit.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Automated results and evidence package with SHA/environment.

## Handoff Notes

Contributes to SEC work orders but does not close them alone.

