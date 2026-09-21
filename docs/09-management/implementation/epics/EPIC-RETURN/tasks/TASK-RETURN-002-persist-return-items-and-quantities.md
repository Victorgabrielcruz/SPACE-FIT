# TASK-RETURN-002 — Persistir Return, itens e quantidades comprometidas

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-RETURN

## Objective

Implementar o aggregate persistente de Return/ReturnItem com quantidades, estados e causalidade aprovados.

## Why

A auditoria confirmou ausência de modelo/tabelas e BRs exigem controle de elegibilidade e quantidades.

## Current State

NOT IMPLEMENTED.

## Target State

Return e itens possuem integridade referencial, histórico, constraints e totais que impedem sobreposição indevida.

## Scope

Domain model, repositórios, mappings, migrations aditivas, constraints/indexes e migration tests.

## Out of Scope

APIs, recebimento/inspeção, Refund, Exchange ou Stock.

## Traceability

FR-004/005/013; NFR-001/002/004/006/008/013; BR-013-019/027; UC-004/005; ADR-003/004; PEND-TECH-007/009; CONF-007; TD-003; SEC-WO-001; RISK-ARCH-001.

## Likely Affected Components

Novo domínio/persistência Return; Order read/reference; Flyway PostgreSQL.

## Dependencies

HARD/DECISION: RETURN-001; HARD EPIC: ORDER-ALIGNMENT-001/004.

## Blocking Conditions

Blocked até estados e invariantes de PEND-TECH-007.

## Implementation Notes

Não inferir recebimento físico ou resolução a partir da solicitação.

## Security Considerations

Ownership reference, dados mínimos e integridade de actor transitions.

## Concurrency / Idempotency Considerations

Constraints e mecanismo aprovado impedem quantidades comprometidas acima do elegível.

## Data / Migration Impact

REQUIRED: tabelas/constraints/indexes; inspeção SQL direta por TD-003.

## API Impact

NONE inicialmente.

## Observability Impact

Audit state/quantity changes without sensitive free-form leakage.

## Testing Expectations

Domain, persistence, migration, constraints e concurrent quantity reservation.

## Acceptance Criteria

- [ ] Modelo distingue Return de ReturnItem e processos dependentes.
- [ ] Quantidades inválidas/sobrepostas são rejeitadas.
- [ ] Transições só usam estados aprovados.
- [ ] Histórico causal é preservado.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Migrations e testes de modelo/constraints/concorrência.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

