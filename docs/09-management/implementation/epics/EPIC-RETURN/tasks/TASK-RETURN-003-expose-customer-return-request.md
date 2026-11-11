# TASK-RETURN-003 — Expor solicitação e acompanhamento de Return

## Status

BLOCKED

## Priority

HIGH

## Parent Epic

EPIC-RETURN

## Objective

Permitir ao cliente proprietário solicitar itens/quantidades elegíveis e acompanhar seu Return.

## Why

FR-004/005 e UC-004 não têm API/fluxo implementado.

## Current State

NOT IMPLEMENTED.

## Target State

Contrato autenticado deriva cliente do principal, valida Order entregue/elegibilidade e retorna visão minimizada.

## Scope

Application service, API, DTO validation, ownership, eligibility, idempotent duplicate handling e docs.

## Out of Scope

Recebimento, inspeção, decisão financeira, logística reversa automática.

## Traceability

FR-004/005; NFR-001-005/011/013; BR-013-016; UC-004; ADR-003; PEND-TECH-007; CONF-007; TD-002; RISK-LEGAL-001.

## Likely Affected Components

Return controller/application service; Order query port; Return repository; API docs/errors.

## Dependencies

HARD: RETURN-002 e ORDER-ALIGNMENT-004; EXTERNAL RELEASE: PEND-LEGAL-001/002.

## Blocking Conditions

Return002 DONE técnico local. A entrada permanece BLOCKED até verificação focal da fronteira exata dos sete dias corridos e do fuso aplicável. A validação jurídica permanece gate de release.

Pergunta de engenharia e homologação apresentada ao owner durante a Sprint 17, ainda sem resposta. **PROPOSED** permitir solicitações até o fim do sétimo dia seguinte à entrega em `America/Sao_Paulo`, com o dia seguinte como primeiro dia da contagem. A alternativa é uma duração de 168 horas desde `deliveredAt`. Por exemplo, entrega em 10/11 às 16h encerraria o prazo ao fim de 17/11 na primeira opção e às 16h de 17/11 na segunda. Nenhuma das opções foi adotada. A [decisão de engenharia](../../../../decisions/owner-legal-engineering-decision-2026-09-30.md) deixou cutoff e fuso pendentes. A Sprint 17 segue independentemente.

## Implementation Notes

`deliveredAt` canônico deve vir de Order; não aceitar customerId/eligibility do cliente como autoridade.

## Security Considerations

Authentication, ownership/IDOR, anti-mass-assignment e minimização.

## Concurrency / Idempotency Considerations

Solicitações simultâneas devem respeitar quantidade elegível e chave idempotente/canonical request.

## Data / Migration Impact

POSSIBLE: idempotency/quantity reservation fields conforme modelo aprovado.

## API Impact

REQUIRED.

## Observability Impact

Métricas/audit de accepted/rejected sem expor motivos sensíveis.

## Testing Expectations

API, integration, ownership/IDOR, validation, concurrency e regression.

## Acceptance Criteria

- [ ] Só o owner solicita/consulta.
- [ ] Itens e quantidades são derivados/validados server-side.
- [ ] Solicitação não implica recebimento, Refund ou stock.
- [ ] Duplicatas não excedem elegibilidade.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Testes API/ownership/concurrency e contrato publicado.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

## Legal Gate Reconciliation — 2026-09-30

[Owner decision](../../../../decisions/owner-legal-engineering-decision-2026-09-30.md): PEND-LEGAL-001 remains PENDING / RELEASE GATE, NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION; PEND-LEGAL-002 business/product DECIDED, contractual validation PENDING / RELEASE GATE. Baseline and versioned provisional content authorize technical AC/DoD. All other HARD/TECH/SEC/INFRA/DATA/OPS blockers remain; this note does not promote this Task/Epic or authorize commercial operation.
