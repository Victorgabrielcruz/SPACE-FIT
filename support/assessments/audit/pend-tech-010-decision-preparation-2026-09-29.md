# PEND-TECH-010 — Preparação da decisão sobre publicações e entrega

**Estado:** PROPOSED / PENDING OWNER DECISION. Este documento é evidência de investigação e proposta para decisão; não executa `MESSAGING-RELIABILITY-001`, não altera o PEND nem aprova contratos futuros. Fotografia do HEAD `5469971d76399eb9f3f30a1c6ada811996646e56`, em 2026-09-29.

## Executive Summary

O [ADR-004](../../../docs/03-architecture/adr/ADR-004-durable-event-delivery-boundaries.md) já decide o mecanismo por *boundary*: Spring Modulith Event Publication Registry para efeito durável interno; outbox transacional para transporte externo; uma publicação, um mecanismo. Falta aplicar a regra aos fluxos concretos e aprovar responsáveis e recuperação. No código, Payment → Order usa Modulith; Identity ↔ Customer usa outbox/SNS/SQS embora os dois consumidores sejam módulos do mesmo processo; a mesma publicação não foi encontrada nos dois mecanismos. Há ainda eventos internos `afterCommit` sem registro durável, uma inbox com verificação antes do handler e gravação depois, e uma outbox sem claim de dispatcher. O template AWS declara DLQs de registration/reporting/payment, mas não há evidência de provisionamento, Notification queue ou operação de redrive.

A matriz abaixo distingue **IMPLEMENTED**, **APPROVED BUT NOT IMPLEMENTED**, **PROPOSED** e **PENDING**. Recomendações de classificação são **PROPOSED** até resposta do owner. Mensagem interna que solicita, em passo posterior, um envio externo são **duas publicações e dois efeitos**: o evento interno não precisa ser simultaneamente externalizado; a intenção de envio externo precisa de identidade, estado e outbox próprios. `PEND-TECH-010`, `CONF-011` e `RISK-ARCH-001` continuam abertos.

Baseline: branch `feat/sprint-04`, upstream `origin/feat/sprint-04`, HEAD local, upstream e `git ls-remote` iguais ao SHA acima; working tree inicialmente limpa. [Task index](../../../docs/09-management/implementation/task-index.md) e Project `Phase 13 — Execution` concordam em **79 Tasks únicas: 11 Done, 0 Ready, 16 Ready with open dependencies, 52 Blocked**. Não existe Sprint 5 (nem plano nem view). A [Phase 18 histórica](../../../docs/09-management/release-readiness.md) permanece **RELEASE NOT READY**. Nenhum teste de aplicação ou chamada externa foi executado nesta análise.

## Existing Accepted Architecture

- **DECIDED:** [ADR-004](../../../docs/03-architecture/adr/ADR-004-durable-event-delivery-boundaries.md) define Modulith Registry para publicação interna durável, outbox para transporte externo, um mecanismo por publicação, claim atômico na inbox e efeito idempotente sob entrega pelo menos uma vez.
- **DECIDED/documentado:** [messaging.md](../../../docs/03-architecture/messaging.md) prevê SNS Standard, filas SQS Standard, `eventId`/`correlationId`, deduplicação por consumidor, cinco receives e DLQ por fila ativa; o [catálogo de eventos](../../../docs/03-architecture/events.md) inclui contratos atuais, reservados e alguns dependentes do antigo Order. Documentar não comprova provisionamento ou handler.
- **A confirmar em cada publicação:** destino realmente externo, criticidade, identidade de deduplicação, ordem por agregado quando exigida, tratamento de mensagem venenosa, replay seguro e owner operacional. Nenhuma alternativa global rejeitada pelo ADR-004 volta a ser opção.

## Current Implementation

