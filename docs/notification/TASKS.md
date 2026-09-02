# Notification Module — Implementation Tasks

## 1. Domain

- [ ] Criar PreparedNotification com type/channel/status/template/version/content.
- [ ] Criar ProcessedMessage idempotente.
- [ ] Definir enums somente com valores ativos/reservados documentados.
- [ ] Implementar supersede idempotente.
- [ ] Proibir PickupCode/secret no conteúdo.

## 2. Application

- [ ] Implementar handler OrderConfirmed → WhatsAppShare PREPARED.
- [ ] Implementar OrderCancelled → SUPERSEDED.
- [ ] Preparar handlers futuros sem enviar mensagens.
- [ ] Implementar consulta própria/admin.
- [ ] Formatar total BRL/template v1.
- [ ] Gerar URL wa.me com encoding/host fixo.

## 3. Infrastructure

- [ ] Criar repositories JPA internos.
- [ ] Criar adapters listener local e SQS para o mesmo handler.
- [ ] Implementar idempotência transacional/ACK.
- [ ] Validar configuração do número oficial.
- [ ] Configurar queue/DLQ/filter policy conforme Messaging.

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
- [ ] Criar índices ownership/reference/status.
- [ ] Validar migrations/PostgreSQL.

## 6. Events

- [ ] Consumir OrderConfirmed/Cancelled e contratos previstos.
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

## 8. Validation

- [ ] Validar dados mínimos/event type/version.
- [ ] Sanitizar limites/caracteres do template.
- [ ] Validar BRL/fulfillment/public number.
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

## 10. Integration

- [ ] Consumir evento sem OrderRepository/API direta.
- [ ] Integrar SNS subscription notification.
- [ ] Expor link ao frontend somente quando prepared.
- [ ] Confirmar que WhatsApp nunca altera Order.

## 11. Definition of Done

- [ ] Pedido confirmado gera mensagem/link correto e idempotente.
- [ ] PickupCode nunca é incluído.
- [ ] Pedido cancelado invalida preparação.
- [ ] Ownership e configuração estão seguros.
- [ ] Nenhuma API WhatsApp oficial foi implementada.
- [ ] Migrations/testes/Modulith/SQS passam.
- [ ] Documentação está atualizada.

