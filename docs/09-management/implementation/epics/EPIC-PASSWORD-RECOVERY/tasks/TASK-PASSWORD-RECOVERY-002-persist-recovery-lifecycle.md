# TASK-PASSWORD-RECOVERY-002 — Persistir lifecycle seguro de password recovery

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-PASSWORD-RECOVERY

## Objective

Criar processo persistente de curta duração com segredo protegido, expiração, tentativas e single-use.

## Why

Nenhum modelo/tabela existe; SEC-IDENT-001 exige estado server-side seguro.

## Current State

NOT IMPLEMENTED.

## Target State

Recovery possui identidade, principal elegível, representação não plaintext, status/expiração/tentativas e constraints aprovados.

## Scope

Domínio, persistence, repository, migration aditiva, cleanup técnico e testes.

## Out of Scope

Endpoints, e-mail, reset ou parâmetros não aprovados.

## Traceability

FR-011; NFR-001/002/004/008/012/013; BR-029/030; UC-009; ADR-006; SEC-IDENT-001; PEND-TECH-001; CONF-008/010; RISK-SEC-001; TD-003.

## Likely Affected Components

Novo modelo com.spacefit.identity; persistence/migrations Identity; UserRepository/NormalizedEmail.

## Dependencies

HARD/DECISION: TASK-PASSWORD-RECOVERY-001 e PEND-TECH-001.

## Blocking Conditions

Bloqueada até estados/parâmetros/concorrência mínimos aprovados.

## Implementation Notes

Migration nova; nunca editar aplicada; confirmar SQL por TD-003.

## Security Considerations

Representação segura, comparação adequada, minimização e retention.

## Concurrency / Idempotency Considerations

Unique/locking/counters e single-use sob concorrência.

## Data / Migration Impact

REQUIRED: tabelas/constraints/índices e rollback avaliados.

## API Impact

NONE.

## Observability Impact

Audit/security events sem código/e-mail bruto.

## Testing Expectations

Domain, persistence, migration, concurrency, expiry/single-use.

## Acceptance Criteria

- [ ] Código não persiste em texto puro quando evitável
- [ ] Constraints impedem estado inválido
- [ ] Concorrência respeita policy
- [ ] Migration aplica em PostgreSQL.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Migration/persistence/concurrency tests e schema doc.

## Handoff Notes

Ler migrations Identity reais; ausência no grafo não prova ausência.