1. `RegisterCustomerAccount.register` grava `User` pendente e `identity.customer-registration-requested` na mesma transação via `BusinessMessagePublisher`; `CustomerRegistrationRequestedHandler` grava Customer e emite `customer.registered` **ou** `customer.registration-failed`; `CustomerRegistrationOutcomeHandler` conclui/falha o User. `CustomerRegistrationService` deduplica por `userId`. O transporte local é em processo e o profile `aws` publica o envelope em SNS e consome via SQS. Isso é tecnicamente uma travessia de broker, mas os produtores/consumidores de negócio são módulos do mesmo monólito. Não há terceiro externo identificado para essas três mensagens.
2. `PaymentApplicationService.queueAttempt` grava PaymentAttempt e `payment.attempt-requested` na outbox na mesma transação. `PaymentAttemptRequestedHandler` serve transporte local/AWS. A tentativa tem `(paymentId, clientRequestId)` para replay, provider persistido e `attemptId` para idempotência no provider; `RecoverMercadoPagoAttempts` procura tentativas envelhecidas mesmo sem mensagem original. O webhook/lookup é outra entrada que reconcilia a mesma tentativa. **O envio ao Mercado Pago não é uma segunda publicação do evento PaymentApproved.**
3. `SpringPaymentEventPublisher` exige transação e publica antes do commit; `OrderPaymentEventListener` usa `@ApplicationModuleListener` para `PaymentApprovedEvent` e `PaymentRejectedEvent`. A tabela `event_publication` existe e `spring.modulith.events.republish-outstanding-events-on-restart=true`. `OrderPaymentEventService` trava Order, confere Payment autoritativo, ignora replay aplicado, consome ou libera reserva, e grava `IN_PREPARATION` ou `CANCELLED`. Não há outbox para esses **mesmos** eventos. CounterSale é ignorada pelo listener de Order.
4. `ReliableCatalogEventPublisher` envia `ProductCreated`, `ProductActivated`, `ProductDeactivated` e `StockChanged` à outbox, mas envia `CategoriesChanged`, `CategoryDeleted`, `ProductDeleted`, `StockReserved` e `StockReleased` por `ApplicationEventPublisher` adiado para `afterCommit`. Os três primeiros efeitos internos de Category/Product têm listeners Storefront Content; delete remove vínculos persistidos, categories-changed invalida cache. Os eventos de reserva não têm listener ativo identificado. `CustomerCreatedEvent` também é publicado só após commit, sem listener ativo. `PaymentCreatedEvent` e `PaymentCancelledEvent` são publicados internamente, mas não foi encontrado listener ativo; a afirmação do catálogo sobre handler Fake de `PaymentCreated` não foi comprovada no HEAD.
5. `OutboxDispatcher` seleciona PENDING/FAILED ordenado e envia, depois marca PUBLISHED ou FAILED; retry configurável (default 5 s, multiplicado por tentativas, sem máximo no código). Não há claim/lease de lote no dispatcher. `MessageHandlerInvoker` faz `existsById`, chama o handler e só então `saveAndFlush` de `processed_message` na transação. O índice único protege o commit, mas o código **não** implementa o claim atômico pré-handler requerido pelo ADR-004; efeitos externos no handler exigem prova adicional. O poller SQS faz ACK após sucesso, deixa falha sem ACK. `LocalMessageTransport` marca como entregue inclusive mensagem sem consumidor local: isso não comprova efeito de Reporting/Notification.
6. O [template AWS](../../../infra/aws/spacefit-messaging.yaml) declara subscriptions Identity, Customer, Reporting (apenas Catalog) e Payment, com DLQs; não declara fila/subscription Notification nem filtros Order/Sales no Reporting. [events.md](../../../docs/03-architecture/events.md) e [messaging.md](../../../docs/03-architecture/messaging.md) descrevem parte dessa topologia como alvo. Não há prova de recursos provisionados. Migrations SQL de `messaging.outbound_message`, `messaging.processed_message` e `event_publication` foram verificadas diretamente, pois Graphify não extrai SQL sem parser.

### Convenções da matriz

`I` = efeito interno; `E` = transporte além do processo, ou chamada a provedor externo após intenção persistida; `R` = contrato reservado. `M` = Modulith Registry; `O` = outbox; `A` = Spring event comum afterCommit (não é Registry); `—` = ausência de publicação/consumidor. `SQS5` = redrive no template após cinco receives, **não** infraestrutura validada; `reg` = publicação incompleta reapresentável no restart; `BD` = deduplicação pelo estado de negócio; `PM` = tabela `processed_message`. Para `O`, retry atual é `OutboxDispatcher` ilimitado; para `A`, não há retry/recovery durável. **A recomendação de M/O por linha é PROPOSED.**

## Publication Inventory

