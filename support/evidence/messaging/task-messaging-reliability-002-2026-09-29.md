# TASK-MESSAGING-RELIABILITY-002 — execução da Sprint 6 / Phase 16

## Baseline e autoridade

Execução iniciada em 2026-09-29 na branch isolada `feat/sprint-06`, HEAD/upstream/origin `87e44a72409cbe79c15674101e213c26e4dfcd42`, árvore limpa. A Sprint 6 publicada continha exclusivamente [#122](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/122), Open/Ready; [#137](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/137) estava Open/Ready e sem Sprint. `origin/feat/sprint-04` foi preservada. [Sprint Plan 06](../../../docs/09-management/sprints/sprint-06.md), [Task canônica](../../../docs/09-management/implementation/epics/EPIC-MESSAGING-RELIABILITY/tasks/TASK-MESSAGING-RELIABILITY-002-realign-identity-customer-event.md), [ADR-004](../../../docs/03-architecture/adr/ADR-004-durable-event-delivery-boundaries.md), [matriz PEND-TECH-010](../../../docs/03-architecture/event-publication-decisions.md), requisitos e código foram usados como autoridade. Nenhuma decisão pendente foi inferida.

## Before: fluxo e estados históricos

`RegisterCustomerAccount` criava User `PENDING` e gravava `identity.customer-registration-requested` em `messaging.outbound_message` na mesma transação. `OutboxDispatcher` entregava pelo transporte local ou SNS/SQS no profile `aws`; `CustomerRegistrationRequestedHandler` consultava/criava Customer e gravava `customer.registered` ou `customer.registration-failed` na outbox. `CustomerRegistrationOutcomeHandler` atualizava Identity. `MessageHandlerInvoker` usava `messaging.processed_message` com chave `(consumer_name,event_id)`. A identidade de envelope sozinha não deduplicava IDs diferentes do mesmo registro. As migrations SQL foram lidas diretamente: a outbox possui `PENDING`, `FAILED` e `PUBLISHED`; a inbox registra processados; `event_publication` é a tabela JDBC do Registry. Uma outbox `PUBLISHED` ainda pode ter mensagem em transporte, redelivery ou outcome não processado. Não existe estado persistido para inbox “em processamento”; falha antes do insert deixa a entrega repetível. Identity usa `PENDING`, `ACTIVE`, `FAILED` e `NOT_APPLICABLE`; Customer pode não existir ou ter uma única linha por `user_id` graças à constraint `uk_customer_user_id`.

## After: mecanismo único e cutover

Os três nomes lógicos aprovados permanecem `identity.customer-registration-requested`, `customer.registered` e `customer.registration-failed`. Para **novos efeitos**, Identity publica `CustomerRegistrationRequestedEvent` e Customer publica `CustomerRegisteredEvent` ou `CustomerRegistrationFailedEvent`. Os listeners `@ApplicationModuleListener` criam obrigações no Spring Modulith Registry JDBC, com `event_type` de classe Java em `event_publication`. A solicitação é publicada na transação que persiste o User; o outcome é publicado na transação do listener Customer. Não se grava nenhum dos três novos efeitos na outbox. Não houve alteração de contrato HTTP/frontend, migration, profile, SNS/SQS global, nem fallback configurável ao caminho antigo.

O cutover é por versão de código: ao ativar esta versão, o produtor novo não escreve envelopes antigos. Dispatcher, transporte e handlers antigos continuam exclusivamente para **LEGACY DRAIN/RECONCILIATION** de `PENDING`/`FAILED`, `PUBLISHED` ainda em trânsito, SQS redelivered e outcomes históricos. Não existe dual-write de novos efeitos. Não se apagam linhas/fila legadas nem se fixa prazo de drenagem. A obrigação de negócio é o `userId` único de Identity: um mesmo efeito pode ter event IDs distintos no velho e no novo caminho. Customer serializa tentativas por `userId` com advisory lock transacional PostgreSQL, procura Customer existente e conserva `uk_customer_user_id`. Se o perfil mudou desde a solicitação histórica, o listener de compatibilidade recupera o Customer já associado ao `userId` e envia o sucesso existente, sem criar outro. O User valida a transição pelo agregado e versão otimista; resultado idêntico é idempotente, falha tardia não reverte `ACTIVE`, sucesso incompatível após `FAILED` falha e continua visível para reconciliação. Logs adicionados incluem somente `userId`, sem nome, telefone ou payload.

## Transações, retry, restart e recovery

O projeto usa Spring Modulith `2.1.1`, `spring-modulith-starter-jdbc`, `@ApplicationModuleListener`, `event_publication` versionada e `spring.modulith.events.republish-outstanding-events-on-restart=true`. A [documentação da versão](https://docs.spring.io/spring-modulith/reference/events.html) descreve o listener assíncrono transacional, registro dentro da transação do produtor, completion após sucesso e republicação de publicações incompletas. O PostgreSQL de integração comprovou obrigação `FAILED` após exceção, persistência com User `PENDING`, restart de contexto sobre o mesmo banco e posterior `COMPLETED`/User `ACTIVE`. Outro teste injetou falha após Customer persistido e antes do outcome de Identity: o outcome `FAILED` foi resubmetido via `FailedEventPublications`, sem segundo Customer. Rollback da transação Identity não deixou User nem obrigação Registry. Replay e redelivery passam novamente pelos guardas de negócio.

Recovery operacional: consultar `event_publication` `FAILED`/incompleta e `messaging.outbound_message` `PENDING`/`FAILED`/`PUBLISHED`, correlacionando `userId` e `correlationId` com Customer e User. Recuperar o Registry por republicação/resubmissão e drenar mensagens antigas pelo dispatcher/poller; uma mensagem marcada `PUBLISHED` não autoriza descarte antes de confirmar o efeito. Se for necessário rollback do deployment, pausar novos cadastros e reconciliar primeiro obrigações Registry criadas pela versão nova; a versão antiga não entende esses registros e não pode ser reativada cegamente como produtora. Retomar a versão compatível ou concluir as obrigações Registry antes de reabrir tráfego. O teste de restart comprova o mecanismo, mas não é ensaio de deploy/rollback de produção.

## Privacidade e limites

O request Registry persiste apenas `eventId`, `correlationId`, `userId`, `fullName`, `phone` opcional e `occurredAt`; não inclui e-mail, senha ou token. Outcomes persistem IDs, timestamp e código fixo de falha, sem exceção/payload pessoal. O payload legado com PII ainda pode permanecer em JSONB/SNS/SQS até reconciliação. A proposta de [cleanup](../../drafts/messaging/completed-registry-publications-cleanup-task-proposal.md) continua `PROPOSED`, sem Task/Issue/Sprint. Completed publications não devem ficar indefinidamente, mas pending/retry/recovery não podem ser apagados. Duração depende de `PEND-DATA-001`, frequência/parâmetros de `PEND-OPS-001`, e recovery/operação de `PEND-OPS-002`; nenhuma política foi decidida ou implementada. O Registry distingue publicação incompleta/falha/concluída para o futuro cleanup.

O dispatcher ainda não tem claim/lease de lote; a inbox ainda não tem claim atômico antes do handler. A proteção de `userId`, advisory lock, constraint e estado de User é específica deste registro; não substitui `MESSAGING-RELIABILITY-003/004/005`. A republicação automática no startup não comprova segurança operacional de múltiplas instâncias. O fluxo Catalog→Reporting e Catalog→Storefront permanece divergente/incompleto. `CONF-011` segue OPEN / parcialmente alinhado e `RISK-ARCH-001` segue OPEN. A Phase 18 histórica segue `RELEASE NOT READY`.

## Validação

Testes focais PostgreSQL/Testcontainers: criação e falha, nenhuma outbox nova, pedido legado atrasado, outcome legado atrasado, mesmo efeito Registry com outro event ID, concorrência de entregas legadas, outcome incompatível, rollback, restart de contexto sobre PostgreSQL persistente e falha/resubmissão do outcome após Customer persistido. Os testes de unidade/arquitetura verificam publisher tipado e guardas do domínio. Um teste anterior exigia falha da antiga escrita na outbox; a primeira suíte integral o apontou como obsoleto (608 testes, 1 failure). Foi substituído por prova de User `PENDING` sem outbox nova. A suíte integral foi repetida após essa correção.

**Resultado final da suíte backend:** `mvn test`, exit code **0**, **BUILD SUCCESS**, **608 testes / 0 failures / 0 errors / 0 skipped**, **158 relatórios Surefire**, nenhum relatório Failsafe nesta execução. Duração Maven **12:45 min**, final em **2026-09-30 09:07:44 -03:00**; soma dos tempos dos casos/suítes nos XML **249,792 s**. Os avisos de Hikari/conexões e destroy do Registry aconteceram no encerramento de contextos após os containers de teste terem sido desligados; não foram escondidos e não alteraram o exit code nem os resultados dos casos.

Comandos executados no backend com Maven 3.9.16 local e PostgreSQL 18/Testcontainers (o wrapper não iniciou nesta máquina):

```text
mvn -Dtest=ArchitectureVerificationTest,CustomerRegistrationServiceTest,RegisterCustomerAccountTest,CustomerIdentityTransactionalIntegrationTest,RegistrationRegistryRestartIntegrationTest test
mvn -Dtest=RegistrationOutcomeRecoveryIntegrationTest test
mvn -Dtest=CustomerIdentityTransactionalIntegrationTest test
mvn -Dtest=CustomerIdentityTransactionalIntegrationTest,RegistrationRegistryRestartIntegrationTest,RegistrationOutcomeRecoveryIntegrationTest test
mvn test
```

A execução focal final de três classes terminou **10 testes / 0 failures / 0 errors / 0 skipped**, exit code **0**, **BUILD SUCCESS**, em **1:06 min**. A concorrência final começa com User `PENDING` e Customer inexistente, solta duas entregas legadas e uma publicação Registry pelo mesmo latch e termina com um Customer e User `ACTIVE`. A suíte integral final inclui esses dez testes, a arquitetura, os testes unitários e a integração de Identity atualizada; não se somam execuções repetidas para inflar cobertura.

Frontend/typecheck não foi executado: nenhum contrato HTTP, OpenAPI ou tipo compartilhado com frontend mudou. As migrations existentes foram verificadas diretamente; nenhuma nova migration foi criada. `graphify query/path/explain` orientaram a inspeção antes das mudanças e `graphify update .` foi executado após código/documentação. O grafo identifica `RegisterCustomerAccount → register → CustomerRegistrationRequestedEvent` e o novo listener Customer. O parser SQL ainda não extrai 43 arquivos; SQL foi conferido diretamente. Fontes históricas de `graphify-out/memory` foram copiadas para o worktree isolado antes da atualização, preservando os nós históricos; arquivos gerados não foram editados manualmente.

## Acceptance Criteria e Definition of Done

| Item canônico | Resultado | Evidência |
| --- | --- | --- |
| AC1 — mecanismo primário único | PASS | Publisher e outcome novos usam somente Registry; outbox só recebe envelope histórico. |
| AC2 — registration idempotente | PASS | `userId`, lock, constraint, agregados, testes de replay/cross-path/concorrência. |
| AC3 — falha/restart recupera sem duplicar Customer | PASS | Testes PostgreSQL de restart e resubmissão do outcome. |
| AC4 — docs/catálogo alinhados | PASS | Matriz, catálogo, Messaging, Task, Sprint Plan, conflitos/riscos. |
| DoD1 — escopo aprovado sem nova decisão pendente | PASS | Somente três publicações; PENDs e proposta de cleanup preservados. |
| DoD2 — AC e testes aplicáveis aprovados | PASS | Testes focais e suíte integral. |
| DoD3 — migrations, contratos e segurança | PASS | SQL/profile/PII inspecionados; sem migration/API. |
| DoD4 — documentação, rastreabilidade, Graphify | PASS | Docs e update do grafo. |
| DoD5 — evidência e blockers explícitos | PASS | Este registro e follow-ups globais. |

## Resultado e reconciliação

**Task DONE: AC 4/4 PASS, DoD 5/5 PASS.** 79 Tasks = 13 Done, 1 Ready (`ORDER-ALIGNMENT-002` / #137), 14 Ready with open dependencies e 51 Blocked. `MESSAGING-RELIABILITY-005` recebe um predecessor HARD satisfeito, mas ainda depende de `003/004`, `QUALITY-GATE-004` e capabilities; `003` permanece bloqueada por `PEND-TECH-006`, `004` por `003` e gates operacionais/infra; `NOTIFICATION-001` conserva `PEND-TECH-003`. Nenhuma outra Task vira Ready apenas pela conclusão da #122. Phase 17/18 não foram executadas; a Sprint 6 continua pendente de revisão formal.

O Project foi reconciliado após os gates: #122 **closed/completed / Done / Sprint 6**; a view Sprint 6 contém exatamente esse item. #137 permanece **Open / Ready / Sprint vazio**, sem alteração. A view Phase 13 — Execution mostra 79 Tasks: **13 Done / 1 Ready / 14 Backlog / 51 Blocked**, zero In Progress/Review/Testing; Backlog corresponde às 14 Ready with open dependencies. O README do Project referencia a evidência e mantém as Sprints 1–5 em 5/5, 3/3, 1/1, 2/2, 1/1. As contagens foram derivadas dos 79 arquivos de Task e comparadas com task-index e Project; só #122 mudou READY → DONE, por implementação e validação desta Phase 16.

Validação final: diff completo de código/testes/documentação revisado; `git diff --check` aprovado; links locais válidos, 79 IDs de Task sem duplicata, secret scan sem credencial real encontrada. Logs focais de falha/recovery não exibiram os valores sintéticos de nome/telefone pesquisados. Nenhuma migration, configuração/profile, infraestrutura ou contrato frontend alterado; nenhuma alteração nos planos das Sprints 1–5 ou Task #137. O diff do grafo foi comparado por IDs: nós novos representam os eventos/listeners/testes e a evidência; os nós históricos de memory foram preservados. Os artefatos Graphify gerados acompanham a implementação, com reordenação/reagrupamento automático sem edição manual.
