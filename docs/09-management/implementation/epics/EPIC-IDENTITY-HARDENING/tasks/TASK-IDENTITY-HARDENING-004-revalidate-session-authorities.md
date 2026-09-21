# TASK-IDENTITY-HARDENING-004 — Revogar ou revalidar sessões após redução de privilégios

## Status

READY

## Priority

HIGH

## Parent Epic

EPIC-IDENTITY-HARDENING

## Objective

Garantir que role/status change não deixe authorities obsoletas ativas.

## Why

RISK-SEC-002 confirma snapshot na sessão; SessionPort já invalida por principal.

## Current State

PARTIALLY IMPLEMENTED: revogação existe, integração com role change não.

## Target State

Redução de privilégio/status produz efeito consistente e auditado conforme política atual.

## Scope

UserManagementService, SessionPort/SpringSessionAdapter, transitions, audit e tests.

## Out of Scope

Definir política pós-reset de PEND-TECH-002 ou alterar autenticação inteira.

## Traceability

NFR-004/005/013; RISK-SEC-002/004; CONF-009; EPIC-IDENTITY-HARDENING.

## Likely Affected Components

UserManagementService; SessionPort; SpringSessionAdapter; AdminUserController; audit.

## Dependencies

Nenhuma HARD; password reset é outra decisão.

## Blocking Conditions

Nenhum blocker para role/status atuais; ambiguidades novas devem ser registradas.

## Implementation Notes

Reutilizar capacidade sem transformar recomendação de reset em decisão.

## Security Considerations

Testar redução/elevação, sessões concorrentes e audit sanitizada.

## Concurrency / Idempotency Considerations

Role/status change e invalidation precisam failure semantics conhecidas.

## Data / Migration Impact

NONE ou POSSIBLE para audit.

## API Impact

NONE para contrato principal.

## Observability Impact

Evento seguro sem token/session id.

## Testing Expectations

Integration de sessão, authorization regression e failure path.

## Acceptance Criteria

- [ ] Sessão antiga perde privilégio removido
- [ ] Falha de invalidação não é silenciosa
- [ ] Mudança auditada sem segredo.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Teste com sessão ativa antes/depois e audit record.

## Handoff Notes

CONF-009 comprova capacidade, não política de recovery.

