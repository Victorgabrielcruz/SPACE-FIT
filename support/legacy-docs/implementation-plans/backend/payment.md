# Payment Module — Implementation Tasks

## 1. Domain

- [ ] Criar Payment com reference, provider, status, amount, timestamps e version.
- [x] Criar PaymentAttempt com clientRequestId, método, status, IDs externos, expiração e version.
- [x] Permitir múltiplas tentativas por Payment e deduplicar `(paymentId, clientRequestId)` no domínio; a constraint de banco fica na seção Database.
- [ ] Criar enums Provider/Status/ReferenceType.
- [x] Criar enums PaymentMethod e PaymentAttemptStatus.
- [ ] Implementar state machine e idempotência de resultado repetido.
- [ ] Validar BigDecimal BRL positivo/scale.
- [x] Definir ProviderResult/failureCode allowlisted.

## 2. Application

- [x] Implementar create pending idempotente por referência.
- [x] Implementar criação idempotente de tentativa em estado QUEUED.
- [x] Persistir instrução efêmera de provider cifrada e com expiração.
- [ ] Implementar consumer `payment-processing` que chama o provider fora da request/transaction longa.
- [x] Processar `payment.attempt-requested v1` pelo handler local com Fake, retry técnico e deduplicação por evento/tentativa.
- [ ] Implementar approve/reject e publicação de eventos.
- [x] Implementar create-and-process Fake para CounterSale.
- [x] Implementar cancel pending.
- [x] Cancelar tentativa ainda QUEUED com o Payment; bloquear cancelamento de resultado remoto incerto e publicar PaymentCancelled v1 uma vez.
- [x] Definir retry terminal: nova tentativa somente com Payment PENDING após tentativa terminal; erro técnico reutiliza o mesmo attemptId; Payment terminal não reabre.
- [x] Implementar consultas admin paginadas e detalhe operacional seguro.
- [ ] Manter refund apenas como contrato futuro não exposto.

## 3. Infrastructure

- [x] Definir porta interna `PaymentProvider`.
- [x] Implementar FakePaymentProvider idempotente e server-driven.
- [x] Configurar modo/outcome por profile/injeção, não request público.
- [x] Criar adapter JPA/repository/locks.
- [ ] Criar adapter Checkout Transparente/Orders API condicional, sem contaminar domínio/API pública com tipos do SDK.
- [ ] Enviar `attemptId` como `X-Idempotency-Key` e `external_reference`.
- [ ] Persistir externalOrderId e IDs de transação antes do ACK da SQS.
- [ ] Validar configuração sem secret hardcoded e não ativar client/webhook remoto enquanto faltar configuração Mercado Pago.

## 4. API

- [ ] Expor PaymentApi/PaymentQueryApi como named interfaces.
- [ ] Criar DTOs internos específicos.
- [x] Expor em Order `POST /api/v1/orders/{orderId}/payment-attempts` com `202 Accepted`.
- [x] Expor em Order status da tentativa e instruções Pix allowlisted para polling.
- [x] Implementar GET `/api/v1/admin/payments` e detalhe.
- [ ] Implementar webhook Mercado Pago condicional e devolver resposta segura/idempotente.
- [ ] Não criar endpoint CUSTOMER para alterar status/outcome.
- [ ] Aceitar somente token efêmero do Mercado Pago; nunca PAN/CVV.
- [ ] Não expor provider payload/credencial.

## 5. Database

- [x] Criar schema `payment` e tabela Payment.
- [x] Criar tabela PaymentAttempt e storage cifrado/efêmero da instrução de provider.
- [x] Criar unique reference no Payment e partial unique externalOrderId no PaymentAttempt.
- [x] Criar unique `(payment_id, client_request_id)` e externalOrderId.
- [x] Criar checks amount/currency/status/provider.
- [x] Criar índices status/date/reference.
- [x] Validar Flyway/Hibernate/PostgreSQL.

## 6. Events

- [x] Criar PaymentCreated/Approved/Rejected v1.
- [x] Criar `payment.attempt-requested` v1 na Outbox para SNS/SQS.
- [ ] Registrar processor/Order listener no Publication Registry.
- [ ] Preservar correlation/eventId.
- [ ] Testar duplicata/idempotência.
- [ ] Documentar PaymentRefunded sem implementá-lo prematuramente.

## 7. Security

