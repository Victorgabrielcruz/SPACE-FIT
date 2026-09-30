# Sprint 05 — Contrato verificável de entrega de publicações

## Status

`COMPLETED — PHASE 17 RECONCILED`. A [view Sprint 5 — Execution](https://github.com/users/Victorgabrielcruz/projects/5/views/15) contém somente [TASK-MESSAGING-RELIABILITY-001](../implementation/epics/EPIC-MESSAGING-RELIABILITY/tasks/TASK-MESSAGING-RELIABILITY-001-define-publication-delivery-matrix.md) / [Issue #121](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/121), `Closed as completed / Done / Sprint 5`. O Project é o controle de execução; a especificação da Task permanece a fonte de escopo, Acceptance Criteria e Definition of Done. A [Phase 17](../../../support/evidence/testing/phase-17-sprint-05-2026-09-29.md) revisou a Sprint sem alterar o escopo committed. Não há duração, capacidade quantitativa ou assignee definidos.

## Sprint Goal

Obter uma matriz de entrega crítica revisada e rastreável, que atribua a cada publicação conhecida um boundary e mecanismo canônico únicos, responsabilidades e tratamento explícito de duplicação, falha e recuperação, para orientar as migrações e validações posteriores sem declarar que elas já ocorreram.

## Scope e Task committed

| Ordem | Task | Resultado verificável |
| --- | --- | --- |
| 1 | `TASK-MESSAGING-RELIABILITY-001` / #121 | Inventário e matriz reconciliados com [ADR-004](../../03-architecture/adr/ADR-004-durable-event-delivery-boundaries.md) e [PEND-TECH-010 DECIDED](../../03-architecture/event-publication-decisions.md); owners, payload mínimo, idempotência, retry, DLQ quando aplicável, ordering e recovery explícitos por publicação; contratos atuais/futuros distinguidos e evidência de revisão preservada. |

Esta é a única Task plenamente `READY` entre 79 especificações. Nenhuma Task `READY WITH OPEN DEPENDENCIES`, `BLOCKED` ou proposta foi committed. A Sprint 5 é pequena por causa da fronteira real de dependências, não por velocity presumida.

## Dependências e critérios de entrada

- `PEND-TECH-010` foi decidido pelo owner: Identity↔Customer, Reporting/Notification e obrigação persistida Catalog→Storefront Content usam Spring Modulith Registry quando internos; transporte realmente externo usa publicação distinta e outbox. Um efeito tem um mecanismo. `ADR-004` permanece aceito.
- `QUALITY-GATE-002` está Done, e não há predecessor HARD aberto de `MESSAGING-RELIABILITY-001`. Issue #121 e Project estão `Ready`. O estado inicial da Task é documental: a matriz aprovada existe, mas seu inventário, políticas por publicação, AC, DoD e evidência própria ainda exigem revisão.
- Eventos futuros dependem de seus Epics de capability e devem ser marcados como reservados ou não implementados, sem contrato inventado. `PEND-TECH-006` continua específico de Refund; `PEND-OPS-001` governa parâmetros/alertas; `PEND-DATA-001` governa retenção temporal. Não são autorização para fixar números nesta Sprint.

## Ordem técnica e preparação para Phase 16

1. Reler a Task, `ADR-004`, a matriz decidida, `CONF-011`, `RISK-ARCH-001` e os PENDs; usar `graphify query/path/explain` e confirmar detalhes no código e nas migrations SQL diretamente quando necessário.
2. Confrontar cada linha da matriz com produtores, transação de origem, listeners/handlers, consumidores e boundary real. Superfícies prováveis de inspeção: `RegisterCustomerAccount`, handlers de registration em Customer/Identity, `ReliableCatalogEventPublisher`, listeners de exclusão em Storefront Content, eventos Payment→Order, `BusinessMessagePublisher`, outbox/dispatcher/inbox e configuração de transporte. Não modificar esses componentes dentro da Task documental.
3. Separar publicação interna de eventual efeito externo posterior; registrar estado `IMPLEMENTED`, `APPROVED BUT NOT IMPLEMENTED`, `PROPOSED` ou `PENDING`. Verificar owner funcional e técnico, payload/PII, identidade de idempotência, retry, DLQ aplicável, ordering, replay, reconciliação e evidência de operação; manter parâmetros pendentes visíveis.
4. Executar revisão de arquitetura/contratos de evento e verificações de consistência de documentação e rastreabilidade. Registrar diferenças entre mecanismo atual e decidido, inclusive mensagens em trânsito. Nenhuma migration ou alteração de código pertence ao escopo da 001; possíveis migrations de compatibilidade e testes de runtime pertencem às Tasks posteriores.
5. Preservar evidência de SHA, fontes, método de revisão, matriz final, inconsistências e limites. Reconciliar Task/Issue/Project somente após AC e DoD comprovados. Atualizar Graphify se a documentação relevante mudar.

## Riscos, PENDs e segurança

`CONF-011` permanece parcialmente alinhado e `RISK-ARCH-001` OPEN: a decisão da matriz não migra Identity↔Customer ou Catalog→Reporting, não torna Catalog→Storefront durável e não prova crash/restart, concorrência ou redelivery. O payload deve minimizar PII e separar credenciais de evidência. `PEND-OPS-001`, `PEND-DATA-001`, `PEND-TECH-006` e os gates de staging, segurança e release permanecem em seus escopos. O [requisito de retenção/limpeza](../../../support/drafts/messaging/completed-registry-publications-cleanup-task-proposal.md) possui somente uma proposta de Task, sem aprovação, ID canônico ou Sprint.

## Validação e evidência esperadas

Validar inventário por fonte direta e Graphify, um mecanismo por publicação, owner e recovery para cada efeito crítico, coerência com ADR/PEND, mínimo de payload e tratamento de eventos ainda não implementados. A evidência deve apontar os contratos e capabilities correspondentes, divergências atuais e decisões/parâmetros ainda pendentes. Os testes previstos pela 001 são revisão de arquitetura/contrato e consistency checks; testes automatizados de crash, redelivery, concorrência, migrations e infraestrutura pertencem à execução de `MESSAGING-RELIABILITY-002–005` ou às Tasks de capability. Não usar teste de integração favorável como substituto da matriz nem afirmar que a implementação já atende ao destino.

## Definition of Done da Sprint

`MESSAGING-RELIABILITY-001` satisfaz individualmente todos os AC/DoD, com matriz e rastreabilidade revisadas, evidência própria, segurança/pending decisions explícitos, Issue/Project reconciliados e Phase 17 posterior. Status `PLANNED` não significa Task Done. Nenhum blocker é fechado por inferência e a [Phase 18 histórica](../release-readiness.md) continua `RELEASE NOT READY`.

## Impacto esperado no backlog

**Somente após** 001 Done: reavaliar `MESSAGING-RELIABILITY-002` e `003` (predecessor HARD 001), `004` (também depende de 003/infra/operação), `005` (também depende de 002/003/004), `ORDER-ALIGNMENT-002` (dependência arquitetural; HARD 001 de Order já Done) e `NOTIFICATION-001` (ainda `PEND-TECH-003`). A conclusão futura não os promove automaticamente nem os adiciona a esta Sprint.

## Results, carry-over e discovered work

Phase 16: `MESSAGING-RELIABILITY-001` concluiu a revisão documental de 19 tipos/publicações implementados ou emitidos e separou efeitos futuros reservados. A [matriz](../../03-architecture/event-publication-decisions.md#inventário-verificado-para-messaging-reliability-001) registra produtor, consumer, transação, payload/identidade, mecanismo atual e canônico, retry, dedup, DLQ, recovery, observabilidade e owner. A [evidência da Task](../../../support/evidence/architecture/task-messaging-reliability-001-2026-09-29.md) classifica cada AC/DoD, os 18 testes focais executados e os limites. **1 committed, 1 DONE, 0 Partial/Blocked** na execução; isso ainda não é a review formal da Sprint. `CONF-011` e `RISK-ARCH-001` seguem abertos. Nenhuma migration ou mudança funcional ocorreu. `MESSAGING-RELIABILITY-002` e `ORDER-ALIGNMENT-002` passaram a READY apenas para planejamento futuro; não entram nesta Sprint. A proposta de cleanup permanece fora do backlog aprovado.

## Phase 17 — Sprint Review & Reconciliation

A [review canônica](../../../support/evidence/testing/phase-17-sprint-05-2026-09-29.md) confirma **1 Task committed, 1 COMPLETED/DONE, 0 PARTIAL, 0 BLOCKED, 0 FAILED VALIDATION** no escopo committed. O Sprint Goal documental foi cumprido; a Sprint 5 está formalmente concluída. A matriz define o destino, mas as migrações e provas operacionais continuam pendentes. O backlog reconciliado contém 79 Tasks: 12 Done, 2 Ready, 14 Ready with open dependencies e 51 Blocked. `CONF-011` e `RISK-ARCH-001` permanecem OPEN; a Phase 18 histórica permanece `RELEASE NOT READY`.

## Fontes

[Task index](../implementation/task-index.md), [Epic Messaging](../implementation/epics/EPIC-MESSAGING-RELIABILITY/overview.md), [matriz decidida](../../03-architecture/event-publication-decisions.md), [Sprint roadmap](sprint-roadmap.md), [PENDs](../pending-decisions.md), [riscos](../risks.md) e [relatório da Phase 15](../../../support/assessments/audit/phase-15-sprint-05-planning-report-2026-09-29.md).