| Publicação / status | Producer e transação de origem | Consumidor e boundary | Criticidade; perda / duplicação; ordem | Estado relacionado; evidência |
| --- | --- | --- | --- | --- |
| `identity.customer-registration-requested` **IMPLEMENTED** | Identity `RegisterCustomerAccount.register`, mesma transação de User PENDING | Customer handler, I sem runtime separado comprovado | Alta: User preso em PENDING / Customer duplicado; por `userId` | User registration status; `identity/application/RegisterCustomerAccount.java`, `customer/infrastructure/messaging/CustomerRegistrationRequestedHandler.java` |
| `customer.registered` **IMPLEMENTED** | Customer request handler, transação do cadastro/resultado | Identity outcome handler, I | Alta: User não ativa / ativação repetida; por `userId` | Customer por `userId`, User customerId/status; handlers acima e `identity/infrastructure/messaging/CustomerRegistrationOutcomeHandler.java` |
| `customer.registration-failed` **IMPLEMENTED** | Customer request handler, falha permanente validada | Identity outcome handler, I | Alta: User permanece PENDING / falha repetida; por `userId` | User FAILED; mesmos handlers |
| `CustomerCreated` **IMPLEMENTED, sem consumer** | Customer `CustomerRegistrationService.register`, após commit | Nenhum ativo, I/R | Baixa enquanto sem consumidor; duplicação futura de welcome exige chave própria | Customer único por userId; `customer/application/CustomerRegistrationService.java`, `customer/infrastructure/event/SpringCustomerEventPublisher.java` |
| `PaymentCreated` **IMPLEMENTED, sem listener ativo** | Payment `createPending`/CounterSale, transação do Payment | Nenhum comprovado; I/R | Baixa sem listener; não acionar pagamento novo só pelo evento | Payment id/reference/provider; `payment/application/PaymentApplicationService.java`, `payment/infrastructure/event/SpringPaymentEventPublisher.java` |
| `payment.attempt-requested` **IMPLEMENTED** | Payment `queueAttempt`, mesma transação de Attempt QUEUED e instrução efêmera | Payment worker local ou SQS; E no profile AWS | Crítica: tentativa não executada / cobrança duplicada; por `attemptId` | PaymentAttempt/provider/versão + recovery queue; `PaymentApplicationService`, `PaymentAttemptRequestedHandler`, `ProcessQueuedPaymentAttempt`, `RecoverMercadoPagoAttempts` |
| `PaymentApproved` **IMPLEMENTED** | Payment worker/webhook/reconciliation ou fluxo síncrono, transação terminal | Order `OrderPaymentEventListener`, I | Crítica: Order/estoque pendem / baixa dupla; lock e estado por Order/Payment | Payment APPROVED, Order `IN_PREPARATION`, reserva CONSUMED; `SpringPaymentEventPublisher`, `OrderPaymentEventService` |
| `PaymentRejected` **IMPLEMENTED** | Payment `rejectPayment` ou CounterSale síncrona, transação terminal; rejeitar Attempt isolada não emite | Order listener, I | Alta: Order pendente / liberação dupla; lock e estado | Payment REJECTED, Order CANCELLED, reserva RELEASED; mesmas fontes |
| `PaymentCancelled` **IMPLEMENTED, sem listener ativo** | Payment `cancelPending`, transação terminal | Nenhum ativo, I/R | Baixa enquanto sem consumidor; evento não equivale a Cancellation pós-venda | Payment CANCELLED; `PaymentApplicationService` |
| `ProductCreated` **IMPLEMENTED** | Catalog `ProductApplicationService.create`, transação de Product | Reporting previsto, sem handler; E pretendido | Projeção incompleta / duplicata; ordem por Product quando projetado | Product e `aggregateVersion`; `catalog/infrastructure/event/ReliableCatalogEventPublisher.java` |
| `ProductActivated` **IMPLEMENTED** | Catalog `ProductApplicationService`, transação de ativação | Reporting previsto, sem handler; E pretendido | Status projetado antigo / duplicata ou inversão; ordem por Product | Product e `aggregateVersion`; mesmo publisher |
| `ProductDeactivated` **IMPLEMENTED** | Catalog `ProductApplicationService`, transação de desativação | Reporting previsto, sem handler; E pretendido | Produto desativado pode aparecer em projeção / duplicata ou inversão; ordem por Product | Product e `aggregateVersion`; mesmo publisher |
| `StockChanged` **IMPLEMENTED** | Catalog Inventory/Reservation service, mesma transação de StockMovement | Reporting/Notification previstos, sem handlers; E pretendido | Alta para projeção/alerta, não é autoridade de estoque; duplicação/fora de ordem distorce saldo projetado; por variante/movement | Stock, StockMovement id, reserva; mesmo publisher |
| `StockReserved` **IMPLEMENTED, sem listener** | Catalog `StockReservationApplicationService.reserve`, após commit | Nenhum ativo; Order recebe resultado síncrono separado; I/R | Não deve ser fonte de reserva sem consumer; duplicação futura por reservation | StockReservation RESERVED; mesmo publisher |
| `StockReleased` **IMPLEMENTED, sem listener** | Catalog `StockReservationApplicationService.release`, após commit | Nenhum ativo; I/R | Não deve repetir compensação; por reservation | StockReservation RELEASED; mesmo publisher |
| `CategoriesChanged` **IMPLEMENTED** | Catalog Category service, afterCommit | Storefront Home cache, I | Cache pode ficar stale após perda; invalidação duplicada tolerável, sem ordem forte | Category persistida/cache; `ReliableCatalogEventPublisher`, `CatalogCategoriesChangedListener` |
| `CategoryDeleted` **IMPLEMENTED** | Catalog `CategoryApplicationService`, afterCommit | Storefront Content removal, I | Alta se links persistidos sobreviverem exclusão; replay deve remover uma vez | Category excluída e links editoriais; `ReliableCatalogEventPublisher`, `CatalogCategoryDeletedListener`, `StorefrontProductRemovalService` |
| `ProductDeleted` **IMPLEMENTED** | Catalog `ProductApplicationService`, afterCommit | Storefront Content removal, I | Alta se links persistidos sobreviverem exclusão; replay deve remover uma vez | Product excluído e links editoriais; `ReliableCatalogEventPublisher`, `CatalogProductDeletedListener`, `StorefrontProductRemovalService` |
| `StorefrontHomeContentChanged` **IMPLEMENTED** | Storefront Content mutações editoriais | Cache local afterCommit, I | Cache stale até invalidação/restart; duplicata segura; sem ordem forte | conteúdo editorial/cache; `SpringStorefrontContentEventPublisher`, `StorefrontHomeCacheInvalidationListener` |
| `OrderCreated` **APPROVED BUT NOT IMPLEMENTED** | Order checkout transacional pretendido; Payment/reserva já síncronos | Nenhum consumidor requerido, I/R | Emitir sem consumidor não cria obrigação; Order id autoritativo | Order PENDING_PAYMENT; `events.md` §6.1; nenhum emissor no módulo Order |
| `OrderConfirmed` **CONFLICTING / NOT IMPLEMENTED** | Catálogo antigo: Order após pagamento; HEAD grava `IN_PREPARATION` | Reporting/Notification projetados, E se runtime externo | Mensagem de confirmação errada pode induzir operação/cliente ao estado antigo; ordem por Order | Order lifecycle atual; `events.md` §6.2 versus `OrderPaymentEventService`; `ORDER-ALIGNMENT-002/005` |
| `OrderCancelled` **APPROVED BUT NOT IMPLEMENTED** | Cancellation/Order após cancelamento efetivo futuro | Reporting/Notification projetados; E somente se destino externo | Alta: informação operacional perdida/duplicada; ordem por Order/aggregateVersion | Order, Cancellation; `events.md` §6; `CANCELLATION-003` |
| `OrderDelivered` **APPROVED BUT NOT IMPLEMENTED** | Order após transição autorizada futura | Reporting/Notification projetados; E somente se destino externo | Alta: comunicação/projeção incorreta; ordem por Order/aggregateVersion | Order DELIVERED; `events.md` §6; `ORDER-ALIGNMENT-002` |
| `OrderReadyForPickup` **RESERVED / CONFLICTING** | Fluxo pickup antigo | Notification projetada | `BR-032` retira pickup code do MVP; não emitir por inferência | `events.md` §6.4, BR-032 |
| `PaymentRefunded` **RESERVED / NOT IMPLEMENTED** | Refund/Payment futuro, não atual | Order interno; Reporting externo futuro seria **publicação distinta** | Crítica: status financeiro/Order/projeção incorretos; dedupe por Refund/Attempt | Ledger Refund ainda ausente; `events.md` §8.5; `REFUND-002–007` |
| `SaleCompleted` **APPROVED BUT NOT IMPLEMENTED** | Sales/CounterSale futuro conforme catálogo | Reporting/Notification projetados; E se runtime externo | Projeção/recibo duplicado; por Sale/aggregateVersion | CounterSale existe, mas não há emissão no `src/main/java`; `events.md` §9 |
| `SaleUpdated` **APPROVED BUT NOT IMPLEMENTED** | Sales após correção futura | Reporting projetado; E se runtime externo | Projeção stale/inversão; por Sale/aggregateVersion | Sem emissão no código; `events.md` §9 |
| `SaleDeleted` **APPROVED BUT NOT IMPLEMENTED** | Sales após exclusão lógica futura | Reporting projetado; E se runtime externo | Receita fantasma em projeção/inversão; por Sale/aggregateVersion | Sem emissão no código; `events.md` §9 |
| `StockReservationFailed` **RESERVED / NOT IMPLEMENTED** | Transação separada após falha de checkout, se houver consumidor | Operação/observabilidade futuro, boundary PENDING | Falha de checkout não pode depender de transação revertida; não emitir agora | `events.md` §7.2 |
| **Efeitos futuros de Cancellation**: obrigação Refund; reversão de estoque; solicitação Notification; checkpoint Completion (**não são um único evento**) **APPROVED BUT NOT IMPLEMENTED** | `CANCELLATION-003`, após decisão cancel×ship persistida | Refund, Catalog, Notification e Completion; cada chamada/evento I se módulo local, envio final de Notification E | Crítica: perda deixa processo incompleto; duplicação pode duplicar dinheiro/estoque/comunicação; causalidade por Cancellation | Cancellation process/causal key, Refund ledger/stock movement/delivery result ainda ausentes; `CANCELLATION-003/004`, `REFUND-004`, `STOCK-COMPENSATION-002` |
| **Efeitos futuros de Return**: Refund, Stock, Exchange, Notification, Completion **APPROVED BUT NOT IMPLEMENTED** | `RETURN-005`, após resolução/inspeção aprovada | Módulos internos; provider/Notification externos só em publicações próprias | Crítica: perda/duplicação de obrigação ou estoque; ordem por Return/resolution | Return aggregate ainda ausente; `RETURN-001–005`, `STOCK-COMPENSATION-003` |
| **Efeitos futuros de Exchange**: resultado Notification/Completion **APPROVED BUT NOT IMPLEMENTED** | `EXCHANGE-004`, após fulfillment causal | Módulos internos; envio externo distinto | Alta: conclusão/comunicação incorreta; chave Exchange/fulfillment | Exchange aggregate ainda ausente; `EXCHANGE-001–004` |
| **Efeitos futuros de Refund**: obrigação/Attempt, resultado interno, chamada provider e projeção externa **APPROVED BUT NOT IMPLEMENTED** | `REFUND-004–006`, cada transação curta com ledger/Attempt próprios | Refund worker/provider E; Order/Completion I; Reporting E se externo | Crítica: perda/duplicação financeira; ordem por obrigação, chave idempotente por Attempt | Ledger/Attempts/reconciliação ainda ausentes; ADR-002/007, `REFUND-002–007`, PEND-TECH-006 |
| **Pedido futuro de envio Notification/recovery e resultado** **APPROVED BUT NOT IMPLEMENTED** | `NOTIFICATION-001–003`, após evento interno autorizado e intenção persistida | Provedor de e-mail/WhatsApp externo; resultado volta a Notification | Alta para comunicação/recovery, sem alterar verdade de domínio; dedupe por solicitação/template | Notification model/provider não implementados; PEND-TECH-003, `NOTIFICATION-001–005`, `PASSWORD-RECOVERY-006` |

