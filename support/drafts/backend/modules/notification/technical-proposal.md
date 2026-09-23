# Notification Module — Technical Documentation

> **Classificação documental:** DRAFT / NOT IMPLEMENTED. O módulo descrito não foi encontrado no código atual; preserve este arquivo como proposta, não como comportamento existente.

## 1. Objetivo

O módulo `notification` prepara e envia comunicações derivadas de fatos confirmados sem se tornar fonte oficial do negócio. No MVP ele mantém o texto/link de WhatsApp do cliente e envia e-mails operacionais à loja: um e-mail-recibo quando uma compra é confirmada e um alerta quando uma variante entra em estoque baixo. No profile AWS, os eventos chegam pela SQS exclusiva de Notification.

## 2. Escopo e não escopo

### Incluído

- consumo idempotente de eventos Order;
- `PreparedNotification`;
- template WhatsApp versionado;
- URL segura para redirecionamento do frontend;
- consulta com ownership;
- atualização/supersession após cancelamento.
- consumo idempotente de `OrderConfirmed`, `SaleCompleted` e `StockChanged`;
- e-mail-recibo para o endereço configurado da loja, com itens e totais da compra online ou de balcão;
- e-mail de estoque baixo ao proprietário/loja quando o saldo disponível cruza o limite mínimo;
- provider de e-mail atrás de uma porta `EmailSender`, com status, tentativa e erro auditáveis.

### Não incluído

- WhatsApp Business API;
- push e SMS;
- anexos, PDF ou documento fiscal;
- armazenamento de PickupCode;
- fonte oficial de pedido/ticket;
- S3/PDF/impressão.

`OrderTicket` permanece no módulo Order porque é documento do aggregate. Notification poderá futuramente transportar/renderizar uma projeção, mas não controla seus dados canônicos.

## 3. Arquitetura

```text
com.spacefit.notification
├── domain
│   └── preparednotification
├── application
│   ├── eventhandler
│   ├── whatsapp
│   ├── email
│   └── query
├── infrastructure
│   ├── persistence
│   ├── messaging/local
│   └── messaging/sqs
└── api
```

Não depende sincronicamente de Order. O evento possui dados mínimos. Profiles local e AWS chamam o mesmo handler.

## 4. Modelo

### PreparedNotification

| Atributo | Tipo | Regra |
|---|---|---|
| `id` | UUID | PK |
| `eventId` | UUID | idempotência |
| `type` | NotificationType | ORDER_WHATSAPP_SHARE etc. |
| `channel` | NotificationChannel | WHATSAPP_LINK ou EMAIL |
| `customerId` | UUID? | ownership apenas para comunicação do cliente |
| `referenceType` | String | ORDER, COUNTER_SALE ou STOCK |
| `referenceId` | UUID | id da origem |
| `templateVersion` | int | inicia 1 |
| `content` | String | texto preparado sem code |
| `status` | PreparedNotificationStatus | PREPARED/SENT/FAILED/SUPERSEDED |
| `createdAt` | Instant | UTC |
| `updatedAt` | Instant | UTC |

### ProcessedMessage

Unique consumer/eventId na mesma transação da preparação.

### Enums

- `NotificationType`: ORDER_WHATSAPP_SHARE, ORDER_READY_NOTICE (future), ORDER_CANCELLED_NOTICE (future), STORE_PURCHASE_RECEIPT e STORE_LOW_STOCK_ALERT.
- `NotificationChannel`: WHATSAPP_LINK, EMAIL; WHATSAPP_BUSINESS/PUSH futuros.
- `PreparedNotificationStatus`: PREPARED, SENT, FAILED, SUPERSEDED.

### EmailDelivery

Registra `notificationId`, destinatário mascarável, providerMessageId opcional, número da tentativa, `sentAt`, `lastErrorCode` e `nextRetryAt`. O endereço completo e o corpo do e-mail não devem ser escritos em logs.

## 5. UML

```plantuml
@startuml
title Notification Module

class PreparedNotification <<Aggregate>> {
  id: UUID
  eventId: UUID
  type: NotificationType
  channel: NotificationChannel
  customerId: UUID
  referenceType: String
  referenceId: UUID
  templateVersion: int
  content: String
  status: PreparedNotificationStatus
  createdAt: Instant
  updatedAt: Instant
  +supersede()
}

class ProcessedMessage <<Idempotency>> {
  consumerName: String
  eventId: UUID
  processedAt: Instant
}

class EmailDelivery <<Delivery>> {
  notificationId: UUID
  attemptCount: int
  providerMessageId: String?
  sentAt: Instant?
  nextRetryAt: Instant?
}

PreparedNotification ..> ProcessedMessage : created in same transaction
PreparedNotification "1" *-- "0..1" EmailDelivery
@enduml
```

