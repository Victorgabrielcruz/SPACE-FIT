# Sprint 06 — Migração segura do cadastro Identity ↔ Customer

## Status

`COMPLETED — PHASE 17 RECONCILED`. A [view Sprint 6 — Execution](https://github.com/users/Victorgabrielcruz/projects/5/views/16) contém exclusivamente `TASK-MESSAGING-RELIABILITY-002` / [Issue #122](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/122). A execução e seus AC/DoD estão na [evidência da Task](../../../support/evidence/messaging/task-messaging-reliability-002-2026-09-29.md); a [review canônica da Phase 17](../../../support/evidence/testing/phase-17-sprint-06-2026-09-30.md) confirmou o Goal e concluiu formalmente a Sprint em 2026-09-30. [Evidência do planning](../../../support/assessments/audit/phase-15-sprint-06-planning-report-2026-09-29.md).

## Sprint Goal

Migrar com segurança as três publicações internas do cadastro Identity ↔ Customer para o Spring Modulith Registry, preservando o processamento e a reconciliação das mensagens legadas em trânsito, sem perda ou duplicação do efeito de negócio.

## Scope e Task committed

| Ordem | Task | Resultado verificável |
| --- | --- | --- |
| 1 | [TASK-MESSAGING-RELIABILITY-002](../implementation/epics/EPIC-MESSAGING-RELIABILITY/tasks/TASK-MESSAGING-RELIABILITY-002-realign-identity-customer-event.md) / #122 | `identity.customer-registration-requested`, `customer.registered` e `customer.registration-failed` usam Registry como mecanismo primário interno; o legado outbox/local ou SNS/SQS é drenado/reconciliado com deduplicação e evidência de retry, restart e recovery. |

`ORDER-ALIGNMENT-002` / #137 permanece Open, Ready e sem Sprint. Não existe HARD/SOFT entre as duas Tasks. O compromisso único concentra revisão, cutover e testes de um fluxo com PII e estado distribuído em dois módulos; a alternativa de executar ambas não tem evidência de capacidade para duas mudanças críticas independentes. Nenhuma Task com gate aberto foi committed.

## Dependências e critérios de entrada

`MESSAGING-RELIABILITY-001` e `QUALITY-GATE-002` estão Done. `ADR-004` e `PEND-TECH-010` decidiram: publicação interna durável usa Registry; publicação verdadeiramente externa usa outbox transacional e transporte externo apropriado; um efeito tem mecanismo único. Identity ↔ Customer é interno ao monólito modular. `PEND-DATA-001` não impede a migração, pois esta não elimina linhas legadas; ele impede fixar prazo de retenção/cleanup. `PEND-OPS-001/002` e `PEND-TECH-006` conservam seus próprios escopos. `CONF-011` e `RISK-ARCH-001` permanecem Open.

## Ordem técnica e plano para a futura Phase 16

1. Confirmar no SHA de execução os produtores e handlers das três publicações, payloads, perfis local/aws, tabelas `messaging.outbound_message`, `messaging.processed_message` e `event_publication`, além das filas/assinaturas. Registrar contagem e estados históricos antes do cutover. Não inferir ausência de SQL a partir do Graphify (TD-003).
2. Definir e revisar uma estratégia de compatibilidade verificável: parar novos registros no mecanismo antigo em ponto transacional claro; manter consumidores legados suficientes para drenar/reconciliar `PENDING`, `FAILED`, `PUBLISHED` e mensagens SQS em trânsito; correlacionar por evento e obrigação de cadastro (`userId`) entre caminhos; impedir que outcomes de sucesso e falha incompatíveis alterem o mesmo User. Não publicar o mesmo efeito novo pelos dois mecanismos sem proteção.
3. Migrar produção, consumo e outcome para Registry sem perder atomicidade entre mudança de estado e publicação. Manter a constraint única de Customer por `userId`, guardas de estado de User, payload mínimo, correlation e logs sem PII. Definir rollback/replay a partir dos estados persistidos e demonstrar que reativar o caminho antigo não duplica o efeito.
4. Testar local e integração com PostgreSQL: publicação/commit, rollback, duplicata, concorrência, redelivery, falha entre etapas, restart com publicação incompleta, mensagens antigas pendentes/enviadas/processadas/em fila e coexistência controlada durante cutover. Verificar não duplicação de Customer, conclusão/falha correta de Identity, reconciliação sem órfãos e um mecanismo primário por efeito.
5. Executar suíte backend integral porque a migração cruza Identity, Customer, mensageria, persistência e perfis; executar validações de configuração/contrato aplicáveis. Frontend typecheck apenas se contrato consumido mudar; nenhum contrato público deve mudar sem justificativa. Atualizar catálogo/matriz, segurança, evidência, Graphify e Issue/Project somente após AC/DoD.

## Segurança, concorrência, rollback e recovery

`fullName` e `phone` estão no payload de solicitação; `userId`, `customerId` e correlation nos resultados. Verificar persistência em JSONB/Registry/SNS/SQS, redigir logs sem payload/PII, controlar acesso operacional e evitar exportação indevida. A constraint `uk_customer_user_id` e a idempotência de Customer por `userId` ajudam, mas o `processed_message` atual deduplica apenas `(consumer_name,event_id)` e não coordena IDs novos do Registry. O tratamento cross-path deve ser provado. Preservar dados necessários para retry/recovery; não executar cleanup nem decidir retenção nesta Sprint.

## Definition of Done da Sprint

Phase 16 deve comprovar todos os AC/DoD da Task com testes e evidência de cutover/replay/restart, ausência de obrigações órfãs, mecanismo primário único, segurança/PII e documentação alinhada; Issue/Project reconciliados; Phase 17 revisada posteriormente. O resultado da Task consta na evidência de execução. A Phase 18 histórica continua `RELEASE NOT READY`.

## Impacto condicional no backlog

Se a 002 futuramente ficar Done, reavaliar `MESSAGING-RELIABILITY-005`, que ainda requer `003`, `004`, `QUALITY-GATE-004` e capabilities. `003` continua bloqueada por `PEND-TECH-006`; `004` por `003`, infraestrutura/operação e `PEND-OPS-001`. `NOTIFICATION-001` conserva `PEND-TECH-003`. Nenhuma dessas Tasks se torna Ready pelo planning.

## Results, carry-over e discovered work

Phase 16 executou somente `MESSAGING-RELIABILITY-002`, **DONE — AC 4/4 PASS e DoD 5/5 PASS**: 1 Task committed / 1 Done / 0 Partial ou Blocked. Novos registros usam Registry JDBC, mensagens antigas seguem o transporte/outbox de compatibilidade, e `userId` protege o efeito de negócio entre caminhos. Os testes de PostgreSQL cobrem falha, restart, replay, concorrência e outcome tardio; a regressão backend integral terminou 608/0/0/0, `BUILD SUCCESS`. Comandos e resultados estão na [evidência](../../../support/evidence/messaging/task-messaging-reliability-002-2026-09-29.md). A Phase 17 confirmou independentemente o resultado e concluiu formalmente a Sprint; a evidência original da Phase 16 permanece preservada. A proposta de cleanup em `support/drafts/messaging/completed-registry-publications-cleanup-task-proposal.md` permanece `PROPOSED`, sem Task, Issue ou Sprint.

## Phase 17 — Sprint Review & Reconciliation

A [review canônica](../../../support/evidence/testing/phase-17-sprint-06-2026-09-30.md) confrontou Task, código, SQL/configuração, testes e logs existentes, Git, Graphify e Project. Resultado: **1 committed, 1 COMPLETED/DONE, 0 PARTIAL, 0 BLOCKED, 0 FAILED VALIDATION**, AC 4/4 PASS e DoD 5/5 PASS. O Goal foi cumprido no boundary Identity↔Customer: Registry primário para novos efeitos, legado reconciliável e proteção por `userId`. Restart de contexto PostgreSQL não prova deployment operacional; Catalog, claim/lease/inbox globais, operação e retenção continuam trabalhos futuros. Não houve nova execução de testes nem alteração funcional nesta review.

Sem desvio de escopo, carry-over de Task, nova Task, bug/blocker novo ou PEND decidido nesta Phase. `CONF-011` e `RISK-ARCH-001` permanecem OPEN. Backlog confirmado: **79 Tasks, 13 Done, 1 Ready, 14 Ready with open dependencies, 51 Blocked**; nenhum estado adicional mudou na review. #137 permanece Open/Ready/sem Sprint. Sprints 1–5 intactas; Phase 18 histórica `RELEASE NOT READY`. A próxima fase é reentrada na Phase 15 para planejamento futuro em autorização própria; ela não foi executada.

## Fontes

[Task index](../implementation/task-index.md), [Sprint 5](sprint-05.md), [matriz de publicação](../../03-architecture/event-publication-decisions.md), [ADR-004](../../03-architecture/adr/ADR-004-durable-event-delivery-boundaries.md), [roadmap](sprint-roadmap.md) e [relatório de planning](../../../support/assessments/audit/phase-15-sprint-06-planning-report-2026-09-29.md).