Os nomes em negrito para efeitos futuros são **descrições de trabalho**, não `eventType`s aprovados. Nenhum contrato novo foi criado aqui. `ProductDeleted`/`CategoryDeleted` não são o mesmo fato que `ProductDeactivated`, e `PaymentApproved` não é a mesma publicação que `payment.attempt-requested`.

## Publication Decision Matrix

| Publicação | Producer | Consumer/Boundary | Atual | Proposto **PROPOSED** | Retry | Dedup | DLQ | Recovery | Decisão necessária |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Registration request + dois outcomes (três IDs distintos) | Identity / Customer | Customer / Identity, I | O local/AWS | M para cada uma, se monólito for boundary final | O ilimitado; SQS5 no template | PM + Customer/User BD | registration DLQs no template | rows in-flight + User PENDING scan a provar | **Q1** boundary e migração |
| `PaymentApproved`, `PaymentRejected` | Payment | Order, I | M/reg | manter M | reg/restart | Order lock/status/reserva BD | não aplicável; publicação incompleta | registry + replay idempotente; operação manual não demonstrada | Aprovar mapeamento Q4 |
| `payment.attempt-requested` | Payment | worker/MP, E | O local/AWS | manter O; provider call é efeito do worker | O ilimitado; SQS5 | PM; Attempt/idempotency key | payment DLQ template | Attempt recovery + webhook/lookup; staging pendente | Aprovar mapeamento Q4 |
| Catalog `ProductCreated/Activated/Deactivated`, `StockChanged` | Catalog | Reporting/Notification futuros, E **se** runtime externo | O; sem handler alvo | O só para consumidor externo aprovado; não confundir row PUBLISHED local com efeito entregue | O ilimitado; SQS5 Reporting | PM projetado; aggregateVersion/movementId | Reporting DLQ template; Notification ausente | projeção rebuild/redrive não implementados | **Q2**, Q4 |
| `CategoryDeleted`, `ProductDeleted` | Catalog | Storefront Content, I | A após commit | M se limpeza persistida for obrigação durável | nenhum | remoção por ID; repetir exige teste | não aplicável | registry + reconciliação de links, não implementados | **Q3**, Q4 |
| `CategoriesChanged`, `StorefrontHomeContentChanged` | Catalog / Storefront Content | cache, I | A após commit | manter A apenas se cache descartável/reconstruível; M se houver obrigação durável | nenhum | invalidação repetida segura | não aplicável | reload/TTL a comprovar | Q3 somente se houver exigência durável |
| `CustomerCreated`, `PaymentCreated`, `PaymentCancelled`, `StockReserved`, `StockReleased` | módulos respectivos | sem consumidor ativo, I/R | A ou Spring event transacional | não externalizar; revisar necessidade de emissão quando surgir consumer | nenhum / registry sem listener | BD do aggregate | não aplicável | definir antes de consumer crítico | Q4 aprovar como reservados sem obrigação nova |
| Order/Sales marcos do catálogo, inclusive `OrderConfirmed` antigo | Order / Sales | Reporting/Notification projetados | sem emissor; documentação de alvo | contrato e boundary por marco **após** Task de origem; separar efeito interno de fan-out externo | nenhum hoje | aggregateVersion proposto | não provisionada para Order/Sales | não existe hoje | **Q2**, Q4; sem reativar pickup antigo |
| Cancellation/Return/Exchange/Completion causal | módulos futuros | Refund/Stock/Notification/Completion internos | não implementado | M para efeito interno durável; intenção externa própria em O | a definir por Task | causal ID + BD | apenas se fila externa | ledger/process reconciliation | Q4, detalhes de domínio em PEND-TECH-007/008/009 |
| Refund obligation/result/provider | Refund futuro | Order/Completion I; provider E | não implementado | M para resultado interno; O para transporte externo, com IDs distintos | PEND-TECH-006 | Refund/Attempt causal key | dependente de infra | provider lookup/ledger | Q4; política específica continua PEND-TECH-006 |
| Notification delivery/recovery | Notification futuro | provider E | não implementado | O para intenção externa; evento de origem interno fica separado | provider policy PEND-TECH-003 | notification request/template key | a definir | delivery ledger/retry | Q2/Q4; provider continua PEND-TECH-003 |

