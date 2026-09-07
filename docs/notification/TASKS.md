# Notification Module — Implementation Tasks

## 1. Domain

- [ ] Criar PreparedNotification com type/channel/status/template/version/content.
- [ ] Criar ProcessedMessage idempotente.
- [ ] Definir enums somente com valores ativos/reservados documentados.
- [ ] Implementar supersede idempotente.
- [ ] Proibir PickupCode/secret no conteúdo.
- [ ] Criar tipos STORE_PURCHASE_RECEIPT e STORE_LOW_STOCK_ALERT com canal EMAIL.
- [ ] Criar EmailDelivery e estados PREPARED/SENT/FAILED.

## 2. Application

- [ ] Implementar handler OrderConfirmed → WhatsAppShare PREPARED.
- [ ] Implementar OrderCancelled → SUPERSEDED.
- [ ] Preparar handlers futuros sem enviar mensagens.
- [ ] Implementar consulta própria/admin.
- [ ] Formatar total BRL/template v1.
- [ ] Gerar URL wa.me com encoding/host fixo.
- [ ] Implementar OrderConfirmed/SaleCompleted → e-mail-recibo da loja.
- [ ] Implementar StockChanged → alerta somente no cruzamento do estoque mínimo.
- [ ] Implementar rearme do alerta após reposição acima do mínimo.

## 3. Infrastructure

- [ ] Criar repositories JPA internos.
- [ ] Criar adapters listener local e SQS para o mesmo handler.
- [ ] Implementar idempotência transacional/ACK.
- [ ] Validar configuração do número oficial.
- [ ] Configurar queue/DLQ/filter policy conforme Messaging.
- [ ] Implementar porta EmailSender e adapter do provider configurado.
- [ ] Validar SPACEFIT_STORE_NOTIFICATION_EMAIL sem permitir destinatário vindo do evento/request.
- [ ] Implementar retry/DLQ e idempotência de envio.

## 4. API

- [ ] Criar WhatsAppShareResponse/AdminResponse.
- [ ] Implementar GET own `/api/v1/orders/{id}/whatsapp-share`.
- [ ] Implementar GET admin notifications.
- [ ] Não criar endpoint de send no MVP.
- [ ] Definir 404 not-ready/not-own, 409 superseded e 503 config.

## 5. Database

- [ ] Criar schema notification.
- [ ] Criar prepared_notification com uniques por event/type/channel/reference.
- [ ] Criar processed_message unique consumer/event.
- [ ] Criar email_delivery com tentativa/status/provider_message_id/erro.
- [ ] Criar índices ownership/reference/status.
- [ ] Validar migrations/PostgreSQL.

## 6. Events

- [ ] Consumir OrderConfirmed, SaleCompleted, StockChanged, OrderCancelled e contratos previstos.
- [ ] Validar envelope/version.
- [ ] Preservar correlation/eventId.
- [ ] Testar duplicata/retry/DLQ.
- [ ] Garantir profiles local/AWS mutuamente exclusivos.

## 7. Security

- [ ] Buscar prepared message por orderId+currentCustomerId.
- [ ] Bloquear Customer A em Order B.
- [ ] Proteger admin por ORDER_READ_ALL.
- [ ] Fixar host wa.me e validar número.
- [ ] Evitar logs de URL/message/PII.
- [ ] Criar teste que PickupCode nunca aparece.
- [ ] Mascarar destinatário e não registrar corpo do e-mail em logs.

## 8. Validation

- [ ] Validar dados mínimos/event type/version.
- [ ] Sanitizar limites/caracteres do template.
- [ ] Validar BRL/fulfillment/public number.
- [ ] Validar itens/quantidades/totais do recibo e dados de variante/limite do alerta.
- [ ] Classificar erro permanent/retryable.

## 9. Tests

- [ ] Testar template/link encoding/config.
- [ ] Testar Order persistido/confirmado antes da preparação.
- [ ] Testar PickupCode ausente em message/event/log.
- [ ] Testar cancel supersede.
- [ ] Testar duplicata local/SQS.
- [ ] Testar ownership/permissions.
- [ ] Testar DLQ/version inválida.
- [ ] Testar repository/controller/module architecture.
- [ ] Testar recibo de compra online e de balcão.
- [ ] Testar alerta no cruzamento do mínimo, ausência de spam e rearme após reposição.
- [ ] Testar que duplicata SQS não duplica e-mail e falha segue retry/DLQ.

## 10. Integration

- [ ] Consumir evento sem OrderRepository/API direta.
- [ ] Integrar SNS subscription notification.
- [ ] Incluir SaleCompleted e StockChanged no filter policy da fila Notification.
- [ ] Expor link ao frontend somente quando prepared.
- [ ] Confirmar que WhatsApp nunca altera Order.

## 11. Definition of Done

- [ ] Pedido confirmado gera mensagem/link correto e idempotente.
- [ ] PickupCode nunca é incluído.
- [ ] Pedido cancelado invalida preparação.
- [ ] Compra confirmada envia um e-mail-recibo idempotente para a loja.
- [ ] Entrada em estoque baixo envia um único alerta até a próxima reposição.
- [ ] Ownership e configuração estão seguros.
- [ ] Nenhuma API WhatsApp oficial foi implementada.
- [ ] Migrations/testes/Modulith/SQS passam.
- [ ] Documentação está atualizada.
