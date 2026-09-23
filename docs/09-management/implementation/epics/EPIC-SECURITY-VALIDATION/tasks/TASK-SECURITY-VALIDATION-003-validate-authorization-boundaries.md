# TASK-SECURITY-VALIDATION-003 — Validar authorization, IDOR/BOLA e privilege boundaries

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-SECURITY-VALIDATION

## Objective

Demonstrar que usuários não acessam recursos alheios e roles não escalam privilégios nos fluxos críticos.

## Why

Ownership e authorization são invariantes de Identity, Customer, Order e pós-venda.

## Current State

PARTIAL/NOT VALIDATED para capacidades futuras.

## Target State

Suite adversarial cobre recursos e transições por principal/role com resultado deny seguro.

## Scope

Cross-user access, object IDs, mass assignment, admin-only transitions, session/authority freshness.

## Out of Scope

Alterar contratos ou executar pentest não autorizado.

## Traceability

FR-001-008/010/011; NFR-001/003/005/011/013; BR-004/005/013-023; UC-001-008; ADR-002/003; SEC-WO-001; SEC-IDENT-001; RISK-SEC-005/007.

## Likely Affected Components

Security configurations/controllers/services de Customer, Order, Payment, Cancellation, Return, Exchange.

## Dependencies

HARD: capacidades/API implementadas; IDENTITY-HARDENING-004; QUALITY-GATE-004; INFRASTRUCTURE-READINESS-005.

## Blocking Conditions

Blocked para fluxos ainda não implementados e staging.

## Implementation Notes

Testar comportamento observável, não apenas annotations.

## Security Considerations

Inclui IDOR/BOLA, privilege escalation, cross-user read/write e neutral errors quando exigidos.

## Concurrency / Idempotency Considerations

Revalidar principal/authorization no momento da mutação.

## Data / Migration Impact

NONE além de fixtures segregadas.

## API Impact

NONE; valida contratos existentes.

## Observability Impact

Denied access audit sem enumerar recursos.

## Testing Expectations

API/integration/adversarial/security/regression.

## Acceptance Criteria

- [ ] Matriz de recursos×atores está coberta.
- [ ] Cross-user e role escalation são negados.
- [ ] Mass assignment não altera ownership/authority.
- [ ] Evidência aponta ambiente/build.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Suite automatizada executada e relatório de resultados.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