**Leitura de retry/DLQ:** `SQS5` é somente o limite do template versionado. Outbox não tem máximo nem DLQ próprio implementado; Registry não possui SQS DLQ. Nenhum sinal de `PUBLISHED` local comprova entrega ao negócio sem consumer. O código não impõe ordenação por aggregate no dispatcher nem em SQS Standard; `aggregateVersion` é contrato de projeção, não substitui testes de entrega fora de ordem.

## Reliability Requirements

| Item | Evidência atual | Necessário para matriz `MESSAGING-RELIABILITY-001` | Implementação/validação posterior |
| --- | --- | --- | --- |
| Retry/backoff/max attempts | Outbox default 5 s crescente, sem limite; SQS template 5 receives; Registry republish no restart | declarar classe transitória/permanente e owner de cada linha; não inventar números adicionais | claim/lease e política de poison em 003/004; thresholds PEND-OPS-001 |
| Idempotency key/dedup | `eventId`, `(consumer_name,event_id)`, PaymentAttempt `attemptId`, Customer `userId`, Order lock/status | registrar chave por publicação/efeito e precedência do estado de negócio | claim pré-handler, corrida, replay e crash em 002/003/005 |
| Ordering | SQS Standard, sem ordem global | declarar onde `aggregateVersion` ou causal sequence importa | testes fora de ordem e eventual decisão FIFO apenas se requisito comprovado |
| DLQ/poison/replay | DLQs em IaC para registration/reporting/payment; Notification ausente; nenhum redrive operacional validado | indicar não aplicável a M, destino e responsável de E, política de mensagem incompatível | 004/005 + staging/operação autorizados |
| Recovery/reconciliation | Registry Payment; PaymentAttempt scan/lookup/webhook; não há scan equivalente de registration/links/projeções | descrever estado fonte e procedimento de replay sem criar obrigação nova | implementação em 002–005 e capability Tasks |
| Observabilidade/alertas | logs de falha do dispatcher/poller; Payment DLQ alarm opcional em template | listar `eventId`, correlação, age, attempts, stuck, completion sem payload sensível; owner | 004, Operations 001/002, PEND-OPS-001 |

