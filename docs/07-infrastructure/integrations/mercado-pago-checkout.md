# Mercado Pago — Checkout Transparente assíncrono

Mercado Pago faz parte do módulo Payment via **Checkout Transparente pela Orders API**. O [owner decidiu](../../09-management/decisions/phase-18-mercado-pago-checkout.md) que o checkout do MVP deve usar a integração real. Para **novos** Payments de Order, o runtime registra `MercadoPagoCheckoutAvailability` somente com `SPACEFIT_PAYMENT_MERCADO_PAGO_CHECKOUT_ENABLED=true` e os pré-requisitos locais verificados. A chave é `false` por padrão; credenciais preenchidas sozinhas não ativam a seleção. A integração ainda não foi validada em staging e não está liberada para produção. O [runbook](../../08-operations/payment-rollout.md) separa essa seleção local dos gates externos. O cliente não escolhe o provider.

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

O endpoint valida `x-signature` e `x-request-id`, responde `200` após gravar um ponteiro idempotente da order e rejeita assinatura inválida com `401`. Sem o segredo configurado, responde `503`. Um worker consulta `GET /v1/orders/{id}` com o Access Token, verifica referência da tentativa, valor, país/moeda e transação, e só então atualiza Payment/PaymentAttempt. Falhas transitórias ficam na inbox com nova tentativa; o payload do webhook não é autoridade para aprovação.

## 5. Variáveis locais e AWS

Use `.env` local ignorado pelo Git ou secret manager. O arquivo sozinho não é carregado automaticamente pelo Spring Boot; a IDE/launcher precisa importar as variáveis.

```dotenv
MERCADO_PAGO_ACCESS_TOKEN=TEST-...
MERCADO_PAGO_PUBLIC_KEY=TEST-...
MERCADO_PAGO_WEBHOOK_SECRET=...
MERCADO_PAGO_NOTIFICATION_URL=https://SEU_HOST/api/v1/payments/webhooks/mercado-pago
SPACEFIT_PAYMENT_MERCADO_PAGO_CHECKOUT_ENABLED=false
SPACEFIT_MESSAGING_QUEUE_URLS=<CustomerRegistrationQueueUrl>,<IdentityRegistrationQueueUrl>,<PaymentProcessingQueueUrl>
```

O storefront recebe o provider pela Order. Para cartão, usa a Public Key informada no build como `VITE_MERCADO_PAGO_PUBLIC_KEY`; o backend não expõe hoje um endpoint público para essa chave. Access Token e segredo de webhook não chegam ao bundle.

Com a chave desligada, o resolvedor seleciona `FAKE` para novos Orders conforme o comportamento de ambientes isolados. Com a chave ligada, o processo exige as quatro propriedades Mercado Pago completas e válidas, cifra de instruções configurada, worker/handler, controller de webhook e recuperação/reconciliação ligados no contexto Spring e, no transporte AWS, a URL da fila Payment no inventário de filas. Falha nesse gate impede a inicialização; não há fallback para `FAKE`. Valores inválidos da configuração Mercado Pago também impedem a inicialização sem expor seus conteúdos. A verificação local de beans e configuração não prova conectividade, credenciais válidas, webhook público, fila/DLQ operacional ou checkout ponta a ponta; estes são gates de staging em `PAYMENT-CHECKOUT-002`. A chave não controla processamento de Payments Mercado Pago já persistidos: worker, webhook, lookup e recovery continuam pelo provider armazenado. Não desligue as credenciais nem a chave de cifra enquanto houver tentativas pendentes.

No profile local, o mesmo application handler pode ser acionado pelo transporte local após commit. No profile AWS, apenas o consumer SQS equivalente fica ativo, evitando processamento duplicado.

### Teste isolado da Orders API sem webhook

É possível validar a credencial de **teste** e a Orders API antes de concluir o checkout SPACE-FIT. Com o Access Token de `Testes > Credenciais de teste` no `.env`, execute no PowerShell a partir de `code/back/spacefit`:

```powershell
.\scripts\mercado-pago-pix-smoke.ps1 -TestCredentialsConfirmed
```

O script cria a order Pix simulada definida pela documentação oficial (R$ 50,00, comprador de teste `APRO`) e consulta seu status por até 30 segundos. Exibe somente a chave de idempotência, o ID e o status, sem imprimir credenciais, QR Code ou resposta bruta. Se uma tentativa perder a resposta de rede, execute novamente com `-IdempotencyKey <chave exibida>` para reutilizar a mesma order. Ele não passa pelo Payment do SPACE-FIT e não ativa Mercado Pago no checkout; serve somente para verificar a API externa. Execute apenas após confirmar que o Access Token é de teste.

## 6. Cartão

- o worker aceita uma instrução efêmera JSON cifrada com `token`, `paymentMethodId`, `payerEmail` e `installments`; esses quatro campos são obrigatórios e não incluem PAN/CVV;
- `POST /v1/orders` usa `processing_mode=automatic`, valor BRL calculado no servidor e `attemptId` em `external_reference` e `X-Idempotency-Key`;
- um `201` com IDs e valores conferidos grava `externalOrderId`/`externalPaymentId` e deixa a tentativa `PENDING_PROVIDER`, mesmo se a resposta indicar `processed`; somente a futura consulta autenticada `GET /v1/orders/{id}` confirmará o resultado;
- erro HTTP, timeout ou resposta inconsistente mantém o mesmo attempt para retry/reconciliação; `402` não é tratado como recusa comercial;
- inicializar `MercadoPago.js` somente com Public Key;
- nunca renderizar/armazenar PAN ou CVV em estado global, analytics, logs ou storage do navegador;
- enviar ao SPACE-FIT somente token efêmero, payment method, parcelas e identificação mínima;
- desabilitar duplo submit e reutilizar `clientRequestId` após timeout da mesma solicitação;
- em recusa terminal, criar nova PaymentAttempt e novo token; nunca reutilizar token consumido/expirado.

## 7. Pix

- a conta Mercado Pago precisa possuir chave Pix cadastrada;
- a instrução efêmera cifrada contém apenas `payerEmail`; o worker cria a order com `id=pix`, `type=bank_transfer`, `processing_mode=automatic` e vencimento solicitado de 24 horas;
- `attemptId` é usado como `X-Idempotency-Key` e `external_reference`; valor e moeda vêm do Payment, nunca da instrução do cliente;
- `PaymentAttempt` fica `PENDING_PROVIDER` com IDs externos antes do ACK da fila, inclusive quando a resposta ainda não traz QR Code;
- quando presentes, somente `qr_code` (copia e cola), `qr_code_base64` e `ticket_url` são guardados na tabela `payment.pix_instruction`; a URL é restrita ao domínio Mercado Pago e a consulta interna exige que a tentativa seja Pix, pendente e não expirada;
- o vencimento exposto é conservador, calculado a partir da criação da tentativa e da duração `PT24H`; uma order que processar depois poderá ter prazo real maior;
- `GET /api/v1/orders/{orderId}` expõe esses campos allowlisted apenas para o dono da Order e para Pix pendente, nunca o payload completo do provider;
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
