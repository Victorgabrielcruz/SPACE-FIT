# TASK-ORDER-ALIGNMENT-001 — execução da Phase 16 (2026-09-28)

## Baseline e escopo

Branch `feat/sprint-04`, base `f29ed0003662068357a9546bbb957402a0113ea3` (Phase 15 publicada e reconciliada com o remoto). Antes desta Task, checkout gravava `PENDING_PAYMENT`, aprovação de Payment gravava `PAID`, e o banco restringia Order a `PENDING_PAYMENT/PAID/CANCELLED`. A Task 001 não implementa endpoints/autorizações de envio e entrega da Task 002 nem reconciliação final de consumidores da Task 005.

## Implementação e invariantes

- `OrderLifecycle` representa `PENDING_PAYMENT`, `IN_PREPARATION`, `SHIPPED`, `DELIVERED`, `CANCELLED` e `PAID` histórico, com transições permitidas explícitas. `PAID` não é destino de novas transições.
- `OrderPaymentEventService` mantém a verificação de Payment autoritativo, valor, provider, lock, reserva Catalog e idempotência. Approval agora grava `IN_PREPARATION`; rejeição continua `CANCELLED`. Replay de approval já aplicado em estado aprovado não consome reserva novamente.
- A migration aditiva `V202609281900__order_canonical_lifecycle.sql` acrescenta timestamps, ator UUID e correlação UUID para preparação, envio, entrega e cancelamento, sem editar migrations aplicadas. O ator de eventos Payment é o identificador estável `spacefit:order:payment-event`; não é identidade do cliente. Checks vinculam pagamento, estado, cronologia e presença da auditoria. A atualização com `FOR UPDATE` e predicado de origem mantém a decisão serializada.
- `legacy_lifecycle=true` marca linhas `PAID` e `CANCELLED` existentes durante o upgrade. Seus timestamps/atores não são inventados. Linhas `PENDING_PAYMENT` existentes permanecem pendentes e, após aprovação, seguem o novo estado. Novos registros recebem `legacy_lifecycle=false` por padrão. A API de consulta preserva status históricos e ownership.

## Compatibilidade, backfill e rollback

O backfill altera somente o marcador de legado para linhas antigas já resolvidas; IDs, valores, status e `payment_resolved_at` ficam intactos. A migration foi executada sobre linhas `PENDING_PAYMENT`, `PAID` e `CANCELLED` da versão anterior em PostgreSQL 18 Testcontainers. Nenhum acesso a dados de staging/produção foi feito; a distribuição real deverá ser inventariada antes de rollout. Se surgir um estado antigo fora dos checks da versão anterior, a migração deve parar e o caso deve ser classificado, sem inferir conversão.

Após novas aprovações, downgrade de binário para a versão que só reconhece `PAID` é incompatível com `IN_PREPARATION`. Rollback operacional deve manter binário compatível ou fazer correção forward-only, após interromper processamento de novos eventos e avaliar os dados; não remover colunas ou reescrever estados históricos. Isso é plano de compatibilidade, não autorização de deploy.

## Validação executada

Ambiente: Windows, Java `24.0.2` (compilação `--release 21`), Maven `3.9.16`, PostgreSQL `18-alpine` via Testcontainers; profile Spring `default`, Docker Compose desativado nos testes de integração. Provider `FAKE` para o caminho local; nenhuma credencial ou chamada real ao Mercado Pago.

Comando final, no diretório `code/back/spacefit`:

```text
mvn -Dtest=OrderLifecycleTest,OrderLifecycleMigrationTest,OrderPaymentEventIntegrationTest,OrderPaymentEndToEndIntegrationTest,OrderCheckoutPaymentIntegrationTest,OrderPaymentServiceTest,CheckoutControllerTest,OrderPaymentControllerTest test
```

Maven terminou com exit code **0**, `BUILD SUCCESS`, **21 testes, 0 failures, 0 errors, 0 skipped**, duração total `01:23 min`. Os oito XML `TEST-com.spacefit.order.*.xml` correspondentes em `code/back/spacefit/target/surefire-reports/` foram lidos diretamente: contagens por classe `1+1+5+1+5+4+2+2=21`. A migration foi aplicada em schema vazio pela aplicação e testada sobre dados legados antes de aplicar a versão nova. Testes cobriram replay, mismatch financeiro, rollback transacional, ownership de consulta, rejeição de envio inválido e estado `IN_PREPARATION` observado pela consulta.

