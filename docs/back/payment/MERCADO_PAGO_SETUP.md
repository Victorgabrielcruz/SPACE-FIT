# Mercado Pago — Checkout Transparente assíncrono

Mercado Pago faz parte do módulo Payment via **Checkout Transparente pela Orders API**. A integração fica pré-configurada no código: enquanto as configurações necessárias não forem informadas, o checkout usa `FAKE`. Quando estiverem completas e válidas, o backend passa a usar Mercado Pago automaticamente; o cliente não escolhe o provider. O storefront tokeniza cartão com `MercadoPago.js`, solicita uma tentativa, recebe `202 Accepted` e acompanha o processamento por SNS/SQS.

## 1. Criar a aplicação de teste

1. Entre em **Suas integrações** no painel de desenvolvedores do Mercado Pago.
2. Crie uma aplicação para pagamentos online, produto Checkout API/Checkout Transparente, usando a **Orders API**.
3. Copie a **Public Key** de teste para a configuração do backend; somente ela e a disponibilidade do provider serão expostas ao storefront.
4. Copie o **Access Token** de teste somente para o gerenciador de segredos do backend.
5. Nunca coloque Access Token ou segredo de webhook no Git, em DTOs, logs ou mensagens de suporte.

A Public Key identifica a aplicação no navegador e não autoriza chamadas privadas. PAN, validade e CVV são enviados diretamente pelo SDK do Mercado Pago para gerar um token efêmero; nunca passam pelo backend SPACE-FIT.

## 2. Preparar infraestrutura e URL HTTPS

Provisionar:

- SNS business topic já usado pela Outbox;
- SQS Standard `{env}-spacefit-payment-processing-v1`;
- DLQ `{env}-spacefit-payment-processing-dlq-v1`;
- subscription com raw delivery e filtro `eventType=payment.attempt-requested`;
- webhook público: `https://SEU_HOST/api/v1/payments/webhooks/mercado-pago`.

O evento e a mensagem SQS carregam apenas `attemptId`, `paymentId`, `correlationId` e metadados não sensíveis. O token efêmero fica cifrado no banco por curto período e é apagado após consumo ou expiração.

`localhost` não é uma URL válida para webhook. Em desenvolvimento, use túnel HTTPS controlado ou o simulador HTTP dos testes.

## 3. Fluxo assíncrono

1. `POST /api/v1/checkout` cria Order, reserva e Payment `PENDING` na mesma transação.
2. O frontend gera `clientRequestId` e, para cartão, tokeniza os campos com `MercadoPago.js`.
3. `POST /api/v1/orders/{orderId}/payment-attempts` cria/reutiliza PaymentAttempt `QUEUED` e grava `payment.attempt-requested` na Outbox.
4. A API retorna `202 Accepted` com `attemptId` e `statusUrl` sem esperar o Mercado Pago.
5. O dispatcher publica depois do commit; a subscription entrega à SQS de Payment.
6. O worker bloqueia a tentativa, muda para `PROCESSING` e chama `POST /v1/orders`.
7. `attemptId` é enviado como `X-Idempotency-Key` e `external_reference`.
8. O worker persiste IDs externos, status e instruções Pix allowlisted antes de confirmar a mensagem.
9. O frontend consulta `GET /api/v1/orders/{orderId}` até estado terminal ou Pix pendente com QR Code.
10. Webhook e consulta `GET /v1/orders/{id}` reconciliam o estado definitivo.

SQS é at-least-once. Duplicidade é esperada e não pode criar nova cobrança. Timeout ou erro de rede vira `RETRYABLE_ERROR`/reconciliação, nunca rejeição comercial automática. Mensagem em DLQ representa falha técnica e exige correção/redrive; não cancela o pedido por si só.

## 4. Configurar o webhook

1. Em **Suas integrações > Webhooks**, informe a URL de teste e selecione o tópico `order`.
2. Copie a chave secreta gerada para validação da assinatura.
3. Repita a configuração para produção somente ao publicar a integração.

O endpoint valida `x-signature` e `x-request-id`, responde `200`/`201` rapidamente e agenda/processa a reconciliação idempotente. O backend consulta `/v1/orders/{id}` e compara `external_reference`, valor e moeda antes de alterar Payment/PaymentAttempt. O payload recebido não é autoridade para aprovação.