O DoD de 001 exige **política explícita e matriz aprovada**, não broker provisionado, thresholds arbitrários, testes de falha de todas as capabilities futuras ou correção de código. Essas provas pertencem a 002–005 e às Tasks dos Epics. A diferença atual `MessageHandlerInvoker` vs claim atômico do ADR-004 e dispatcher sem lease são lacunas de **003**, não são autorização para implementar nesta preparação.

## Ownership Gaps

| Responsabilidade técnica identificável | Publicações | Lacuna humana/operacional |
| --- | --- | --- |
| Produzir e persistir: Identity/Customer via `BusinessMessagePublisher`/outbox; Payment via `PaymentEventPublisher` ou outbox; Catalog via `ReliableCatalogEventPublisher`; Storefront Content via Spring event | atuais, conforme inventário | nenhum responsável humano de replay/DLQ aprovado |
| Consumir e deduplicar: Customer/Identity handlers, Payment worker, Order Modulith listener; Storefront Content listeners | atuais | owner de monitoramento de publicação incompleta, poison e correção de dados **PENDING OWNER DECISION** |
| Transporte/retry: módulo Messaging, `OutboxDispatcher`, `AwsSqsMessagePoller`, infraestrutura IaC; Payment recovery próprio | externas atuais | quem autoriza redrive, quem executa, escalonamento e janela segura **PENDING OWNER DECISION**; PEND-OPS-001 cobre thresholds |
| Futuros Refund, Notification, Cancellation, Return, Exchange, Completion e Reporting | não implementados | módulos produtores/consumidores são previstos pelas Tasks, mas owners de operação e contrato final **PENDING OWNER DECISION**; não nomear pessoa/equipe por inferência |

| Grupo crítico | Produção/persistência | Consumo/dedup | Retry/DLQ | Recovery/reconciliação | Observabilidade / aprovação operacional |
| --- | --- | --- | --- | --- | --- |
| Registration (três mensagens) | Identity ou Customer + Messaging outbox atual | Customer/Identity + Messaging PM | Messaging dispatcher/SQS; DLQs no template | User PENDING e Customer por userId são fontes; rotina de scan/redrive não implementada | módulo Identity/Customer fornece estado; **PENDING OWNER DECISION** para operador de replay/escalation |
| Payment attempt request | Payment + Messaging outbox | Payment worker + PM + PaymentAttempt | Messaging dispatcher/SQS payment DLQ | `RecoverMercadoPagoAttempts` e webhook/lookup no Payment | Payment fornece estados; operador de DLQ/ambiguidade **PENDING OWNER DECISION** |
| Payment Approved/Rejected → Order | Payment + Modulith registry | Order listener + lock/status/reserva | Modulith incompletas/restart; sem SQS DLQ | Order/Payment state e publicação incompleta; redrive administrativo não demonstrado | Payment/Order devem expor pendência; operador **PENDING OWNER DECISION** |
| Catalog external facts | Catalog + Messaging outbox | Reporting/Notification ainda não implementados | dispatcher/SQS Reporting template; Notification sem fila | rebuild/redrive de projeção ausentes | Catalog fornece fato; destino e operador **PENDING OWNER DECISION** |
| Catalog delete → Storefront links | Catalog Spring event + Storefront Content state | Storefront removal service; idempotência de replay ainda não provada | nenhum retry/DLQ | varredura/reconciliação de links ausente | Catalog/Storefront fornecem estado; owner de correção **PENDING OWNER DECISION** |
| Refund/Cancellation/Return/Stock/Notification futuros | capability owner conforme Task, sem emissor atual | capability downstream, sem handler atual | política por publicação a aprovar | ledger/causal key e reconciliação específicos não implementados | owners operacionais **PENDING OWNER DECISION**; não designar pessoa por inferência |

## Open Decisions

### Decisão 1 — Boundary efetivo do registro Identity ↔ Customer

**Contexto:** ambos handlers são módulos da mesma aplicação; o transporte AWS atual atravessa SNS/SQS. `MESSAGING-RELIABILITY-002` já prevê realinhamento ao mecanismo interno aprovado. **A)** Confirmar que o destino de negócio permanece interno; migrar cada uma das três publicações para Modulith Registry, preservando processamento de rows/mensagens em trânsito sem dupla emissão. Consequência: aplica ADR-004, exige compatibilidade e testes de restart. **B)** Confirmar uma exigência real de consumidor implantado fora do processo para alguma publicação nomeada; manter outbox **somente** para essa publicação, e usar outro ID/contrato se também existir efeito interno. Consequência: requer evidência do boundary externo e reavaliar escopo/contrato, não apenas usar SNS como motivo. **Recomendação técnica PROPOSED:** A, pela arquitetura e código atuais. **Tasks:** Messaging 001/002/005, Order 002 indiretamente. **Risco:** User pendente, duplicação de Customer, perda de in-flight na migração.

### Decisão 2 — Destino e momento dos fatos Order/Sales/Catalog para Reporting e Notification

