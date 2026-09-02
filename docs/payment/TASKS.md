# Payment Module — Implementation Tasks

## 1. Domain

- [ ] Criar Payment com reference, provider, status, amount, external ID, timestamps e version.
- [ ] Criar enums Provider/Status/ReferenceType.
- [ ] Implementar state machine e idempotência de resultado repetido.
- [ ] Validar BigDecimal BRL positivo/scale.
- [ ] Definir ProviderResult/failureCode allowlisted.

## 2. Application

- [ ] Implementar create pending idempotente por referência.
- [ ] Implementar processor de PaymentCreated.
- [ ] Implementar approve/reject e publicação de eventos.
- [ ] Implementar create-and-process Fake para CounterSale.
- [ ] Implementar cancel pending.
- [ ] Implementar consultas admin.
- [ ] Manter refund apenas como contrato futuro não exposto.

## 3. Infrastructure

- [ ] Definir porta interna `PaymentProvider`.
- [ ] Implementar FakePaymentProvider idempotente e server-driven.
- [ ] Configurar modo/outcome por profile/injeção, não request público.
- [ ] Criar adapter JPA/repository/locks.
- [ ] Não criar MercadoPago client/bean.
- [ ] Preparar config validation sem secret hardcoded.

## 4. API

- [ ] Expor PaymentApi/PaymentQueryApi como named interfaces.
- [ ] Criar DTOs internos específicos.
- [ ] Implementar GET `/api/v1/admin/payments` e detalhe.
- [ ] Não criar endpoint CUSTOMER para alterar status/outcome.
- [ ] Não expor provider payload/credencial.

## 5. Database

- [ ] Criar schema `payment` e tabela Payment.
- [ ] Criar unique reference e partial unique external ID.
- [ ] Criar checks amount/currency/status/provider.
- [ ] Criar índices status/date/reference.
- [ ] Validar Flyway/Hibernate/PostgreSQL.

## 6. Events

- [ ] Criar PaymentCreated/Approved/Rejected v1.
- [ ] Registrar processor/Order listener no Publication Registry.
- [ ] Preservar correlation/eventId.
- [ ] Testar duplicata/idempotência.
- [ ] Documentar PaymentRefunded sem implementá-lo prematuramente.

## 7. Security

- [ ] Proteger admin por PAYMENT_READ.
- [ ] Impedir mass assignment de amount/status/provider outcome.
- [ ] Garantir logs sem credenciais/raw payload.
- [ ] Validar que API interna só é chamada por módulos permitidos.

## 8. Validation

- [ ] Validar provider ativo (somente FAKE).
- [ ] Validar reference type/id e amount/currency.
- [ ] Detectar create repetido com amount divergente.
- [ ] Distinguir erro transitório de rejeição real.

## 9. Tests

- [ ] Testar Payment/state machine unitariamente.
- [ ] Testar create idempotente/conflito.
- [ ] Testar Fake approve/reject e replay.
- [ ] Testar cliente não controla outcome.
- [ ] Testar post-commit Event Registry/retry.
- [ ] Testar PaymentApproved/Rejected duplicados.
- [ ] Testar integração Order consume/release.
- [ ] Testar CounterSale synchronous Fake.
- [ ] Testar permissions/admin controllers/repository.
- [ ] Executar module/architecture tests.

## 10. Integration

- [ ] Integrar Order → PaymentApi sem ciclo.
- [ ] Integrar Sales → PaymentApi.
- [ ] Garantir Payment não importa Order/Sales.
- [ ] Testar referenceType routing dos eventos.
- [ ] Não provisionar payment SQS no MVP.

## 11. Definition of Done

- [ ] Fake provider processa de forma idempotente.
- [ ] Order/Sales usam PaymentApi sem acoplamento a provider.
- [ ] Eventos de resultado são confiáveis/retryable.
- [ ] Cliente não manipula amount/status/outcome.
- [ ] Mercado Pago permanece não implementado, mas porta está pronta.
- [ ] Migrations/testes/Modulith passam.
- [ ] Documentação está atualizada.