## 5. Variáveis locais e AWS

Use `.env` local ignorado pelo Git ou secret manager. O arquivo sozinho não é carregado automaticamente pelo Spring Boot; a IDE/launcher precisa importar as variáveis.

```dotenv
MERCADO_PAGO_ACCESS_TOKEN=TEST-...
MERCADO_PAGO_PUBLIC_KEY=TEST-...
MERCADO_PAGO_WEBHOOK_SECRET=...
MERCADO_PAGO_NOTIFICATION_URL=https://SEU_HOST/api/v1/payments/webhooks/mercado-pago
SPACEFIT_PAYMENT_PROCESSING_QUEUE_URL=https://sqs.REGION.amazonaws.com/ACCOUNT/dev-spacefit-payment-processing-v1
```

O storefront consulta a configuração pública do backend para conhecer a disponibilidade do provider e receber a Public Key; não recebe Access Token nem segredo de webhook.

Antes de informar todas as configurações exigidas, o backend permanece em FAKE e o storefront não oferece cartão/Pix. Configuração parcial mantém esse fallback; valores preenchidos mas inválidos devem ser corrigidos antes de ativar Mercado Pago. Não há flag adicional para alternar providers.

No profile local, o mesmo application handler pode ser acionado pelo transporte local após commit. No profile AWS, apenas o consumer SQS equivalente fica ativo, evitando processamento duplicado.

## 6. Cartão

- inicializar `MercadoPago.js` somente com Public Key;
- nunca renderizar/armazenar PAN ou CVV em estado global, analytics, logs ou storage do navegador;
- enviar ao SPACE-FIT somente token efêmero, payment method, issuer, parcelas e identificação mínima;
- desabilitar duplo submit e reutilizar `clientRequestId` após timeout da mesma solicitação;
- em recusa terminal, criar nova PaymentAttempt e novo token; nunca reutilizar token consumido/expirado.

## 7. Pix

- a conta Mercado Pago precisa possuir chave Pix cadastrada;
- o worker cria a Order com método Pix e PaymentAttempt fica `PENDING_PROVIDER` enquanto aguarda pagamento;
- `OrderResponse` pode expor QR Code, copia-e-cola e expiração, mas nunca payload completo do provider;
- o frontend usa polling até aprovação, rejeição ou expiração e permite copiar o código com feedback acessível.

## 8. Checklist antes de produção

- separar credenciais de teste e produção;
- cadastrar e validar URLs HTTPS e tópico `order`;
- habilitar SSE da SQS, IAM mínimo e DLQ monitorada;
- garantir que EventEnvelope/SQS/logs não contenham token, CPF completo ou payload bruto;
- testar duplo clique, request HTTP interrompido e entrega SQS duplicada;
- testar timeout antes/depois da aceitação do Mercado Pago;
- testar webhook antes da resposta do worker e eventos fora de ordem;
- comparar referência, valor e BRL antes de aprovar;
- testar Pix aprovado, expirado e QR ainda não disponível;
- medir idade da mensagem, tempo QUEUED/PROCESSING e profundidade/DLQ;
- executar avaliação de qualidade do Mercado Pago com pagamento de teste recente;
- rotacionar imediatamente qualquer segredo exposto.

## Referências oficiais

- [Checkout Transparente via Orders API](https://www.mercadopago.com/developers/pt/docs/checkout-api-orders/overview)
- [Configurar ambiente](https://www.mercadopago.com/developers/pt/docs/checkout-api-orders/development-environment)
- [Integrar meios de pagamento](https://www.mercadopago.com/developers/pt/docs/checkout-api-orders/payment-integration)
- [Pix](https://www.mercadopago.com/developers/pt/docs/checkout-api-orders/payment-integration/pix)
- [Notificações da Orders API](https://www.mercadopago.com/developers/pt/docs/checkout-api-orders/notifications)
- [Modelo de processamento](https://www.mercadopago.com/developers/pt/docs/checkout-api-orders/integration-model)
- [Webhooks e validação de assinatura](https://www.mercadopago.com/developers/pt/docs/your-integrations/notifications/webhooks)