**Contexto:** `events.md`/`messaging.md` descrevem fan-out externo, mas Reporting/Notification não têm handlers atuais; o template nem define fila Notification e só filtra Catalog em Reporting. `OrderConfirmed` usa semântica anterior ao lifecycle `IN_PREPARATION`. **A)** Declarar Reporting/Notification como futuros módulos no mesmo processo e classificar reações entre módulos como internas; uma solicitação de entrega a provedor externo seria publicação separada em outbox. **B)** Declarar consumidor de negócio implantado fora do processo para fatos explicitamente nomeados; manter publicação externa por outbox para esses fatos, com contrato/versionamento/infra próprios. Até a Task de origem e o consumidor aprovados, os demais ficam `RESERVED`, sem alegar efeito entregue. **Recomendação técnica PROPOSED:** A para módulos dentro do monólito atual; B apenas para fatos com destinatário externo realmente comprovado. Deixar os demais reservados e corrigir o marco `OrderConfirmed` na Task de Order, sem inventar agora novo nome/estado. **Tasks:** Messaging 001/004/005, Order 002/005, Notification 001/002, Infra 002, capacidades Sales/Reporting futuras. **Risco:** publicar fatos sem consumidor, PII, projeção divergente e comunicação incorreta.

### Decisão 3 — Obrigatoriedade da limpeza Catalog → Storefront Content

**Contexto:** exclusão de Product/Category altera links editoriais persistidos somente após o commit do Catalog, por listener não registrado duravelmente. **A)** Tratar remoção de vínculos como obrigação de consistência: evento interno durável via Modulith Registry, handler idempotente e reconciliação de links órfãos. **B)** Tratar como atualização eventual de apresentação: definir prazo/varredura reparadora e aceitar estado temporariamente inconsistente explicitamente, sem fingir garantia do Registry. Cache invalidation pode continuar best effort se cache for derivável. **Recomendação técnica PROPOSED:** A para remoção persistida; cache isolado é derivável. **Tasks:** Messaging 001/005 e eventual trabalho de Catalog/Storefront a classificar pelo lifecycle, sem inventar Task aqui. **Risco:** links editoriais órfãos ou conteúdo stale após crash.

### Decisão 4 — Aprovação do inventário e do owner de recuperação

**Contexto:** `MESSAGING-RELIABILITY-001` requer owner, dedupe, retry, DLQ e recovery por publicação; os módulos técnicos são identificáveis, mas não há responsável operacional nominal aprovado. **A)** Aprovar as classificações **PROPOSED** desta matriz para publicações implementadas, manter futuros contratos `RESERVED`, e nomear o responsável por triagem/redrive/reconciliação para cada grupo crítico no artefato da Task. **B)** Indicar linhas concretas a alterar e o boundary/owner correspondente; o PEND continua aberto até a matriz revisada ser aprovada. Não há opção compatível com ADR-004 de entrega dupla ou owner implícito. **Recomendação técnica PROPOSED:** A, condicionada à resposta às decisões 1–3 e à indicação explícita dos responsáveis; thresholds detalhados continuam em PEND-OPS-001. **Tasks:** Messaging 001–005, Order 002, Notification 001, Infra 002 e downstream. **Risco:** matriz nominal sem responsabilidade de recuperação, incidentes não detectados.

## Recommended Technical Mapping

**PROPOSED, não decidido:** manter `PaymentApproved/Rejected` exclusivamente no Modulith Registry e `payment.attempt-requested` exclusivamente na outbox; mapear Identity↔Customer ao boundary interno se não houver consumidor realmente externo; elevar remoção persistida Catalog→Storefront Content a entrega interna durável se o owner confirmar obrigação de consistência; manter invalidações de cache derivável separadas de fatos críticos; manter eventos Catalog destinados a Reporting/Notification como externalizações apenas quando existir destinatário externo aprovado. Para processos futuros, o fato/obrigação interna e a intenção de transporte externo recebem identidades e estados próprios, sem publicar o **mesmo** efeito pelos dois mecanismos. Não há proposta de alterar código nesta fase.

## Backlog Impact

| Task | Impacto da decisão PEND-TECH-010 | Dependências que permanecem |
| --- | --- | --- |
| `MESSAGING-RELIABILITY-001` | **DECISION UNBLOCKS** aprovação/conclusão da matriz, após revisão da Task e evidência | inventário/owners/recovery concretos; decisão não faz a Task Done automaticamente |
| `MESSAGING-RELIABILITY-002` | **DECISION PARTIALLY UNBLOCKS** migração planejável | HARD 001 ainda precisa Done; QG-002 já Done; compatibilidade in-flight/testes |
| `MESSAGING-RELIABILITY-003` | **DECISION PARTIALLY UNBLOCKS** política externa por publicação | HARD 001; PEND-TECH-006 para Refund; implementação claim/lease |
| `MESSAGING-RELIABILITY-004/005` | **DECISION PARTIALLY UNBLOCKS** contratos de DLQ/recovery e testes | HARD 001/003 e 002/003/004 respectivamente, Infra/Operations/staging/capabilities |
| `ORDER-ALIGNMENT-002` | **DECISION PARTIALLY UNBLOCKS** AC do evento com mecanismo único | 001 já Done; Messaging 001 e implementação/testes auth/API/concorrência ainda faltam |
| `NOTIFICATION-001` | **DECISION PARTIALLY UNBLOCKS** boundary de mensagens | Messaging 001 e PEND-TECH-003 provider/política |
| `NOTIFICATION-002–005` | **DECISION PARTIALLY UNBLOCKS** desenho eventual | Tasks Notification/Messaging, source outcomes, provider, Infra e evidência |
| `INFRASTRUCTURE-READINESS-002`, `CANCELLATION-003`, `RETURN-005`, `EXCHANGE-004`, `REFUND-005/006`, `STOCK-COMPENSATION-002`, `COMPLETION-002/003` | **DECISION PARTIALLY UNBLOCKS** entrada arquitetural, sem remover HARDs de domínio/infra | suas próprias Tasks, PENDs, segurança e staging |
| `PAYMENT-CHECKOUT-002/003`, `ORDER-ALIGNMENT-004`, `REFUND-001/002`, gates legais | **NO DIRECT UNLOCK** | staging, provider/owner/legal específicos |

