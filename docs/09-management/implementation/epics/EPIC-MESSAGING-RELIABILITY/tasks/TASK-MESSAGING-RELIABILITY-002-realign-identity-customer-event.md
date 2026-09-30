# TASK-MESSAGING-RELIABILITY-002 — Realinhar Identity→Customer ao mecanismo interno aprovado

## Status

DONE — Phase 16 da Sprint 6; confirmado pela Phase 17 em 2026-09-30.

## Priority

HIGH

## Parent Epic

EPIC-MESSAGING-RELIABILITY

## Objective

Eliminar o drift da publicação de registro sem perder idempotência/recovery.

## Why

Identity→Customer usa outbox embora ADR-004 reserve mecanismo interno quando aplicável.

## Current State

Antes da Sprint 6: CONFLICTING / PARTIALLY IMPLEMENTED. As três publicações novas usavam outbox/transporte local ou SNS/SQS para comunicação entre módulos internos.

## Target State

Novos requests e outcomes usam eventos tipados, `@ApplicationModuleListener` e Registry JDBC; a outbox permanece somente para drenagem de envelopes históricos e boundaries externos. O efeito de registro é identificado por `userId`.

## Scope

Publisher/handler/registration message, transition compatibility, processed-message state e tests.

## Out of Scope

Redesenhar registration, customer domain ou escolher matriz por conveniência.

## Traceability

NFR-001/003/004/013; ADR-004; PEND-TECH-010; CONF-011; RISK-ARCH-001.

## Likely Affected Components

RegisterCustomerAccount; eventos tipados e listeners Registry de registration; CustomerRegistrationService/CustomerRepository; handlers legados e serviço compartilhado de outcome.

## Dependencies

HARD: TASK-MESSAGING-RELIABILITY-001; QUALITY-GATE-002.

## Blocking Conditions

Mecanismo interno por Registry decidido em `PEND-TECH-010` (2026-09-29). Os predecessores HARD `MESSAGING-RELIABILITY-001` e `QUALITY-GATE-002` estão DONE. A migração foi executada exclusivamente na [Sprint 6](../../../../sprints/sprint-06.md); envelopes históricos continuam consumíveis pelo caminho legado, sem novas solicitações nesse transporte. As limitações operacionais e o procedimento de recuperação constam na [evidência](../../../../../../support/evidence/messaging/task-messaging-reliability-002-2026-09-29.md).

## Implementation Notes

Cutover por versão do produtor, sem novas solicitações/outcomes na outbox; handlers antigos drenam envelopes históricos. `userId` identifica o efeito entre caminhos, com lock transacional de criação e guardas do agregado User. Recovery/rollback e limites estão na evidência.

## Security Considerations

Registration duplicate/replay não cria Customer indevido; payload mínimo.

## Concurrency / Idempotency Considerations

Redelivery/restart e transaction boundary obrigatórios.

## Data / Migration Impact

Nenhuma migration ou cleanup executados. Outbox/inbox históricos preservados; obrigações novas persistidas em `event_publication`. Constraint Customer e estado/versão de User preservados; SQL verificado diretamente por TD-003.

## API Impact

NONE public.

## Observability Impact

Correlation do registration outcome e failures.

## Testing Expectations

Integration, redelivery, restart, duplicate e module boundary.

## Acceptance Criteria

- [x] Um mecanismo primário é usado
- [x] Registration segue idempotente
- [x] Falha/restart recupera sem duplicar Customer
- [x] Docs/event catalog alinhados.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite e testes aplicáveis aprovados.
- [x] Migrations, contratos e segurança validados quando aplicável.
- [x] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Testes integration e registros outbox/event_publication conforme decisão.

## Execution Evidence

[Phase 16 — Sprint 6: cutover, testes e reconciliação](../../../../../../support/evidence/messaging/task-messaging-reliability-002-2026-09-29.md). O status DONE pressupõe a suíte backend integral verde registrada nessa evidência.

[Review independente da Phase 17](../../../../../../support/evidence/testing/phase-17-sprint-06-2026-09-30.md): AC 4/4 PASS e DoD 5/5 PASS, com limites operacionais preservados.

## Handoff Notes

Ler ADR-004, CONF-011 e código real antes de remover qualquer path.