## 6. Mensagem WhatsApp

Template v1:

```text
Olá! Finalizei meu pedido na Space Fit.

Pedido: #SF-00000128
Cliente: Maria
Tipo: Retirada
Total: R$ 189,80
```

Regras:

1. Order precisa existir e estar CONFIRMED antes do evento.
2. Número/nome/fulfillment/total vêm do evento versionado.
3. Total formatado `pt-BR`, BRL.
4. **PickupCode nunca aparece**.
5. Não incluir endereço completo, cost, payment ID ou detalhes desnecessários.
6. WhatsApp não altera status nem confirma pedido.
7. Texto armazenado pode ser reconstituído por template/version; mudança não altera mensagem histórica sem decisão.
8. Nome da loja/cliente tem sanitização de controle/limite, sem interpretar HTML.

### Link

```text
https://wa.me/{SPACEFIT_WHATSAPP_NUMBER}?text={urlEncodedMessage}
```

- número oficial vem de configuração, somente dígitos com DDI;
- não inventar/versionar número;
- usar encoder de query, não concatenação manual;
- permitir somente host/scheme fixos (`https://wa.me`), prevenindo open redirect;
- response pode retornar `url` e `message` para preview;
- se número não configurado, recurso fica indisponível de forma clara.

## 7. E-mails operacionais da loja

O destinatário vem de `SPACEFIT_STORE_NOTIFICATION_EMAIL` (ou configuração equivalente validada). O usuário não escolhe o destinatário no request de venda/checkout.

### Recibo de compra

`OrderConfirmed` e `SaleCompleted` geram `STORE_PURCHASE_RECEIPT`. O assunto identifica o canal e o número público. O corpo contém somente: canal Online/Balcão, número, data/hora, itens, quantidades, preços unitários, subtotal, desconto, taxa de entrega quando aplicável e total. Para pedido online pode incluir nome do cliente e tipo de atendimento, mas nunca endereço completo, PickupCode, custo, paymentId ou segredo.

O recibo é operacional para a loja; não é documento fiscal, PDF nem fonte oficial da compra. Um mesmo `eventId` não pode produzir dois envios.

### Estoque baixo

`StockChanged` gera `STORE_LOW_STOCK_ALERT` somente quando `availableQuantity` cruza de acima do mínimo para `<= minimumStock`. Enquanto a variante continuar baixa, novos movimentos não repetem o e-mail. Depois de reposição acima do mínimo, uma nova queda pode gerar outro alerta. O corpo informa produto/variante, SKU, saldo disponível, mínimo configurado e instante da alteração; nunca inclui custo.

### Entrega e retry

O consumer SQS valida e persiste idempotência/notificação antes de chamar `EmailSender`. Falha transitória não remove a mensagem da fila e segue retry/DLQ; falha permanente registra `FAILED` e vai para DLQ conforme política. No profile local, o mesmo handler é acionado por listener local, sem SQS, para preservar o comportamento.

## 8. Eventos consumidos

### OrderConfirmed

Cria/garante `ORDER_WHATSAPP_SHARE` PREPARED e envia um `STORE_PURCHASE_RECEIPT` por e-mail. Unique `(eventId,type,channel)` e também regra de uma mensagem atual por reference/type.

### SaleCompleted

Envia um `STORE_PURCHASE_RECEIPT` com o resumo da venda de balcão. `SaleUpdated` e `SaleDeleted` podem gerar avisos de correção separados no futuro, mas não reenviam silenciosamente o recibo original.

### StockChanged

Avalia a transição para estoque baixo e envia `STORE_LOW_STOCK_ALERT` somente no cruzamento do limite.

### OrderCancelled

Marca a mensagem de compartilhamento PREPARED como SUPERSEDED para não incentivar envio de pedido cancelado. No MVP não envia aviso automático.

### OrderReadyForPickup/OrderDelivered

Contratos consumíveis/preparação futura, mas sem envio no MVP. Nunca carregam PickupCode.

Transporte: listener local ou `{env}-spacefit-notification-v1` SQS/DLQ, mutuamente exclusivos.

## 9. Casos de uso

