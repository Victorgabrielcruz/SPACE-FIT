# Order Module — Implementation Tasks

## 1. Domain

- [ ] Criar aggregate Order com valores BigDecimal, status, fulfillment, timestamps e version.
- [ ] Criar OrderItem imutável com snapshots de produto/preço/custo.
- [ ] Criar DeliveryAddressSnapshot.
- [ ] Criar OrderTicket lógico/versionado.
- [ ] Criar PickupCode criptografado com attempts/lock/usedAt.
- [ ] Criar OrderNumber e sequence adapter.
- [ ] Implementar máquina de estados completa e guards por fulfillment.
- [ ] Implementar cálculo subtotal-discount+deliveryFee=total.
- [ ] Proibir transições inversas e alteração de snapshot.

## 2. Application

- [ ] Implementar Checkout orquestrando Customer, Cart, Catalog e Payment.
- [ ] Aceitar `cartItemIds` e validar seleção não vazia, sem duplicatas e sem IDs ignorados.
- [ ] Validar cartVersion, customer ativo e address ownership.
- [ ] Obter CartSnapshot parcial somente para `cartItemIds`.
- [ ] Cotar preços/custos/disponibilidade em batch somente para itens selecionados.
- [ ] Reservar stock somente dos itens selecionados atomicamente.
- [ ] Criar OrderItems somente para itens selecionados.
- [x] Criar o núcleo de checkout Order/Payment pending e chamar `convertSelection` na mesma transação.
- [ ] Preservar itens desmarcados no carrinho sucessor ACTIVE.
- [x] Criar endpoint idempotente `POST /orders/{orderId}/payment-attempts` com ownership e `202`.
- [x] Delegar tentativa ao PaymentApi sem enviar amount/status/outcome do frontend.
- [x] Implementar handler idempotente PaymentApproved que consome a reserva e marca Order PAID.
- [ ] Confirmar Order após gerar ticket e PickupCode.
- [x] Implementar handler idempotente PaymentRejected/release/cancel.
- [ ] Gerar ticket e PickupCode após confirmação.
- [ ] Implementar consultas own/admin e todas transições explícitas.
- [ ] Implementar validação PickupCode e manual completion auditada.

## 3. Infrastructure

- [ ] Criar repositories/adapters JPA internos e locks.
- [ ] Criar generator OrderNumber baseado em sequence.
- [ ] Implementar SecureRandom de 4 dígitos com zeros iniciais.
- [ ] Implementar AES-GCM com chave externa e IV aleatório.
- [ ] Mascarar endpoint/body de PickupCode nos logs.
- [ ] Configurar delivery fee server-side BigDecimal.
- [ ] Implementar projections/queries admin paginadas.
- [ ] Implementar query administrativa com filtros combináveis `date`, `search` e `status`, paginação e ordenação padrão por `placedAt` decrescente.

## 4. API

- [ ] Criar CheckoutRequest com `cartItemIds` e sem variantes, quantidades, preços ou estados manipuláveis.
- [ ] Criar Order/Item/Ticket/Pickup/Admin DTOs específicos.
- [ ] Implementar POST `/api/v1/checkout`.
- [x] Incluir projeção mínima de PaymentAttempt e Pix em GET Order para polling.
- [ ] Implementar GET próprios `/api/v1/orders` e detalhe/ticket/pickup-code.
- [ ] Implementar GETs `/api/v1/admin/orders`.
- [ ] Especificar `GET /api/v1/admin/orders` com `date`, `search`, `status`, `page` e `size`, filtros executados no servidor e resposta paginada tipada.
- [ ] Implementar `GET /api/v1/admin/orders/{orderId}` com cliente, data/hora, itens, quantidades, valores, total, pagamento, status e observações disponíveis, sem expor secrets ou PickupCode plaintext.
- [ ] Implementar comandos admin preparation/ready/out-for-delivery/complete.
- [ ] Implementar pickup validate, cancel e manual completion.
- [ ] Definir Cache-Control no-store para PickupCode.

## 5. Database

- [ ] Criar schema orders e order_number_seq.
- [ ] Criar customer_order com checks/uniques/índices/version.
- [ ] Criar order_item snapshot com checks de money/quantity.
- [ ] Criar delivery_address_snapshot unique por Order.
- [ ] Criar order_ticket unique por Order.
- [ ] Criar pickup_code sem plaintext e com checks.
- [ ] Validar mappings/migrations PostgreSQL.