- [x] Proteger admin por PAYMENT_READ.
- [ ] Impedir mass assignment de amount/status/provider outcome.
- [ ] Garantir logs sem credenciais/raw payload.
- [ ] Garantir token efêmero fora de EventEnvelope, SQS, logs e respostas.
- [ ] Validar que API interna só é chamada por módulos permitidos.
- [x] Validar assinatura `x-signature`/`x-request-id` antes de processar webhook.
- [ ] Não confiar em retorno do SDK, polling do cliente nem status bruto recebido na notificação.

## 8. Validation

- [ ] Resolver provider no servidor: FAKE enquanto faltar configuração Mercado Pago; MERCADO_PAGO quando ela estiver completa e válida.
- [ ] Validar reference type/id e amount/currency.
- [ ] Detectar create repetido com amount divergente.
- [ ] Distinguir erro transitório de rejeição real.

## 9. Tests

- [ ] Testar Payment/state machine unitariamente.
- [x] Testar create idempotente/conflito.
- [x] Testar Fake approve/reject e replay.
- [ ] Testar cliente não controla outcome.
- [ ] Testar post-commit Event Registry/retry.
- [ ] Testar Outbox → SNS → SQS, entrega duplicada, visibility timeout e DLQ.
- [ ] Testar corrida worker/webhook sem regressão de estado.
- [ ] Testar expiração e remoção do token cifrado.
- [x] Testar PaymentApproved/Rejected duplicados.
- [ ] Testar integração Order consume/release.
- [x] Testar CounterSale synchronous Fake.
- [x] Testar permissions, consultas administrativas e repository de Payment.
- [ ] Testar Mercado Pago com HTTP simulado: Orders API, consulta, assinatura, replay e timeout.
- [ ] Testar divergência de external reference, amount e currency.
- [ ] Executar module/architecture tests.

## 10. Integration

- [x] Integrar o núcleo de checkout Order → PaymentApi sem ciclo.
- [ ] Integrar Sales → PaymentApi.
- [ ] Garantir Payment não importa Order/Sales.
- [ ] Testar referenceType routing dos eventos.
- [x] Definir queue/DLQ `payment-processing`, policy SNS e filter policy de `payment.attempt-requested` no template CloudFormation.
- [ ] Reutilizar o mesmo application handler no transporte local e no profile AWS.

## 11. Mercado Pago no MVP — Checkout Transparente

- [ ] Criar properties tipadas e seleção automática do Mercado Pago quando a configuração exigida estiver completa e válida, sem flag adicional.
- [ ] Manter FAKE com configuração ausente ou parcial; informar campos faltantes sem revelar valores e rejeitar valores fornecidos mas inválidos.
- [ ] Expor cartão de crédito, cartão de débito e Pix somente quando Mercado Pago estiver configurado; o cliente não escolhe o provider.
- [ ] Inicializar MercadoPago.js no storefront somente com Public Key.
- [ ] Tokenizar cartão de crédito/débito no navegador e enviar somente token, método, parcelas/emissor quando aplicável e identificação mínima; mapear `DEBIT_CARD` para `debit_card` na Orders API.
- [ ] Criar Order em `POST /v1/orders` com `processing_mode=automatic`.
- [ ] Implementar Pix e persistir/retornar QR Code, copia-e-cola e expiração de forma allowlisted.
- [ ] Configurar webhook do tópico `order` e `notification_url` HTTPS.
- [x] Consultar `GET /v1/orders/{id}` após webhook válido antes de aprovar/rejeitar.
- [x] Mapear estados externos para transições internas sem rejeitar em resposta ambígua.
- [x] Tratar webhook duplicado/fora de ordem e publicar cada transição uma única vez.
- [x] Recuperar timeout e tentativas sem entrega SQS por consulta à Orders API, confirmar expiração remota e alarmar a DLQ de Payment.
- [ ] Documentar configuração de teste/produção e rotação de segredo.
- [ ] Manter Checkout Pro/Bricks, cartões salvos, refund, disputa, assinatura e Point fora do MVP.

## 12. Definition of Done

- [x] Fake provider processa de forma idempotente.
- [ ] Order/Sales usam PaymentApi sem acoplamento a provider.
- [ ] Eventos de resultado são confiáveis/retryable.
- [ ] Cliente não manipula amount/status/outcome.
- [ ] Sem configuração externa, aplicação funciona integralmente com FAKE.
- [ ] Com configuração Mercado Pago completa, Checkout Transparente enfileira tentativas e confirma resultado somente por reconciliação segura.
- [ ] Request do storefront retorna `202` sem aguardar latência do Mercado Pago.
- [ ] Frontend acompanha QUEUED/PROCESSING/PENDING_PROVIDER por polling e permite retry terminal seguro.
- [ ] Migrations/testes/Modulith passam.
- [ ] Documentação está atualizada.
