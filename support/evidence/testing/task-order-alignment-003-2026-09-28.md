# TASK-ORDER-ALIGNMENT-003 — execução da Phase 16 (2026-09-28)

## Baseline e contrato

Branch `feat/sprint-04`, base `5c8ce20ade3dbf958e27b5b59954bd830e56cd88` (`ORDER-ALIGNMENT-001` Done, remoto reconciliado e working tree limpa antes da 003). ADR-005, FR-003, BR-024 e CONF-003 decidem que custo externo de entrega não integra Order, Payment ou Refund. Antes desta Task, `OrderCheckoutApplicationService` somava `spacefit.order.delivery-fee` ao subtotal em DELIVERY, criava Payment com esse total e gravava a taxa; a migration antiga exigia `total=subtotal+delivery_fee`. `CheckoutResponse` expunha `deliveryFee`. PEND-LEGAL-001/002 continuam gates de release, não decisão desta implementação.

## Implementação e compatibilidade

- O checkout continua obtendo preços, quantidades e disponibilidade do Cart/Catalog do servidor, sob o mesmo lock por `requestId`. Para todo novo `PICKUP` ou `DELIVERY`, calcula `subtotal` dos itens cotados, `deliveryFee=0.00` e `total=subtotal`; `Payment` pendente recebe exatamente esse total. A configuração antiga `spacefit.order.delivery-fee` não participa mais do cálculo. O cliente não possui preço, total ou taxa em `CreateCheckoutRequest`/`CheckoutCommand`.
- A migration aditiva `V202609282000__order_delivery_finance_compatibility.sql` mantém `delivery_fee` e `total` históricos, acrescenta `legacy_delivery_fee` com default false, marca linhas antigas com taxa positiva e impede taxa positiva em linhas sem esse marcador. A constraint antiga de `total=subtotal+delivery_fee` continua válida: registros novos satisfazem com taxa zero. Nenhuma migration aplicada foi reescrita e nenhum valor histórico foi recalculado.
- `CheckoutOrderView` e o campo HTTP `deliveryFee` foram mantidos para consumidores antigos. Novas respostas de checkout devolvem zero; retry de checkout existente lê taxa e total persistidos, e `GET /orders/{orderId}` continua lendo o total histórico sem expor taxa separada. O storefront deixa de sugerir que entrega será cobrada pelo Spacefit; a alteração é informativa e não substitui o aceite versionado da Task 004.
- Rollback de binário que volte a escrever taxa positiva encontra a nova constraint; rollout/rollback operacional exige binário compatível ou roll-forward. Não houve alteração de Refund, que permanece fora do escopo e ainda não está pronto.

## Validação

Ambiente: Windows, Java `24.0.2` com compilação `--release 21`, Maven `3.9.16`, PostgreSQL `18-alpine` via Testcontainers, profile Spring `default`. Provider local FAKE; nenhuma credencial real, chamada ao Mercado Pago ou cobrança.

Comando backend dirigido em `code/back/spacefit`:

```text
mvn -Dtest=OrderCheckoutPaymentIntegrationTest,OrderDeliveryFinanceMigrationTest,CheckoutControllerTest,OrderPaymentEndToEndIntegrationTest test
```

Execução final: exit code 0, `BUILD SUCCESS`, **10 testes, 0 failures, 0 errors, 0 skipped**, duração Maven `01:14 min`. O teste de DELIVERY mantém de propósito a propriedade antiga `spacefit.order.delivery-fee=7.50` e prova `subtotal=total=24.00`, `deliveryFee=0.00`, Payment `24.00`, endereço pertencente ao cliente e retry idempotente. Um teste adicional simula um Order/Payment histórico com taxa `7.50` e total `31.50` persistidos e comprova que replay do checkout e leitura por ownership devolvem esses mesmos valores. O teste de migration começa em `V202609281900`, insere um Order DELIVERY com taxa `7.50` e total `31.50`, aplica a nova migration e prova que o histórico não mudou, novo registro tem taxa zero e tentativa de gravar nova taxa positiva sem marcador legado é rejeitada. A primeira rodada dirigida, anterior ao teste adicional de replay, tinha 9/0/0/0 e também passou.

Regressão backend integral no mesmo código: `mvn test`, sem filtro, skip ou exclusão. Execução final: exit code **0**, `BUILD SUCCESS`, **600 testes, 0 failures, 0 errors, 0 skipped**, duração `04:18 min`. Os **156 XML Surefire** em `target/surefire-reports/` foram somados diretamente, confirmando as mesmas contagens, inclusive 6 testes em `OrderCheckoutPaymentIntegrationTest` e 1 em `OrderDeliveryFinanceMigrationTest`. O gate anterior no commit da 001 tinha 598 testes; os testes novos de migration e replay elevam o total a 600. A primeira execução integral da 003, anterior ao teste de replay, tinha 599/0/0/0 e também passou. Os relatórios Surefire são artefatos locais ignorados pelo Git. Mensagens de Hikari no shutdown dos containers e aviso de encerramento do fork Surefire não são failures de testes.

Frontend em `code/front`: `corepack pnpm test packages/api-client/src/checkout/checkout-client.test.ts` passou **3/3**; o teste comprova que a requisição envia apenas seleção, modo de recebimento, endereço e `requestId`, sem valores financeiros. `corepack pnpm test` passou **70/70** em 22 arquivos. `corepack pnpm --filter @space-fit/storefront typecheck` e `corepack pnpm --filter @space-fit/contracts typecheck` passaram com exit code 0. Uma tentativa inicial de Vitest no sandbox falhou ao carregar `vitest.config.ts` por acesso negado, antes de executar testes; a execução posterior no ambiente necessário é a evidência válida. Não houve instalação nem alteração de configuração de testes.

## Segurança, limites e conclusão

O cliente não define total nem Payment; valor vem exclusivamente de quote server-side e é comparado com o Payment criado. O lock/idempotência por request e a leitura do Order persistido em retry permanecem. A migration conserva o histórico e falha fechada para novos registros com taxa positiva sem marcador legado. Não houve mudança em autenticação, autorização, CSRF, Refund ou provider. A Task satisfaz os quatro Acceptance Criteria: novos cálculos excluem entrega, histórico interpretável, cliente sem autoridade sobre charge e compatibilidade comprovada em PostgreSQL/API/frontend. Aceite versionado, política legal, checkout real E2E, staging e release continuam pendentes; não há declaração `RELEASE READY`.

`graphify update .` terminou com exit code 0 após o código final: 12.948 nós, 34.864 relações. A extração AST informou que 43 arquivos SQL não contribuíram diretamente ao grafo por ausência de `tree_sitter_sql`; a migration foi revisada e validada diretamente em PostgreSQL. `git diff --check` passou, e a busca focal de padrões de credenciais no diff e arquivos novos não encontrou secret. O task-index tem 79 IDs únicos: 11 Done, 0 Ready, 16 Ready with open dependencies e 52 Blocked. `ORDER-ALIGNMENT-004` continua com PEND-LEGAL-001/002 e validação externa; `ORDER-ALIGNMENT-005` continua dependente de 002/004 e Messaging. Nenhuma Task adicional ficou Ready.

Issue #138 foi fechada como completed com comentário e descrição reconciliados; GitHub Project `Status=Done`, `Sprint=Sprint 4`, Epic `EPIC-ORDER-ALIGNMENT`. O Epic permanece aberto com 2 de 5 subissues concluídas.
