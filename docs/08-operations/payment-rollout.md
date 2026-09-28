# Payment — operação e rollout Fake/Mercado Pago

## Decisão de produto e estado da implementação

O [owner decidiu em 2026-09-24](../09-management/decisions/phase-18-mercado-pago-checkout.md) que o checkout do MVP deve usar a integração real Mercado Pago, não `FAKE`. Esta é a meta de release, não prova de ativação. A configuração local observada na Phase 18 é parcial e a validade/carga efetiva das credenciais não foi comprovada; veja a [evidência sem valores sensíveis](../../support/evidence/release/phase-18-mercado-pago-checkout-2026-09-24.md). O gate abaixo continua obrigatório.

### Estado atual do runtime

**Mercado Pago pode ser selecionado localmente por configuração explícita; continua NO-GO para checkout de staging/produção até os gates correspondentes.**
O resolvedor exige configuração Mercado Pago completa **e** o bean
`MercadoPagoCheckoutAvailability`. O bean só é registrado com
`SPACEFIT_PAYMENT_MERCADO_PAGO_CHECKOUT_ENABLED=true`, configuração completa/válida,
cifra de instruções configurada, componentes de processamento, webhook e reconciliação ligados
e, para transporte AWS, URL da fila Payment no inventário de filas. A chave é
`false` por padrão. Preencher apenas as quatro variáveis Mercado Pago não ativa cobranças.
Quando a chave está ligada e algum pré-requisito falta, o processo falha na inicialização
sem usar `FAKE` silenciosamente. Uma chave com valor diferente de `true` ou `false`
também falha. Os testes `MercadoPagoConfigurationTest`,
`MercadoPagoCheckoutConfigurationTest` e `MercadoPagoCheckoutSelectionIntegrationTest`
validam a seleção local; `OrderPaymentEndToEndIntegrationTest` valida o fluxo Fake.
O [relatório de validação](../../support/evidence/testing/payment-validation-2026-09-13.md) distingue testes locais de operação real.

| Configuração no backend | Disponibilidade do checkout | Novo Payment de Order | CounterSale |
|---|---|---|---|
| Chave desligada e configuração ausente/parcial | ausente | FAKE apenas em ambiente isolado/teste | FAKE |
| Chave desligada e configuração completa | ausente | FAKE apenas em ambiente isolado/teste | FAKE |
| Chave ligada e pré-requisitos locais completos | presente | MERCADO_PAGO | FAKE |
| Chave ligada e pré-requisito ausente/inválido | ausente | aplicação falha na inicialização | aplicação falha na inicialização |
| Valor Mercado Pago fornecido inválido ou chave malformada | qualquer | aplicação falha na inicialização | aplicação falha na inicialização |

O desligamento da chave afeta somente a admissão de novos Payments; o provider de cada
Payment já criado permanece persistido. Não use configuração parcial como rollback de
uma implantação já ativa: ela pode impedir a reconciliação de tentativas existentes.

## Preparação de cada ambiente

1. Mantenha credenciais de teste e produção em ambientes separados. Nunca copie
   valores para documentação, logs, tickets ou comandos de diagnóstico.
2. Configure no backend `MERCADO_PAGO_ACCESS_TOKEN`, `MERCADO_PAGO_PUBLIC_KEY`,
   `MERCADO_PAGO_WEBHOOK_SECRET` e `MERCADO_PAGO_NOTIFICATION_URL`. A URL deve ser
   HTTPS pública e terminar em `/api/v1/payments/webhooks/mercado-pago`. O `.env`
   local é apenas um modelo: o launcher precisa carregar suas variáveis. Em
   `localhost`, sem URL pública, mantenha FAKE.
3. Para Mercado Pago, configure `SPACEFIT_PAYMENT_INSTRUCTION_KEY_ID` e
   `SPACEFIT_PAYMENT_INSTRUCTION_KEY_BASE64` para o armazenamento efêmero cifrado.
   Confirme que a chave ativa continua disponível enquanto houver instruções
   pendentes. Não inspecione nem registre o conteúdo dessas instruções.
4. No profile AWS, inclua `PaymentProcessingQueueUrl` no
   `SPACEFIT_MESSAGING_QUEUE_URLS`. O nome
   `SPACEFIT_PAYMENT_PROCESSING_QUEUE_URL` não é consumido pela aplicação.
   Configure a role para a fila e a publicação no tópico. Verifique a fila,
   DLQ, filtro SNS e policy de origem no template
   [`infra/aws/spacefit-messaging.yaml`](../../infra/aws/spacefit-messaging.yaml).
5. Informe `PaymentAlarmTopicArn` na stack para que o alarme da DLQ envie
   notificação; com o valor padrão vazio, o alarme existe sem ação de aviso.
6. Configure `VITE_MERCADO_PAGO_PUBLIC_KEY` no **build do storefront** com a
   Public Key correspondente ao mesmo ambiente. O backend não oferece hoje
   endpoint público para entregar essa chave. Ela é pública; Access Token e
   segredo de webhook permanecem somente no backend.

