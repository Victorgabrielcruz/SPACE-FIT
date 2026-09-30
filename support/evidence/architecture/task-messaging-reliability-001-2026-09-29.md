# TASK-MESSAGING-RELIABILITY-001 — Evidência da matriz de publicação (Sprint 5 / Phase 16)

## Baseline e escopo

- Data: 2026-09-29; branch `feat/sprint-04`; SHA de código inspecionado `19c3ab325a55088a783a22dd36b0ed243886440c`, igual a upstream/origin antes das alterações documentais; working tree inicial limpa.
- Sprint 5 publicada com somente a Issue #121, `Open / Ready / Sprint 5` antes da execução; 79 Tasks: 11 Done, 1 Ready, 15 Ready with open dependencies, 52 Blocked. Sprints 1–4 concluídas: 5/5, 3/3, 1/1, 2/2.
- Objetivo aprovado: matriz crítica revisada e rastreável com boundary, mecanismo único, responsáveis e duplicação/falha/recuperação por publicação. Esta Task é **somente documental/arquitetural**. Não modifica publisher, listener, transporte, migration, API, worker, provider ou configuração funcional.
- Fontes de autoridade: [Task canônica](../../../docs/09-management/implementation/epics/EPIC-MESSAGING-RELIABILITY/tasks/TASK-MESSAGING-RELIABILITY-001-define-publication-delivery-matrix.md), [ADR-004](../../../docs/03-architecture/adr/ADR-004-durable-event-delivery-boundaries.md), [PEND-TECH-010 DECIDED e matriz revisada](../../../docs/03-architecture/event-publication-decisions.md), [Sprint Plan 05](../../../docs/09-management/sprints/sprint-05.md), [event catalog](../../../docs/03-architecture/events.md), [Messaging](../../../docs/03-architecture/messaging.md), [NFR-001/003/004/007/013](../../../docs/02-requirements/non-functional-requirements.md), [BR-007/010–012/027](../../../docs/02-requirements/business-rules.md), Task index, Epic e specs 002–005, Order002, Notification001, `CONF-011`, `RISK-ARCH-001`, PENDs e proposta de cleanup.

## Método e inventário

`graphify query` localizou a comunidade de Messaging; `graphify path` ligou `RegisterCustomerAccount → BusinessMessagePublisher ← TransactionalBusinessMessagePublisher` e `PaymentApprovedEvent ← OrderPaymentEventListener`; `graphify explain ReliableCatalogEventPublisher` apontou os métodos de publicação. Depois foi feita inspeção direta de **todos os usos de `publishEvent`, `messages.publish`, `events.publish`, `@ApplicationModuleListener`, `@TransactionalEventListener` e `MessageHandler`** no backend. As migrations `messaging/V202609021530__messaging_create_reliability_tables.sql` e `order/V202609131310__order_payment_events.sql`, `application.properties`, `application-aws.properties` e `infra/aws/spacefit-messaging.yaml` foram lidos diretamente. O grafo não extrai AST de 43 arquivos SQL; ausência de nó SQL não foi interpretada como ausência de migration.

