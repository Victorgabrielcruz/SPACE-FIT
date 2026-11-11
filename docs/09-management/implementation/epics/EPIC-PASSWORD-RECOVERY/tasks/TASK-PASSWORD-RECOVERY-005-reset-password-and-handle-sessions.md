# TASK-PASSWORD-RECOVERY-005 — Redefinir senha e tratar sessões em uma unidade segura

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-PASSWORD-RECOVERY

## Objective

Trocar senha e consumir recovery atomicamente, aplicando política aprovada de sessões.

## Why

PEND-TECH-002 DECIDED exige revogação automática de todas as sessões e login normal; senha antiga deve falhar. Integração e garantias sob falha/concorrência ainda exigem implementação e prova.

## Current State

NOT IMPLEMENTED; PasswordHash e SessionPort.invalidateAllForPrincipal existem.

## Target State

Reset atualiza hash, consome processo e invalida todas as sessões server-side, inclusive a atual, sem janela de replay; exige login normal, sem login automático. Não comunica sucesso com revogação incompleta.

## Scope

Password policy, transaction, recovery consume, UserRepository, SessionPort, audit e login regression.

## Out of Scope

Mudar política global, decidir sessão sem autorização ou implementar entrega.

## Traceability

FR-011; NFR-002/004/005/012/013; BR-031; UC-009; ADR-006; SEC-IDENT-001; PEND-TECH-002; CONF-009; RISK-SEC-002/004.

## Likely Affected Components

PasswordHash/PasswordInput; User/UserRepository; SessionPort/SpringSessionAdapter; recovery service.

## Dependencies

HARD: PASSWORD-RECOVERY-004; DECISION SATISFIED: PEND-TECH-002 (owner 2026-11-05).

## Blocking Conditions

BLOCKED pelo predecessor HARD PASSWORD-RECOVERY-004. Política e exigência de resultado seguro estão aprovadas; implementação/validação da atomicidade e recuperação aplicável pertencem a esta Task.

## Implementation Notes

O reset também respeita a [falha segura do controle autoritativo de recovery](../../../../decisions/owner-recovery-code-policy-2026-11-06.md): indisponibilidade não autoriza validação/reset por fallback ilimitado nem sucesso sem resultado seguro. Capacidade de invalidar existe; não prova integração segura do reset. Seguir a [decisão canônica](../../../../decisions/owner-recovery-session-policy-2026-11-05.md), sem presumir atomicidade da enumeração/exclusão atual.

## Security Considerations

Password policy, fixation, stolen sessions, redaction e old-password invalidation.

## Concurrency / Idempotency Considerations

Reset×reset, reset×validation e login×reset; tratar falha de session store, rollback/recuperação e ausência de sucesso com invalidação incompleta.

## Data / Migration Impact

REQUIRED: user + recovery transaction; schema só se necessário.

## API Impact

REQUIRED para reset.

## Observability Impact

Audit sem password/code.

## Testing Expectations

Transaction/session integration, old/new login, race e rollback.

## Acceptance Criteria

- [ ] Senha antiga falha e nova respeita policy
- [ ] Recovery consumido uma vez
- [ ] Sessões seguem decisão
- [ ] Falha parcial não fica silenciosa.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Integration/concurrency tests e audit evidence.

## Handoff Notes

Começar por CONF-009 e pela decisão PEND-TECH-002 registrada em 2026-11-05. Esta consolidação remove somente o blocker decisório; mantém BLOCKED, AC/DoD não atendidos e gate SEC-IDENT-001 aberto.

