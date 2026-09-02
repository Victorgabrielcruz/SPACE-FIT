# Notification Module — Technical Documentation

## 1. Objetivo

O módulo `notification` prepara comunicações derivadas de fatos confirmados sem tornar canal externo fonte oficial do negócio. No MVP ele prepara texto/link WhatsApp; não chama a API oficial nem envia mensagem automaticamente.

## 2. Escopo e não escopo

### Incluído

- consumo idempotente de eventos Order;
- `PreparedNotification`;
- template WhatsApp versionado;
- URL segura para redirecionamento do frontend;
- consulta com ownership;
- atualização/supersession após cancelamento.

### Não incluído

- WhatsApp Business API;
- email, push e SMS;
- retry de provider externo;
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
| `channel` | NotificationChannel | WHATSAPP_LINK no MVP |
| `customerId` | UUID | ownership externo |
| `referenceType` | String | ORDER |
| `referenceId` | UUID | orderId |
| `templateVersion` | int | inicia 1 |
| `content` | String | texto preparado sem code |
| `status` | PreparedNotificationStatus | PREPARED/SUPERSEDED |
| `createdAt` | Instant | UTC |
| `updatedAt` | Instant | UTC |

### ProcessedMessage

Unique consumer/eventId na mesma transação da preparação.

### Enums

- `NotificationType`: ORDER_WHATSAPP_SHARE, ORDER_READY_NOTICE (future), ORDER_CANCELLED_NOTICE (future).
- `NotificationChannel`: WHATSAPP_LINK; WHATSAPP_BUSINESS/EMAIL/PUSH futuros.
- `PreparedNotificationStatus`: PREPARED, SUPERSEDED; SENT/FAILED só com provider real.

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
  status: NotificationStatus
  createdAt: Instant
  updatedAt: Instant
  +supersede()
}

class ProcessedMessage <<Idempotency>> {
  consumerName: String
  eventId: UUID
  processedAt: Instant
}

PreparedNotification ..> ProcessedMessage : created in same transaction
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

## 7. Eventos consumidos

### OrderConfirmed

Cria/garante `ORDER_WHATSAPP_SHARE` PREPARED. Unique `(eventId,type,channel)` e também regra de uma mensagem atual por reference/type.

### OrderCancelled

Marca a mensagem de compartilhamento PREPARED como SUPERSEDED para não incentivar envio de pedido cancelado. No MVP não envia aviso automático.

### OrderReadyForPickup/OrderDelivered

Contratos consumíveis/preparação futura, mas sem envio no MVP. Nunca carregam PickupCode.

Transporte: listener local ou notification SQS/DLQ, mutuamente exclusivos.

## 8. Casos de uso

- `PrepareOrderWhatsAppShare`.
- `SupersedeOrderWhatsAppShare`.
- `GetOwnOrderWhatsAppShare`.
- `GetOrderNotificationAdmin` opcional/operacional.
- `ApplyOrderEvent` via handler idempotente.

## 9. API pública interna

Nenhuma API Java pública é necessária no MVP. A integração de entrada ocorre por eventos; a saída é REST própria. Se outro módulo precisar de status de comunicação no futuro, será criada uma query interface mínima sem expor repository/content sensível.

## 10. REST API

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

## 11. DTOs

- `WhatsAppShareResponse`: orderId, message, url, preparedAt, templateVersion;
- `PreparedNotificationAdminResponse`;
- event payload adapter;
- não retorna event raw, customer data extra, PickupCode ou config interna.

## 12. Repositories, transações e concorrência

- `PreparedNotificationRepository`: by event/type, reference/customer/status;
- `ProcessedMessageRepository`;
- ambos internos.

Consumer valida/inserir idempotency/preparar em uma transação. Se commit falhar, SQS retry. Se DeleteMessage falhar, processed key transforma duplicata em ACK sem novo efeito.

## 13. Segurança

- customerId do principal é incluído na query;
- outro customer recebe 404;
- admin permission específica;
- URL host fixo e número config validado;
- conteúdo não aceita input do request;
- PickupCode possui teste negativo em payload/template/log;
- endpoint usa no-store se mensagem contiver PII mínima;
- não registrar URL completa se contiver nome/pedido em logs públicos.

## 14. Exceptions

- `PreparedNotificationNotFoundException` → 404;
- `NotificationSupersededException` → 409;
- `NotificationConfigurationException` → 503;
- `UnsupportedNotificationEventVersionException` → DLQ;
- `InvalidNotificationPayloadException` → DLQ/permanent.

## 15. Migrations/testes

Migration cria prepared_notification, processed_message, uniques/índices/limits.

Testes:

- template exato/BRL/Retirada/Entrega;
- link URL encoded/host fixo/config ausente;
- PickupCode nunca aparece;
- mensagem só após OrderConfirmed;
- OrderCancelled supersede;
- duplicata local/SQS uma preparação;
- Customer A consulta Order B bloqueado;
- AWS/local same handler, retry/DLQ;
- controllers/repository/Modulith.

## 16. Decisões/evoluções

- WhatsApp é link preparado, não integração.
- Notification não é fonte do ticket/order.
- Sem envio automático evita credencial/API fora do escopo.
- Futuro: WhatsApp Business, email, push, template consent/opt-in, delivery receipt e provider idempotency.
