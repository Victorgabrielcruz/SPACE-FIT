# TASK-MESSAGING-RELIABILITY-002 — Realinhar Identity→Customer ao mecanismo interno aprovado

## Status

READY

## Priority

HIGH

## Parent Epic

EPIC-MESSAGING-RELIABILITY

## Objective

Eliminar o drift da publicação de registro sem perder idempotência/recovery.

## Why

Identity→Customer usa outbox embora ADR-004 reserve mecanismo interno quando aplicável.

## Current State

CONFLICTING / PARTIALLY IMPLEMENTED.

## Target State

Fluxo usa exatamente o mecanismo aprovado pela matriz e mantém efeitos rastreáveis/idempotentes.

## Scope

Publisher/handler/registration message, transition compatibility, processed-message state e tests.

## Out of Scope

Redesenhar registration, customer domain ou escolher matriz por conveniência.

## Traceability

NFR-001/003/004/013; ADR-004; PEND-TECH-010; CONF-011; RISK-ARCH-001.

## Likely Affected Components

RegisterCustomerAccount; RegistrationMessageTypes; TransactionalBusinessMessagePublisher; CustomerRegistrationRequestedHandler; outcome handler.

## Dependencies

HARD: TASK-MESSAGING-RELIABILITY-001; QUALITY-GATE-002.

## Blocking Conditions

Mecanismo interno por Registry decidido em `PEND-TECH-010` (2026-09-29). Os predecessores HARD `MESSAGING-RELIABILITY-001` e `QUALITY-GATE-002` estão DONE; a migração compatível de mensagens/rows em trânsito, idempotência e testes são o próprio trabalho desta Task, ainda não executado. Committed exclusivamente na [Sprint 6](../../../../sprints/sprint-06.md), com status READY até a Phase 16.

## Implementation Notes

Planejar compatibilidade para mensagens in-flight se mecanismo mudar.

## Security Considerations

Registration duplicate/replay não cria Customer indevido; payload mínimo.

## Concurrency / Idempotency Considerations

Redelivery/restart e transaction boundary obrigatórios.

## Data / Migration Impact

POSSIBLE: outbox/processed rows e cleanup; SQL direto por TD-003.

## API Impact

NONE public.

## Observability Impact

Correlation do registration outcome e failures.

## Testing Expectations

Integration, redelivery, restart, duplicate e module boundary.

## Acceptance Criteria

- [ ] Um mecanismo primário é usado
- [ ] Registration segue idempotente
- [ ] Falha/restart recupera sem duplicar Customer
- [ ] Docs/event catalog alinhados.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Testes integration e registros outbox/event_publication conforme decisão.

## Handoff Notes

Ler ADR-004, CONF-011 e código real antes de remover qualquer path.

