# TASK-IDENTITY-HARDENING-004 — Revogar ou revalidar sessões após redução de privilégios

## Status

DONE

## Priority

HIGH

## Parent Epic

EPIC-IDENTITY-HARDENING

## Objective

Garantir que role/status change não deixe authorities obsoletas ativas.

## Why

RISK-SEC-002 confirma snapshot na sessão; SessionPort já invalida por principal.

## Current State

Na baseline, revogação existia sem integração com role change. A execução de 2026-09-23 integrou a invalidação após mudança efetiva de roles; evidência vinculada abaixo. A Task aguarda revisão.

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

- [x] Sessão antiga perde privilégio removido
- [x] Falha de invalidação não é silenciosa
- [x] Mudança auditada sem segredo.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite atendidos, testes aplicáveis aprovados na execução e comportamento de revogação confirmado pelo owner na revisão humana de 2026-09-24.
- [x] Migrations, contratos e segurança validados quando aplicável; nenhuma alteração de migration ou contrato.
- [x] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Teste com sessão ativa antes/depois e audit record.

## Handoff Notes

CONF-009 comprova capacidade, não política de recovery.

## Execution Evidence — 2026-09-23

- [Registro de execução, testes, comportamento de falha e limites](../../../../../../support/evidence/security/task-identity-hardening-004-2026-09-23.md).
- Implementação: `UserManagementService.replaceRoles`; testes: `UserManagementServiceTest`, `IdentityTransactionalIntegrationTest`, `IdentitySessionRevocationIntegrationTest` e `IdentitySecurityConfigurationTest`.
- Na revisão inicial da Phase 17, a implementação e os testes dirigidos foram conferidos; a Task permaneceu `PARTIAL`/`REVIEW` por falta de confirmação humana.
- Em 2026-09-24, após apresentação ao owner do comportamento implementado, dos 25 testes e do limite de requisições já em andamento, o owner respondeu “confirmado”. A revisão da implementação/evidência e a confirmação do comportamento completam o DoD desta Task. Resultado final `COMPLETED`, estado `DONE` (ver [reconciliação da Sprint 1](../../../../sprints/sprint-01.md)). `RISK-SEC-002` continua aberto para risco residual e validação transversal; `PEND-TECH-002` continua pendente para password reset.