- `PrepareOrderWhatsAppShare`.
- `SupersedeOrderWhatsAppShare`.
- `GetOwnOrderWhatsAppShare`.
- `GetOrderNotificationAdmin` opcional/operacional.
- `ApplyOrderEvent` via handler idempotente.
- `SendStorePurchaseReceipt`.
- `SendStoreLowStockAlert`.
- `ApplySaleEvent` e `ApplyStockEvent` via handlers idempotentes.

## 10. API pública interna

Nenhuma API Java pública é necessária no MVP. A integração de entrada ocorre por eventos; a saída é REST própria. Se outro módulo precisar de status de comunicação no futuro, será criada uma query interface mínima sem expor repository/content sensível.

## 11. REST API

### CUSTOMER own

| Método/URL | Objetivo | Códigos |
|---|---|---|
| `GET /api/v1/orders/{orderId}/whatsapp-share` | obter message/url preparada própria | `200`, `401`, `404` not ready/not own, `409` superseded, `503` config ausente |

O frontend só exibe redirecionamento depois de Order confirmado. Pedido deve estar no banco antes do link.

### Admin

| Método/URL | Permission | Objetivo |
|---|---|---|
| `GET /api/v1/admin/orders/{orderId}/notifications` | ORDER_READ_ALL | consultar status/preparações sem secrets |

Não há POST “send WhatsApp” no MVP.

## 12. DTOs

- `WhatsAppShareResponse`: orderId, message, url, preparedAt, templateVersion;
- `PreparedNotificationAdminResponse`;
- event payload adapter;
- `StorePurchaseReceiptModel`, `StoreLowStockAlertModel` internos;
- não retorna event raw, customer data extra, PickupCode ou config interna.

## 13. Repositories, transações e concorrência

- `PreparedNotificationRepository`: by event/type, reference/customer/status;
- `ProcessedMessageRepository`;
- `EmailDeliveryRepository`;
- ambos internos.

Consumer valida e prepara a entrega de forma idempotente. O envio usa uma chave idempotente baseada em notificationId/eventId quando suportada pelo provider. Se o commit falhar, a SQS tenta novamente; se `DeleteMessage` falhar após envio, `ProcessedMessage`/`EmailDelivery` impedem um segundo e-mail.

## 14. Segurança

- customerId do principal é incluído na query;
- outro customer recebe 404;
- admin permission específica;
- URL host fixo e número config validado;
- conteúdo não aceita input do request;
- PickupCode possui teste negativo em payload/template/log;
- endpoint usa no-store se mensagem contiver PII mínima;
- não registrar URL completa se contiver nome/pedido em logs públicos.
- destinatário da loja vem apenas de configuração validada;
- templates escapam conteúdo e não aceitam HTML arbitrário do evento;
- e-mails de estoque não contêm custo e recibos não contêm PickupCode/endereço completo.

## 15. Exceptions

- `PreparedNotificationNotFoundException` → 404;
- `NotificationSupersededException` → 409;
- `NotificationConfigurationException` → 503;
- `UnsupportedNotificationEventVersionException` → DLQ;
- `InvalidNotificationPayloadException` → DLQ/permanent.
- `EmailProviderTemporaryException` → retry SQS;
- `EmailProviderPermanentException` → FAILED/DLQ.

## 16. Migrations/testes

Migration cria prepared_notification, processed_message, email_delivery, uniques/índices/limits.

Testes:

- template exato/BRL/Retirada/Entrega;
- link URL encoded/host fixo/config ausente;
- PickupCode nunca aparece;
- mensagem só após OrderConfirmed;
- OrderCancelled supersede;
- duplicata local/SQS uma preparação;
- Customer A consulta Order B bloqueado;
- AWS/local same handler, retry/DLQ;
- OrderConfirmed e SaleCompleted enviam um e-mail-recibo cada;
- recibo lista itens/quantidades/totais e não inclui dados proibidos;
- StockChanged envia alerta apenas ao cruzar o mínimo, rearma após reposição e não gera spam;
- duplicata SQS não duplica e-mail;
- provider temporariamente indisponível faz retry e provider permanentemente inválido vai para DLQ;
- controllers/repository/Modulith.

## 17. Decisões/evoluções

- WhatsApp é link preparado, não integração.
- Notification não é fonte do ticket/order.
- E-mail operacional é automático, assíncrono e não participa da transação de compra/estoque.
- SQS transporta o evento; quem envia o e-mail é o consumer Notification através de `EmailSender`.
- Falha de e-mail não reverte pedido, venda ou movimento de estoque.
- Futuro: WhatsApp Business, push, template consent/opt-in e anexos.