## 6. Events

- [ ] Definir/publicar eventos Order conforme EVENTS.md.
- [x] Consumir PaymentApproved/Rejected via named interface Payment.
- [x] Registrar listeners críticos no Event Publication Registry.
- [x] Implementar idempotência de eventos duplicados.
- [ ] Externalizar somente eventos selecionados depois do commit.
- [ ] Garantir que payloads não incluam PickupCode/address/PII desnecessária.

## 7. Security

- [ ] Exigir ORDER_CREATE/READ_OWN e resolver customer da sessão.
- [ ] Buscar Order próprio por id+customerId.
- [ ] Proteger cada comando admin por permission específica.
- [ ] Impedir cost snapshot em response CUSTOMER.
- [ ] Proteger/decriptar PickupCode somente no caso autorizado.
- [ ] Implementar 5 tentativas/15 minutos e comparação constante.
- [ ] Auditar cancelamento, pickup e manual completion.

## 8. Validation

- [ ] Validar fulfillment/address condicional.
- [ ] Rejeitar price/cost/discount/status/customerId em checkout.
- [ ] Validar `cartItemIds` não vazios, seleção integralmente pertencente ao cart e cartVersion.
- [ ] Validar amount Payment igual ao Order.
- [ ] Validar transição/fulfillment e reason codes.
- [ ] Validar code exatamente 4 dígitos sem convertê-lo para número.

## 9. Tests

- [ ] Testar aggregate/cálculos/state machine unitariamente.
- [ ] Testar snapshots imutáveis e número público.
- [ ] Testar preço manipulado: backend usa oficial.
- [ ] Testar rollback de checkout em qualquer dependência.
- [ ] Testar rollback da reserva, Order, Payment e divisão/conversão do Cart.
- [ ] Testar concorrência entre snapshot e conversão com resposta 409 e novo GET.
- [ ] Testar que itens desmarcados não são cotados, reservados nem viram OrderItem e permanecem no sucessor.
- [ ] Testar mass assignment de customerId, variant, quantity, prices, totals e statuses.
- [ ] Testar duas compras disputando última unidade.
- [ ] Testar PaymentApproved e PaymentRejected completos.
- [ ] Testar tentativa QUEUED/PROCESSING/PENDING_PROVIDER sem bloquear request.
- [ ] Testar mesmo clientRequestId retorna mesma tentativa e novo retry cria nova tentativa.
- [ ] Testar falha técnica/DLQ mantém Order pendente até política de expiração.
- [x] Testar PaymentApproved duplicado/idempotente.
- [x] Testar registry retry após falha entre Payment e Order.
- [ ] Testar Customer A acessando Order B bloqueado.
- [ ] Testar PickupCode wrong/correct/reused/rate limit/encryption/no logs.
- [ ] Testar todas transições e permissions admin.
- [ ] Testar migrations/repositories/controllers/integration/Modulith.
- [ ] Testar filtros administrativos isolados e combinados, paginação, ordenação, datas em `America/Sao_Paulo` e busca sem distinção indevida de caixa.
- [ ] Testar detalhe administrativo existente/inexistente e permissões `ORDER_READ_ALL` nos endpoints de lista e detalhe.

## 10. Integration

- [ ] Integrar CustomerQueryApi sem repository Customer.
- [ ] Integrar CartCheckoutApi com snapshot parcial, `convertSelection`, ownership e expected version.
- [ ] Testar integração Cart/Order/Catalog/Payment do checkout parcial e rollback atômico.
- [ ] Integrar Catalog query/reservation/consume/release.
- [x] Integrar PaymentApi sem Payment depender de Order.
- [ ] Expor OrderQueryApi somente se consumer real.
- [ ] Integrar Notification/Reporting somente por eventos externos selecionados.

## 11. Definition of Done

- [ ] Checkout cria Order consistente ou reverte completamente.
- [ ] Backend é autoridade de preços, custo, fee e total.
- [ ] Reservas impedem overselling concorrente.
- [ ] Pagamento duplicado/rejeitado é idempotente.
- [ ] Máquina de estados recusa transições inválidas.
- [ ] Snapshots preservam histórico.
- [ ] PickupCode é seguro, limitado e nunca vaza.
- [ ] Ownership/permissions/auditoria passam nos testes.
- [ ] Migrations/Modulith/registry/Docker profile local passam.
- [ ] Documentação está atualizada.
