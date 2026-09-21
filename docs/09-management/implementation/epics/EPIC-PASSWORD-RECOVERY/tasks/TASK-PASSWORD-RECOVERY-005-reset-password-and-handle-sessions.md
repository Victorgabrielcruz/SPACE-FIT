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

PEND-TECH-002 mantém revogação/atomicidade pendentes; senha antiga deve falhar.

## Current State

NOT IMPLEMENTED; PasswordHash e SessionPort.invalidateAllForPrincipal existem.

## Target State

Reset atualiza hash, consome processo e trata sessões sem janela de replay.

## Scope

Password policy, transaction, recovery consume, UserRepository, SessionPort, audit e login regression.

## Out of Scope

Mudar política global, decidir sessão sem autorização ou implementar entrega.

## Traceability

FR-011; NFR-002/004/005/012/013; BR-031; UC-009; ADR-006; SEC-IDENT-001; PEND-TECH-002; CONF-009; RISK-SEC-002/004.

## Likely Affected Components

PasswordHash/PasswordInput; User/UserRepository; SessionPort/SpringSessionAdapter; recovery service.

## Dependencies

HARD: PASSWORD-RECOVERY-004; DECISION: PEND-TECH-002.

## Blocking Conditions

Bloqueada até política e failure atomicity aprovadas.

## Implementation Notes

Capacidade de invalidar existe; não prova policy.

## Security Considerations

Password policy, fixation, stolen sessions, redaction e old-password invalidation.

## Concurrency / Idempotency Considerations

Reset×reset e reset×validation; tratar falha de session store.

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

Começar por CONF-009 e PEND-TECH-002.

