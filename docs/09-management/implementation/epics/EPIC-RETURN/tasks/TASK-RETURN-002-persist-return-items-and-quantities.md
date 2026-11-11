# TASK-RETURN-002 — Persistir Return, itens e quantidades comprometidas

## Status

DONE

## Priority

CRITICAL

## Parent Epic

EPIC-RETURN

## Objective

Implementar o aggregate persistente de Return/ReturnItem com quantidades, estados e causalidade aprovados.

## Why

A auditoria confirmou ausência de modelo/tabelas e BRs exigem controle de elegibilidade e quantidades.

## Current State

Fundação interna implementada no agregado Return da fronteira Order e verificada localmente. A aplicação pública, o recebimento e os efeitos seguem nos seus escopos próprios. [Contrato](../../../../../03-architecture/return-foundation-contract.md).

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

AGENT-15 verificou Return001 DONE após revisão documental, PEND-TECH-007 DECIDED para o MVP e ORDER-ALIGNMENT-001/004 DONE. Os critérios e o DoD têm evidência local na Sprint 16 e aguardam revisão independente. [Sprint 16](../../../../sprints/sprint-16.md).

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

- [x] Modelo distingue Return de ReturnItem e processos dependentes.
- [x] Quantidades inválidas/sobrepostas são rejeitadas.
- [x] Transições só usam estados aprovados.
- [x] Histórico causal é preservado.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite e testes aplicáveis aprovados.
- [x] Migrations, contratos e segurança validados quando aplicável.
- [x] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Migrations e testes de modelo/constraints/concorrência.

[Evidência da Phase 16](../../../../../../support/evidence/testing/sprint-16-return-foundation.md) liga os quatro critérios e o DoD aos testes, à migration, ao contrato, aos resultados e ao manifesto. Phase 17 concluída no recorte técnico local em 2026-11-09. GitHub PENDING / NOT VERIFIED.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

O [contrato revisado de Return001](TASK-RETURN-001-resolve-return-state-contract.md#revisão-documental-independente--2026-11-09) governa os fatos por linha. Revalidar quantidades sob lock de Order antes de comprometer. Chegada excepcional é evidência factual separada de recebimento formal e só afeta as guardas aprovadas. Operações públicas, registro operacional do recebimento/inspeção e efeitos de outros domínios seguem suas tarefas próprias.

## Phase 17 — aceite técnico local

DONE com quatro critérios de aceite e cinco itens de DoD conferidos. A regressão registrou 694 testes em 172 suítes, com exit 0 e timeout Hikari efêmero de 1000 ms. A guarda de desistência abrange as linhas previamente retiradas. A validação da autoridade factual pertence ao chamador interno sob o lock raiz. BUG-TEST-001 OPEN. [Review](../../../../../../support/evidence/testing/phase-17-sprint-16-2026-11-09.md)
