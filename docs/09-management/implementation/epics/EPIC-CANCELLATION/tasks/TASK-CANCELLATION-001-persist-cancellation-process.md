# TASK-CANCELLATION-001 — Persistir processo e contrato de Cancellation

## Status

READY WITH OPEN DEPENDENCIES

## Priority

CRITICAL

## Parent Epic

EPIC-CANCELLATION

## Objective

Criar o processo durável de Cancellation, com ownership, estado e contrato server-side para cancelamento integral pré-envio.

## Why

FR-002/013 e UC-003 exigem Cancellation próprio; a auditoria confirmou ausência de aggregate, persistência e API.

## Current State

NOT IMPLEMENTED. O status legado `CANCELLED` não representa o processo pós-pagamento canônico.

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

HARD EPIC: EPIC-ORDER-ALIGNMENT. DECISION: PEND-TECH-008/009 afetam conclusão e lock, mas o modelo básico pode iniciar.

## Blocking Conditions

Order Alignment DONE e PEND-TECH-008/009 DECIDED. Permanece contrato completo de estados/resultados por efeito de Cancellation ainda não formalizado: a decisão nova define Completion/notificação e locks, não aprova esses enums/transições. AC exige apenas estados aprovados; manter dependências abertas sem inventar contrato. Jurídico não bloqueia engenharia.

## Implementation Notes

Order mantém autoridade sobre Cancellation; não reutilizar silenciosamente o `CANCELLED` legado de checkout.

## Security Considerations

Ownership/IDOR e autorização server-side são obrigatórios; parâmetros do cliente não determinam valores financeiros.

## Concurrency / Idempotency Considerations

Persistir chave causal única por Order; política de lock final depende de PEND-TECH-009.

## Data / Migration Impact

REQUIRED: tabelas/constraints/indexes aditivos; confirmar SQL diretamente por TD-003.

## API Impact

REQUIRED: contrato autenticado de solicitação/consulta, sem inventar status codes além da documentação aprovada.

## Observability Impact

Auditar criação e transições sem PII desnecessária.

## Testing Expectations

Unit, persistence, migration, API, ownership/IDOR e duplicate-request.

## Acceptance Criteria

- [ ] Cancellation tem identidade e vínculo único/canônico com Order.
- [ ] Outro usuário não consegue criar ou consultar o processo.
- [ ] Requisições duplicadas não criam processos paralelos.
- [ ] API e dados refletem apenas estados aprovados.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Migration e testes de persistência/API/ownership; contrato documentado.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

## Reconciliação owner — 2026-10-27

PEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.