A [tabela individual da matriz](../../../docs/03-architecture/event-publication-decisions.md#inventário-verificado-para-messaging-reliability-001) contém **19 tipos/publicações efetivamente emitidos**: três registration; `CustomerCreated`; quatro Payment facts; `payment.attempt-requested`; quatro Catalog facts de Product/Stock; dois delete facts; duas invalidações de cache; e dois facts de reserva/liberação de estoque. Para cada linha registra payload, produtor/transação, consumer/boundary, mecanismo atual→canônico, status, identidade/ordering, retry, dedup, DLQ, recovery, sinal, owner e fonte direta. O inventário amplo de publicações futuras permanece em tabela separada como `APPROVED BUT NOT IMPLEMENTED`, `RESERVED`, `CONFLICTING` ou `PENDING`, sem fingir emissor/handler atual. `OrderConfirmed` antigo não acompanha o lifecycle `IN_PREPARATION`; `PaymentRefunded` e Refund ainda não estão implementados.

## Conclusões por boundary e mecanismo

| Grupo | Implementação verificada | Decisão canônica | Classificação e trabalho posterior |
| --- | --- | --- | --- |
| Identity→Customer request e Customer→Identity success/failure | `BusinessMessagePublisher` grava outbox; transporte local invoca handlers internos ou profile AWS envia SNS/SQS. `processed_message` tem `(consumer_name,event_id)`. | Interno, Registry para as três publicações, um mecanismo por efeito. | **MIGRATION REQUIRED**, `MESSAGING-RELIABILITY-002`; drenar/preservar outbox, SQS e mensagens em trânsito sem reemitir ou duplicar Customer/outcome. |
| PaymentApproved/Rejected→Order | `SpringPaymentEventPublisher` em transação; `OrderPaymentEventListener` usa `@ApplicationModuleListener`; `event_publication` persistido; Order trava, valida Payment/reserva e evita reaplicar terminal. | Interno, Registry. | **ALIGNED no mecanismo**; testes de replay existentes, sem declarar transporte/staging validado. |
| `payment.attempt-requested`→worker/provider | PaymentAttempt + outbox na transação; handler valida payload; worker usa `attemptId`/status/lock, provider idempotency key e recovery por lookup/scan. | Transporte externo distinto, outbox. | **ALIGNED no mecanismo**, sem provider real/E2E; claim/lease/inbox comum ainda gap de 003. |
| Catalog→Reporting/Notification previstos | `ProductCreated/Activated/Deactivated` e `StockChanged` usam outbox; nenhum handler de Reporting/Notification no backend; local pode marcar PUBLISHED sem consumo de negócio. | Módulos internos usam Registry se reação aprovada; eventual provedor externo é efeito separado. | **MIGRATION REQUIRED / consumers INCOMPLETE**; preservar rows in-flight e definir projeção/versão/recuperação na capability apropriada. |
| Catalog delete→Storefront Content | `CategoryDeleted`/`ProductDeleted` publicados afterCommit sem Registry; listeners alteram vínculos persistidos. | Obrigação interna durável via Registry. | **MIGRATION REQUIRED**; idempotência, retry/restart e reconciliação de links órfãos não provados; atribuição de implementação ainda precisa decomposição aprovada. A combinação de publish em `afterCommit` e listener `AFTER_COMMIT` não tem teste integrado de entrega, portanto nem sua execução efetiva foi declarada verificada. |
| Cache Home | `CategoriesChanged` e `StorefrontHomeContentChanged` invalidam cache em memória; TTL/rebuild no cache. | Política leve permitida para dado completamente derivável. | **ALIGNED com exceção de cache**; perda pode manter dado stale até TTL. Não substitui limpeza de vínculos persistidos. |
| Sem consumer | `CustomerCreated`, `PaymentCreated/Cancelled`, `StockReserved/Released` são emitidos, mas não há listener de negócio ativo localizado. | Sem obrigação downstream aprovada; não criar Registry/outbox por inferência. | **INCOMPLETE/RESERVED** para reação futura. Persistência do agregado não prova delivery de outro efeito. |

O inventário de publishers não encontrou a **mesma publicação** atualmente enviada simultaneamente por Registry e outbox. Isso é uma constatação estática do HEAD, não prova runtime universal nem elimina risco de redelivery, concorrência ou migração. Um fato interno que posteriormente gera uma intenção externa deve ser modelado como **duas publicações distintas**, cada qual com seu próprio ID/estado/mecanismo.

## Retry, dedup, DLQ, recovery e ownership

`OutboxDispatcher` busca `PENDING/FAILED` por horário/lote, envia e marca `PUBLISHED` ou `FAILED`, com retry derivado de `spacefit.messaging.retry-delay` (default 5 s) e multiplicador até 12; não há limite de tentativas, claim ou lease de lote. `MessageHandlerInvoker` faz `existsById` **antes** do handler e só então grava `processed_message` na mesma transação; não faz claim atômico pré-handler como requer ADR-004. O transporte local ignora mensagens sem handler. O poller AWS não confirma mensagem com erro; o template possui DLQ após cinco recebimentos para registration, Reporting e Payment, sem prova de recursos provisionados, alarmes/redrive operacional ou ordem global. Payment tem controles adicionais próprios de Attempt, mas não corrige a primitiva comum.

Registry é comprovado para `PaymentApproved/Rejected`: configuração `republish-outstanding-events-on-restart=true` e migration `event_publication`; DLQ SQS não se aplica a esse efeito interno. Delete facts e caches não usam Registry hoje. Papéis funcionais decididos: **Owner / Technical Operator** investiga, autoriza replay/redrive e reconcilia registration, Payment/Order, Catalog/Storefront e futuros Refund/Notification; produtores, consumers e Messaging respondem tecnicamente pelos respectivos estados/transportes. Não há pessoa fixa. `PEND-OPS-001` mantém thresholds/alertas finais; `PEND-TECH-006` mantém semântica Refund; `PEND-INFRA-001` mantém ambiente alvo. Observabilidade atual cobre alguns logs de falha e sinais Payment; métricas de idade, stuck, lease, projection divergence e runbooks por publicação ainda são trabalho de 004/Operations.

### Atribuição de gaps

- `MESSAGING-RELIABILITY-002`: migrar os três tipos registration para Registry, preservar filas/rows em trânsito, idempotência e recovery.
- `MESSAGING-RELIABILITY-003`: claim/lease outbox, claim de inbox antes de handler, retry/poison e concorrência externa; Refund mantém `PEND-TECH-006`.
- `MESSAGING-RELIABILITY-004`: DLQ, redrive, runbook, métricas e validação operacional; depende de 003, infraestrutura e `PEND-OPS-001`.
- `MESSAGING-RELIABILITY-005`: provar mecanismo único, crash/restart/redelivery/duplicatas em ambientes autorizados; não foi executada aqui.
- Catalog→Storefront persistido e Catalog→Reporting: o backlog atual não atribui explicitamente toda a migração/consumer; requer decomposição/autoridade em planejamento futuro, sem criar Task ou alterar Sprint nesta execução.
- Retenção de publicações concluídas do Registry: decisão de Q3 exige cleanup seguro e configurável, mas o [rascunho de Task](../../drafts/messaging/completed-registry-publications-cleanup-task-proposal.md) continua **PROPOSED**, sem ID/Issue/Sprint. Prazo concreto `PEND-DATA-001`, frequência/alertas `PEND-OPS-001`, backup `PEND-OPS-002`; preferir API oficial Spring Modulith, jamais remover incompletas/recovery. Não é escopo de 001.

## Verificações e testes proporcionais

1. Busca estática completa de publishers/listeners/handlers; inspeção de código, contratos, configs, IaC e SQL, incluindo ausência de package runtime Reporting/Notification. Grafo usado como navegação, detalhes confirmados em fonte.
2. Tentativa `code/back/spacefit/.\mvnw.cmd -Dtest=... test`: wrapper PowerShell local falhou antes do Maven (`Cannot start maven from wrapper`); **zero testes iniciados**.
3. Repetição com Maven 3.9.16 instalado e o filtro focal de sete classes: primeira execução no sandbox parou antes de teste por Maven Central indisponível (`spring-boot-starter-parent:4.1.1`); não é failure funcional. O mesmo comando, com acesso necessário, terminou **exit code 0, BUILD SUCCESS, 18 tests, 0 failures, 0 errors, 0 skipped**, 19.159 s. Comando: `mvn.cmd -Dtest=EventEnvelopeTest,MessagingPropertiesTest,MessageHandlerInvokerTest,TransactionalBusinessMessagePublisherTest,ReliableCatalogEventPublisherTest,PaymentEventPublicationTest,SpringPaymentEventPublisherTest test`. Java compile `release 21`. Sete XML em `code/back/spacefit/target/surefire-reports/TEST-*.xml` foram somados diretamente (4+2+2+1+2+4+3=18; 0/0/0). Os testes cobrem contrato do envelope, configuração, publisher/outbox, invocação idempotente sequencial, Catalog e publicação Payment; **não** provam claim concorrente, Catalog delete Registry, provisioning AWS, redrive/restart universal ou E2E.
4. Não foi executada suíte integral nesta Task documental; a última baseline integral anterior da Sprint 4 era 600/0/0/0, em outro SHA. Nenhum teste foi removido, desabilitado ou alterado. Nenhuma chamada externa a provider, cobrança, deploy ou staging ocorreu.

## Acceptance Criteria — avaliação individual

| Critério da Task | Resultado | Evidência |
| --- | --- | --- |
| Toda publicação crítica tem classificação/owner | **PASS** | 19 linhas verificadas no inventário; por linha boundary, produtor, consumidor, papel funcional e fontes; contratos sem consumer explicitamente reservados. |
| Nenhuma publicação usa dupla entrega sem decisão | **PASS** | Mecanismo canônico único por efeito crítico na matriz; busca de todos os publishers/listeners não encontrou dupla emissão R+O do mesmo efeito atual; divergências O/A→R classificadas como migração, sem mascarar risco de transição. |
| Retry/DLQ/recovery explícitos | **PASS** | Tabela por publicação distingue política atual, destino, gaps, DLQ aplicável, estado fonte, reconciliação e Owner / Technical Operator; números operacionais não decididos ficam em PEND. |
| PEND-TECH-010 atualizado sem suposição | **PASS** | Q1–Q4 já estavam DECIDED pelo owner; documento canônico foi reconciliado publicação por publicação sem reabrir decisão, alterar status do PEND ou escolher provider/threshold. |

## Definition of Done — avaliação individual

| Item da Task | Resultado | Evidência / limite |
| --- | --- | --- |
| Escopo aprovado implementado sem ampliar decisões pendentes | **PASS** | Revisão/inventário/matriz documentais; nenhum código, migration, cleanup, nova Task ou política numérica. |
| Critérios e testes aplicáveis aprovados | **PASS** | Quatro AC acima; 18 testes focais verdes e consistency review. Provas de implementação futura não pertencem à 001. |
| Migrations, contratos e segurança validados quando aplicável | **PASS** | SQL existente `outbound_message`, `processed_message`, `event_publication` verificado; contratos/payloads inspecionados; PII do cadastro identificada, nenhum segredo colocado em evidência. Migration/API nova: **NOT APPLICABLE**. |
| Documentação/rastreabilidade atualizadas e Graphify após código | **PASS** | Matriz, Task, task-index, Epic, Sprint Plan, dependentes e testing-strategy atualizados; `graphify update .` após documentação. Código não mudou, logo cláusula *após código* é **NOT APPLICABLE**. |
| Evidência preservada e nenhum blocker oculto | **PASS** | Este registro explicita gaps técnicos, PENDs, runtime não verificado, `CONF-011` e `RISK-ARCH-001` abertos. |

## Conflito, risco, backlog e conclusão

`CONF-011` permanece **PARCIALMENTE ALINHADO / OPEN**: ADR/owner/matriz estão alinhados, mas registration e Catalog→Reporting ainda usam outbox interno e Catalog delete não tem Registry; fechamento exige migrações compatíveis e testes. `RISK-ARCH-001` permanece **OPEN**: mecanismo único arquitetural reduz ambiguidade, mas não prova concorrência, redelivery, restart, claim, migração in-flight ou operação. Nenhum PEND/risco foi fechado. Phase 18 histórica continua **RELEASE NOT READY**.

Resultado da 001: **DONE documental**. Backlog após conclusão: 79 Tasks, **12 Done, 2 Ready, 14 Ready with open dependencies, 51 Blocked**. Mudanças apenas: `MESSAGING-RELIABILITY-001` Ready→Done; `MESSAGING-RELIABILITY-002` Blocked→Ready (001 e QG-002 Done); `ORDER-ALIGNMENT-002` Ready with open dependencies→Ready (Order001 e matriz001 Done). `MESSAGING-RELIABILITY-003` permanece Blocked por `PEND-TECH-006` no escopo Refund, `004/005` por HARDs/infra/operação, `NOTIFICATION-001` por `PEND-TECH-003`. Nenhuma dessas Tasks foi executada ou adicionada à Sprint 5. Sprint Review formal pertence à Phase 17.