O consumidor `orderPaymentView.ts` do storefront foi alinhado para encerrar o polling de pagamento nos estados `IN_PREPARATION`, `SHIPPED` e `DELIVERED`, mantendo `PAID` histórico e `CANCELLED`. A descrição de preparação agora distingue a aprovação do Payment. O script canônico do workspace `code/front` é `corepack pnpm test`; `corepack pnpm test apps/storefront/src/features/payment/orderPaymentView.test.ts` terminou com **3/3** testes verdes. `corepack pnpm test` integral terminou com **70/70** testes verdes em 22 arquivos, cobrindo checkout client, commercial retry e card attempt. `corepack pnpm --filter @space-fit/storefront typecheck` terminou com exit code 0. Uma tentativa anterior no sandbox não conseguiu carregar `vitest.config.ts` por acesso negado ao diretório; a execução válida fora desse limite é a evidência frontend. Não houve instalação nem mudança de configuração.

Regressão backend integral no mesmo código, em `code/back/spacefit`: `mvn test`, sem filtro, skip ou exclusão. Exit code **0**, `BUILD SUCCESS`, **598 testes, 0 failures, 0 errors, 0 skipped**, duração Maven **04:07 min**. Os **155 XML Surefire** em `target/surefire-reports/` foram somados diretamente e confirmam as mesmas contagens. Esta execução inclui os testes dirigidos acima e os módulos adjacentes; os relatórios são artefatos locais ignorados pelo Git. O gate histórico da Sprint 3 tinha 595 testes; os três testes novos da 001 elevam a contagem a 598. Nenhuma falha histórica de migration, event_publication, Catalog ou CSRF reapareceu.

Execuções anteriores desta mesma Task: 7 testes dirigidos verdes; a primeira rodada ampliada teve 13 testes com 1 erro na fixture nova (`order_number` UUID de 36 caracteres para `VARCHAR(32)`), sem defeito de produção. A fixture passou a usar a sequence oficial; a rodada repetida teve 13/13 verdes. A execução final acima inclui a alteração posterior de auditoria/correlação. Mensagens de falha de publicação e resubmissão nos logs de integração são esperadas pelo teste `failedReservationConsumptionCanBeReplayedFromRegistry`; não correspondem a failure Surefire.

## Segurança, limites e conclusão

O cliente não define estado, ator, timestamp nem Payment. O handler verifica Payment e referência antes de transicionar; escrita exige lock e estado anterior exato. A migration conserva legado sem dados sintéticos de auditoria. Não houve alteração de autenticação, CSRF, provider, Refund, secrets, staging ou produção; não houve cobrança. `ORDER-ALIGNMENT-002/004/005`, Cancellation/Return, PENDs legais e gates de release continuam separados.

Os quatro Acceptance Criteria foram comprovados: estados e auditoria representáveis/persistidos, estratégia de dados legados testada, approval iniciando `IN_PREPARATION`, e transições inválidas rejeitadas por domínio e constraints. Os testes dirigidos, a regressão backend e frontend, a revisão de contrato, segurança, migration e diff sustentam o DoD. A Task não implementa transições autorizadas de envio/entrega nem conclui fulfillment, Refund, staging ou `RELEASE READY`.

`graphify update .` terminou com exit code 0 após as alterações de código; grafo com 12.936 nós e 34.823 relações. A extração AST informou que os arquivos SQL não contribuíram diretamente ao grafo por ausência de `tree_sitter_sql`; a migration foi inspecionada e testada diretamente em PostgreSQL. `git diff --check` passou. A busca focal por padrões de credenciais no diff e arquivos novos não encontrou secret. Issue #136 foi fechada como completed com evidência; Project `Status=Done`, `Sprint=Sprint 4`. `ORDER-ALIGNMENT-002` permanece READY WITH OPEN DEPENDENCIES por `MESSAGING-RELIABILITY-001` e `PEND-TECH-010`; nenhuma Task adicional ficou READY por 001 isoladamente.
