# TASK-CANCELLATION-001 — Persistir processo e contrato de Cancellation

## Status

DONE

## Priority

CRITICAL

## Parent Epic

EPIC-CANCELLATION

## Objective

Criar o processo durável de Cancellation, com ownership, estado e contrato server-side para cancelamento integral pré-envio.

## Why

FR-002/013 e UC-003 exigem Cancellation próprio; a auditoria confirmou ausência de aggregate, persistência e API.

## Current State

Sprint 12: fundação implementada, quatro AC e cinco DoD verificados; efeitos e consumidores continuam fora do escopo.

## Target State

Um cliente autenticado solicita o cancelamento integral de seu próprio Order elegível; a intenção e seu histórico ficam persistidos e auditáveis.

## Scope

Modelo/processo, repositório, migration aditiva, comando/API, DTOs, validação de ownership e contrato de erro.

## Out of Scope

Transição cancel×ship, execução de Refund, estoque, Notification ou Completion.

## Traceability

FR-002/013; NFR-001-007/013; BR-002-007/027; UC-003/010; ADR-001/003/004/007; CONF-002/005; SEC-WO-001; RISK-FIN-001/004; TD-002/003.

## Likely Affected Components

Order aggregate/services/controllers/repositories; novas estruturas de Cancellation; Flyway; documentação de API.

## Dependencies

HARD SATISFIED: ORDER-ALIGNMENT-001–005 DONE. PEND-TECH-008/009/010 DECIDED. Contrato técnico derivado em docs/03-architecture/cancellation-contract.md; consumidores de runtime não são HARD desta Task.

## Blocking Conditions

Sprint 12: fundação implementada, quatro AC e cinco DoD verificados; efeitos e consumidores continuam fora do escopo.

## Implementation Notes

Order mantém autoridade sobre Cancellation; não reutilizar silenciosamente o `CANCELLED` legado de checkout.

## Security Considerations

Ownership/IDOR e autorização server-side são obrigatórios; parâmetros do cliente não determinam valores financeiros.

## Concurrency / Idempotency Considerations

PEND-TECH-009 DECIDED: Order primeiro, somente locks necessários, IDs ordenados, revalidação após lock. Identidade causal e constraints únicas; confirmação atômica em CANCELLATION-002.

## Data / Migration Impact

REQUIRED: tabelas/constraints/indexes aditivos; confirmar SQL diretamente por TD-003.

## API Impact

REQUIRED: solicitação/consulta autenticadas e ownership conforme contrato Order. Documentar rotas/DTOs/erros na implementação; distinguir intenção registrada de decisão local e Completion conforme contrato técnico derivado, sem novas permissões.

## Observability Impact

Auditar criação e transições sem PII desnecessária.

## Testing Expectations

Unit, persistence, migration, API, ownership/IDOR e duplicate-request.

## Acceptance Criteria

- [x] Cancellation tem identidade e vínculo único/canônico com Order.
- [x] Outro usuário não consegue criar ou consultar o processo.
- [x] Requisições duplicadas não criam processos paralelos.
- [x] API e dados refletem apenas estados aprovados.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite e testes aplicáveis aprovados.
- [x] Migrations, contratos e segurança validados quando aplicável.
- [x] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Migration e testes de persistência/API/ownership; contrato documentado.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.

## Reavaliação do backlog — 2026-10-27

Classificação A/B/G. Order Alignment 5/5 DONE; 008/009/010 DECIDED. Phase 6 §1, FR-002, BR-002–007/027, ADR-001 e contrato técnico derivado bastam aos quatro AC. Nenhuma transição material ausente no escopo; runtime/AC/DoD ainda não executados. [Checkpoint e evidência](../../../../../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md). Escopo, AC e DoD preservados; nenhuma Sprint atribuída e nenhuma implementação realizada.

[Contrato técnico derivado](../../../../../03-architecture/cancellation-contract.md).

## Sprint 12 — reconciliação, 2026-11-04

Sprint 12: fundação implementada, quatro AC e cinco DoD verificados; efeitos e consumidores continuam fora do escopo. [Evidência AC/DoD e validações](../../../../../../support/evidence/testing/sprint-12-foundations.md). [Sprint 12](../../../../sprints/sprint-12.md). Anotações anteriores sem implementação são históricas. RELEASE NOT READY; Phase 18 não executada.
