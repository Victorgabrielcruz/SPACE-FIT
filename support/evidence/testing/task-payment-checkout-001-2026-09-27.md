# TASK-PAYMENT-CHECKOUT-001 — evidência da Phase 16 (2026-09-27)

## Snapshot e alcance

- Branch: `feat/sprint-02`; SHA de base: `d41d1fbe2a429c0170d2637575b9c0e4dd30b7af`.
- Ambiente: Windows/PowerShell, Java 24.0.2, Maven 3.9.16, Docker Desktop 28.3.3, PostgreSQL 18.6 efêmero via Testcontainers. Testes locais, sem credencial real, rede Mercado Pago, cobrança, deploy ou staging.
- A árvore estava limpa antes da Task. O trabalho atual permanece sem commit e sem push, conforme instrução do owner; o SHA identifica a base, e o diff identifica a implementação ainda local.

## Comportamento anterior e causa

`OrderCheckoutApplicationService` chamava `PaymentApi.createPending`; o resolvedor em `PaymentInfrastructureConfiguration` exigia `MercadoPagoProperties.isComplete()` e um bean `MercadoPagoCheckoutAvailability`. O HEAD de base tinha apenas a interface, sem registro do bean. Mesmo com as quatro propriedades presentes, novos Payments de Order usavam `FAKE`. `PaymentAttempt` e o provider escolhido já eram persistidos; worker, webhook e recovery existentes não dependiam do resolvedor para tentativas antigas.

## Implementação e regras verificadas

`SPACEFIT_PAYMENT_MERCADO_PAGO_CHECKOUT_ENABLED` vale `false` por padrão. Somente `true` registra o bean de disponibilidade. O gate verifica configuração Mercado Pago completa/válida, cifra de instruções configurada e componentes Spring de handler, worker, webhook, lookup/recovery e reconciliação. Com transporte AWS, exige também uma URL de fila com o nome do recurso Payment do template. Se o operador pedir ativação e um pré-requisito falhar, a inicialização falha; não seleciona `FAKE` por fallback. Valor de chave diferente de `true`/`false` também falha. Com a chave desligada, o comportamento `FAKE` preexistente para novos Orders permanece para testes/ambientes isolados; CounterSale continua `FAKE`.

O provider de Payment já persistido não é recalculado. Desligar a chave impede novas admissões Mercado Pago e mantém worker, webhook, lookup e recovery independentes dela. Credenciais e chave de cifra precisam permanecer operacionais para tentativas antigas. A configuração de várias instâncias deve ser uniforme; isso ainda não foi provado em staging.

## Execução

O primeiro `mvnw.cmd` local falhou antes dos testes por configuração do wrapper; a primeira chamada Maven no sandbox falhou ao resolver o parent POM por bloqueio de rede. Repetição com acesso ao Maven Central compilou o projeto. Na primeira integração nova houve uma falha de asserção por arredondamento de `Instant` no PostgreSQL (nano para microssegundos); a asserção foi ajustada para verificar identidade, provider e valor, sem modificar comportamento de produção. A repetição passou.

| Comando Maven (`code/back/spacefit`) | Resultado |
| --- | --- |
| `-Dtest=MercadoPagoConfigurationTest,MercadoPagoCheckoutConfigurationTest,MercadoPagoCheckoutSelectionIntegrationTest,ArchitectureVerificationTest test` | 14 testes, 0 falhas, 0 erros, 0 skips. Configuração, admissão, falha de startup, persistência do provider e fronteiras de módulo. |
| `-Dtest=PaymentAttemptRecoveryIntegrationTest,PaymentAttemptQueueIntegrationTest,OrderCheckoutPaymentIntegrationTest,OrderPaymentEndToEndIntegrationTest,CounterSalePaymentIntegrationTest,MercadoPagoOrderReconciliationTest,OrderWebhookReconciliationIntegrationTest test` | 24 testes, 0 falhas, 0 erros, 0 skips. Recuperação/reconciliação com admissão desligada, idempotência/outbox, Order e CounterSale. |
| `-Dtest=PaymentAttemptRecoveryIntegrationTest,OrderPaymentEndToEndIntegrationTest,CounterSalePaymentIntegrationTest test` | 9 testes, 0 falhas, 0 erros, 0 skips, após ajuste de parsing da chave de ativação. |

Clientes Mercado Pago foram substituídos por doubles na integração de seleção; nenhum teste executou `POST /v1/orders` ou consulta externa. Não foi executada a suíte backend integral de `QUALITY-GATE-004`.

## Segurança e limites

- Testes usam identificadores e valores fictícios. Nenhum `.env`, token, segredo ou chave real foi lido, impresso ou versionado. O diff foi revisado sem material sensível.
- O flag é por processo/implantação, não por cliente nem por Payment antigo. Credenciais completas, componentes locais e URL de fila configurada não provam que conta, webhook, SQS/DLQ ou conexão externa funcionam.
- A validação real em sandbox/staging pertence a `PAYMENT-CHECKOUT-002` e depende de `INFRASTRUCTURE-READINESS-004/005` e `PEND-INFRA-001`. A jornada storefront ponta a ponta pertence a `003`. Nenhuma delas foi executada aqui.
- `QUALITY-GATE-004`, segurança, operações, regras de Order e requisitos legais permanecem gates independentes. Refund não foi alterado; `RELEASE NOT READY` permanece.

## Rastreabilidade

Task [PAYMENT-CHECKOUT-001](../../../docs/09-management/implementation/epics/EPIC-PAYMENT-CHECKOUT/tasks/TASK-PAYMENT-CHECKOUT-001-enable-real-order-provider.md); decisão do owner de 2026-09-24; FR-001, BR-001, UC-001; NFR-001/003/005/006/013; ADR-002/004/007. Artefatos: `MercadoPagoCheckoutConfiguration`, `AttemptInstructionCipher.isConfigured()`, os dois testes novos e as atualizações de configuração, integração, API, arquitetura e runbook.