Nenhuma Task é promovida a `READY` por esta preparação ou por resposta isolada. Após decisão registrada, reavaliar grafo, Tasks e Project antes de qualquer Sprint.

## CONF-011

**ABERTO/PARCIALMENTE ALINHADO.** A matriz torna explícito o drift Identity↔Customer e distingue eventos internos, outbox externo e contratos futuros. O inventário de código não encontrou **a mesma publicação** emitida por Modulith e outbox, mas não há validação de runtime/restart completa por publicação. Fechamento futuro exige decisão do PEND, matriz aprovada, alinhamento documental, migração sem perda/dupla entrega e testes de contrato/integração da Messaging 002/005. Não fechado aqui.

## RISK-ARCH-001

**OPEN.** A matriz reduz ambiguidade de alocação; não remove a possibilidade de duplicação quando código futuro publicar duas vezes ou quando dispatcher/inbox concorrentes redeliverem. Fechamento futuro exige mecanismo único comprovado por publicação, claim/dedup/recovery implementados, testes de crash/restart/dupla entrega e evidência de transporte autorizado. Não fechado aqui.

## Owner Decision Form

Respostas permanecem **PENDING**. O owner pode responder uma pergunta de cada vez. Nenhuma recomendação abaixo é decisão aceita.

### Q1 — Boundary do cadastro Identity ↔ Customer

Os três tipos de registro ligam módulos da mesma aplicação; hoje passam pela outbox e, no profile AWS, SNS/SQS.

A) Confirmar destino interno; migrar as três publicações para Modulith Registry com compatibilidade in-flight.

B) Identificar qual publicação tem consumidor de negócio fora do processo, com evidência do boundary; manter outbox apenas nela e separar qualquer efeito interno.

Recomendação técnica: **A**, porque não foi identificado consumidor externo de negócio e o ADR-004 já decide o mecanismo interno.

Impacto: `MESSAGING-RELIABILITY-001/002/005`; registration e `CONF-011`.

Owner response: ______

### Q2 — Boundary de Reporting/Notification e fatos externos futuros

O catálogo descreve fan-out de Order/Sales/Catalog, mas os consumers atuais não existem e o template só filtra Catalog para Reporting.

A) Reações Reporting/Notification serão internas ao monólito; qualquer envio a provedor externo terá publicação própria em outbox.

B) Há consumidor externo para fatos nomeados: indicar quais tipos, qual runtime/destino e quando passam a ser exigidos; demais fatos ficam reservados.

Recomendação técnica: **A para os módulos no monólito atual**; usar B somente para destino externo comprovado. Até lá, não declarar entrega e revisar `OrderConfirmed` conforme o lifecycle atual.

Impacto: `MESSAGING-RELIABILITY-001/004/005`, `ORDER-ALIGNMENT-002/005`, `NOTIFICATION-001/002`, Infra e contratos de Reporting.

Owner response: ______

### Q3 — Limpeza persistida de vínculos após exclusão no Catalog

Product/Category excluídos removem referências persistidas do Storefront Content por evento afterCommit sem registry.

A) A limpeza é obrigação durável: Modulith Registry, handler idempotente e reconciliação de vínculos.

B) É consistência eventual não crítica: aprovar explicitamente janela/varredura reparadora e risco temporário de referências órfãs.

Recomendação técnica: **A** para dados persistidos; invalidação de cache derivável pode seguir política mais leve.

Impacto: `MESSAGING-RELIABILITY-001/005`, Catalog/Storefront Content; `RISK-ARCH-001` apenas parcialmente.

Owner response: ______

### Q4 — Aprovação da matriz e responsabilidade de recovery

As linhas acima propõem mecanismo único, chave de dedupe, retry/DLQ/recovery; o owner operacional de triagem e replay não foi nomeado.

A) Aprovar as linhas após Q1–Q3 e indicar o papel ou pessoa autorizada para investigar, redrivar e reconciliar cada grupo crítico (registration, Payment/Order, Catalog e futuros fluxos financeiros/Notification).

B) Listar as linhas a revisar, o mecanismo/boundary correto e o responsável; manter PEND-TECH-010 aberto até nova aprovação.

Recomendação técnica: **A com responsáveis explícitos**, mantendo thresholds em `PEND-OPS-001` e sem declarar infraestrutura validada.

Impacto: `MESSAGING-RELIABILITY-001–005`, `ORDER-ALIGNMENT-002`, `NOTIFICATION-001` e dependentes; nenhum status muda por resposta isolada.

Owner response: ______

Se Q4=A, responsáveis autorizados — registration: ______; Payment/Order: ______; Catalog/Storefront: ______; futuros Refund/Notification: ______.
