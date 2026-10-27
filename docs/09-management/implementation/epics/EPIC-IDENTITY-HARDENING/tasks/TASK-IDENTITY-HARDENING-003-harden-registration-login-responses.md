# TASK-IDENTITY-HARDENING-003 — Endurecer registration e login contra enumeração e abuso

## Status

READY WITH OPEN DEPENDENCIES

## Priority

HIGH

## Parent Epic

EPIC-IDENTITY-HARDENING

## Objective

Alinhar respostas e trabalho caro aos controles aprovados sem substituir limiters.

## Why

Registro revela EMAIL_ALREADY_REGISTERED e pode gerar BCrypt/DB growth; login tem lockout induzível.

## Current State

PARTIALLY IMPLEMENTED / SECURITY GAP; normalização, unique constraint e login genérico existem.

## Target State

Comportamentos autorizados são neutros quando exigido, trabalho caro protegido e unicidade preservada.

## Scope

Response behavior, ordering validação/hash/persistência, race de mesma identidade e integração com limiter.

## Out of Scope

Remover unique constraint, definir thresholds, enviar e-mail ou implementar recovery.

## Traceability

NFR-002/004/005/007/013; SEC-IDENT-001; RISK-SEC-003/008; EPIC-IDENTITY-HARDENING.

## Likely Affected Components

AuthController, RegisterCustomerAccount, AuthenticationService, UserRepository, IdentityExceptionHandler, migrations Identity.

## Dependencies

SECURITY: TASK-IDENTITY-HARDENING-002; DECISION: matriz da Task 001.

## Blocking Conditions

Threat model 001 DONE; integração com limiter 002 ausente e política de resposta anti-enumeração deve seguir a matriz. AC de integração não se satisfaz com races/constraints isoladas.

## Implementation Notes

Unique/case-insensitive e-mail é defesa complementar, não rate limit.

## Security Considerations

Mitigar enumeração por status/body/timing/efeitos; proteger logs.

## Concurrency / Idempotency Considerations

Testar registration×registration e login concorrente/lockout.

## Data / Migration Impact

POSSIBLE somente se controle persistente exigir; preservar constraints.

## API Impact

REQUIRED quando contrato neutro for autorizado; TD-002.

## Observability Impact

Métricas agregadas sem PII.

## Testing Expectations

API, persistence race, timing-aware adversarial e regression.

## Acceptance Criteria

- [ ] Corrida não cria duplicatas
- [ ] Resposta segue política anti-enumeração
- [ ] Limiter permanece camada separada.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Testes API/race e contrato documentado.

## Handoff Notes

Confirmar código e SQL Identity diretamente.


## Reavaliação do backlog — 2026-10-27

Classificação A/E/G. Threat model 001 DONE; integração com limiter 002 ausente e política de resposta anti-enumeração deve seguir a matriz. AC de integração não se satisfaz com races/constraints isoladas. [Checkpoint e evidência](../../../../../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md). Escopo, AC e DoD preservados; nenhuma Sprint atribuída e nenhuma implementação realizada.