## Ensaio FAKE — gate atual

1. Execute `MercadoPagoConfigurationTest` e `OrderPaymentEndToEndIntegrationTest`.
   Confirme ausência de erro de configuração.
2. Crie um checkout de teste no storefront; confira `Order PENDING_PAYMENT`,
   `Payment PENDING`, provider `FAKE` e total calculado pelo servidor.
3. Envie uma tentativa `FAKE`; espere `202 Accepted` e acompanhe o GET da Order.
   Confirme `Payment APPROVED`, `Order PAID` e consumo único da reserva.
4. Repita o mesmo `clientRequestId` e a mesma mensagem local; não deve haver
   outra tentativa nem novo consumo. Outra sessão de customer não deve obter o
   pedido.
5. Se houver `RETRYABLE_ERROR`, mantenha a mesma tentativa em processamento;
   apenas `REJECTED` ou `CANCELLED` permitem retry comercial com novo ID.

## Gate de seleção local e validação externa

Para testar a seleção **sem rede ou cobrança**, use somente dados fictícios e
`SPACEFIT_PAYMENT_MERCADO_PAGO_CHECKOUT_ENABLED=true` num processo local isolado.
O bean verifica propriedades, cifra, componentes de worker/recovery/reconciliação e,
no transporte AWS, a presença da URL da fila Payment. A presença desses elementos
não demonstra operação externa. Não use essa chave em produção por efeito desta Task.

Antes de habilitar tráfego de teste em staging autorizado e considerar o provider validado,
é necessário comprovar todos os itens:

- checkout e worker funcionam com cartão e Pix usando apenas credenciais de
  **teste**, sem PAN/CVV no backend e sem dados de pagamento na Outbox/SQS;
- backend e build do storefront usam Public Keys do mesmo ambiente;
- URL pública recebe webhook `order` com assinatura válida e responde sem
  confiar no status recebido; a reconciliação consulta a Orders API;
- armazenamento efêmero cifrado, worker e recovery estão ativos; uma mensagem
  em DLQ gera aviso operacional e não vira recusa comercial;
- testes de duplicata, timeout, webhook antes do worker, Pix pendente/expirado,
  recusa de cartão e divergência de referência/valor/moeda passam;
- um checkout de teste completo chega a `Order PAID` por resultado reconciliado,
  e o GET de outro customer não expõe a Order;
- o plano de monitoramento e rollback abaixo foi exercitado em staging.

Após provisionar e autorizar o ambiente, implante primeiro em staging. Valide uma
tentativa Pix e uma de cartão de teste, observando `QUEUED → PROCESSING →
PENDING_PROVIDER → APPROVED` (ou recusa terminal verdadeira). O `202` não
confirma cobrança. Libere produção somente após inspeção dos resultados de
staging, fila/DLQ, webhook, publicação de eventos e reserva da Order. Não use o
script isolado de smoke da Orders API como prova de checkout SPACE-FIT: ele não
passa por Order, Payment ou webhook da aplicação.

## Monitoramento e resposta

- Observe mensagens visíveis na DLQ, idade de `QUEUED`/`PROCESSING`, tentativas
  `RETRYABLE_ERROR`, pendências de webhook/recovery e publicações de eventos
  falhas. O alarme do template dispara quando a DLQ tem mensagem visível; a
  notificação depende de `PaymentAlarmTopicArn`.
- Ao investigar timeout ou mensagem em DLQ, consulte o estado da tentativa e
  reconcilie pela Orders API antes de qualquer retry manual. Nunca deduza recusa
  ou aprovação pela ausência de webhook, pelo relógio local ou pela DLQ.
- Preserve `attemptId`, `clientRequestId`, IDs externos e correlação para
  diagnóstico; não registre token, QR copia-e-cola, payload bruto ou credenciais.
- Consulte também a [página oficial de status do Mercado Pago](https://status.mercadopago.com/)
  durante incidentes externos.

## Reversão segura

Se a versão habilitada para Mercado Pago apresentar erro, pare de criar **novos**
Payments Mercado Pago desligando a chave de admissão na implantação controlada.
Mantenha o Access Token, segredo de webhook, chave de cifra, worker, recovery e fila
operacionais para reconciliar Orders Mercado Pago já criadas. Não apague
tentativas, mensagens ou instruções pendentes; não gere outra cobrança para uma
tentativa de resultado remoto incerto. Confirme que novos checkouts usam FAKE e
que os pagamentos Mercado Pago antigos continuam chegando a um estado final.

O flag é por processo/implantação, não por cliente. Todas as instâncias que admitem
novos checkouts precisam compartilhar a mesma configuração; se divergirem, podem
criar Payments com providers diferentes no mesmo período. A desativação deve ser
coordenada entre instâncias e não altera o provider de Payments persistidos.

O fallback de novos Payments para `FAKE` descrito acima é comportamento técnico atual, **não** um plano aprovado para continuar compras reais do MVP. A decisão de checkout real exige que o plano de reversão produtiva seja revisto e validado em staging antes de liberar tráfego; esta Phase não o definiu nem o executou.
