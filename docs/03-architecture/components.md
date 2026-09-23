# Space Fit — Módulos e Dependências

> **Classificação documental:** CANONICAL para ownership e limites gerais dos módulos; CONFLICTING/NEEDS REVIEW nos trechos de Order, Payment e pós-venda identificados em [`conflicts.md`](../09-management/conflicts.md). Este documento não substitui requisitos nem ADRs aceitos.

## 1. Objetivo

Definir ownership, API pública, dependências e eventos de cada módulo. Esta é a referência usada pelos testes do Spring Modulith e pelas revisões de arquitetura.

## 2. Regras globais

- Cada dado possui um único módulo proprietário.
- Outro módulo armazena apenas o ID/snapshot necessário; não mapeia a tabela alheia.
- Repository, entity JPA e serviço interno nunca são públicos.
- Comunicação síncrona usa interfaces públicas pequenas.
- Eventos representam fatos concluídos e usam contratos versionados.
- Dependência em `shared` não autoriza domínio compartilhado.
- Dependências não listadas são proibidas.

## 3. Visão resumida

| Módulo | Responsabilidade | Dados principais |
|---|---|---|
| Catalog | Catálogo e disponibilidade | Category, Product, Variant, Image, Stock, Reservation, Movement, Label |
| Identity | Identidade e segurança | User, Role, Permission, Session, AuditLog |
| Customer | Cliente comercial | Customer, Address |
| Cart | Intenção de compra | Cart, CartItem |
| Order | Checkout e pedido online | Order, OrderItem, Ticket, PickupCode |
| Payment | Pagamento desacoplado | Payment, provider/status |
| Sales | Venda presencial | CounterSale, SaleItem |
| Reporting | Leitura gerencial | projeções de receita/custo/produto/eventos |
| Notification | Comunicação assíncrona | PreparedNotification, WhatsApp e e-mail operacional |
| Shared | Contratos técnicos mínimos | envelope, correlation, erro, idempotência técnica |

## 4. Catalog

### Responsabilidade

Manter categorias, produtos, variantes, referências de imagem, etiquetas e estado auditável de estoque por variante.

### Ownership

- `Category`, `Product`, `ProductVariant`, `ProductImage`;
- `Stock`, `StockReservation`, `StockMovement`;
- `Label`;
- sequences de label e constraints de SKU/barcode.

### API pública interna

- `CatalogQueryApi`: produto/variante, preço oficial, status e busca em lote.
- `CatalogInventoryApi`: disponibilidade, reserva por referência, confirmação e liberação idempotentes.
- `CatalogSalesApi`: busca por nome/SKU/label/barcode e consumo de estoque de balcão.
- `CatalogStorefrontApi`: projeções comerciais públicas e `getNewArrivals(limit, referenceTime)` com
  fallback 7/30/90/latest para o storefront e o futuro módulo Storefront Content.

Retornos são records públicos sem entities. Comandos de estoque exigem `referenceType`, `referenceId`, quantidade, actor/correlation.

### Dependências síncronas

- `shared` apenas.

Catalog não depende de Order ou Sales; referências chegam como IDs e tipos.

### Eventos publicados

`ProductCreated`, `ProductActivated`, `ProductDeactivated`, `StockReserved`, `StockReservationFailed`, `StockReleased`, `StockChanged`.

### Eventos consumidos

Nenhum evento de outro módulo é necessário no fluxo escolhido. Order chama a API de inventory ao reagir ao pagamento, mantendo uma única orquestração.

## 5. Identity

### Responsabilidade

Autenticar, autorizar, gerenciar usuários/roles/permissions, sessões e auditoria administrativa.

### Ownership

- `User`, `Role`, `Permission` e associações;
- sessão Spring Security conforme adapter escolhido;
- `AuditLog` e tentativa/controle de autenticação quando persistidos.

### API pública interna

- `IdentityQueryApi`: consultar status mínimo de usuário, nunca hash.
- implementação do contrato técnico `shared.AuditApi`, registrando ação crítica com metadata allowlisted.
- implementação do contrato técnico `shared.CurrentActor`, obtendo userId/authorities do contexto.

O endpoint de cadastro cria um User inativo com status `PENDING` e publica `identity.customer-registration-requested`. Identity não chama Customer diretamente.

### Dependências síncronas

- `messaging`: publicação da solicitação e consumo do resultado do cadastro;
- `shared`.

### Eventos publicados

`identity.customer-registration-requested` v1 para solicitar a criação assíncrona do perfil Customer.

### Eventos consumidos

`customer.registered` e `customer.registration-failed`, que concluem o estado `PENDING` sem dependência Java de Customer.

## 6. Customer

### Responsabilidade

Manter dados comerciais do cliente e seus endereços, separados de credenciais.

### Ownership

- `Customer` com referência externa `userId` única;
- `Address` e regra de endereço principal.

### API pública interna

- `CustomerRegistrationApi`: fachada interna do próprio módulo, usada pelo handler da mensagem de cadastro.
- `CustomerQueryApi`: obter cliente e endereço por customerId/userId para checkout.

### Dependências síncronas

- `shared`.

Não consulta User; o `userId` recebido no contrato de mensagem é a referência externa e a criação é idempotente.

### Eventos publicados

`customer.registered` ou `customer.registration-failed` como resposta ao cadastro; `CustomerCreated` permanece evento interno reservado.

### Eventos consumidos

`identity.customer-registration-requested` v1.

## 7. Cart

### Responsabilidade

Manter o carrinho autenticado, quantidades pretendidas e subtotal informativo atual.

### Ownership

- `Cart` e `CartItem`;
- regra de um carrinho ativo por customerId.

### API pública interna

- `CartCheckoutApi`: obter snapshot apenas dos `cartItemIds` selecionados e converter essa seleção, preservando os demais em um sucessor ACTIVE.
- `CartQueryApi` apenas se houver outro consumidor real.

### Dependências síncronas

- `catalog`: valida variante e monta preços atuais;
- `shared`.

### Eventos publicados

Nenhum evento externo no MVP. Divisão/conversão é parte síncrona e transacional do checkout;
Cart não reserva estoque e não persiste estado `selected` no CartItem.

### Eventos consumidos

Nenhum.

## 8. Order

### Responsabilidade

Orquestrar checkout online e manter pedido, snapshots, status, fulfillment, ticket e PickupCode.

### Ownership

- `Order`, `OrderItem`, `OrderTicket`;
- snapshot de endereço de entrega;
- dados criptografados/tentativas do `PickupCode`;
- sequence de `orderNumber`.

### API pública interna

- `OrderQueryApi`: projeção mínima de pedido confirmado para consumidores autorizados.
- Nenhum módulo recebe acesso a `OrderRepository`.

### Dependências síncronas

- `customer`: validar perfil/endereço;
- `cart`: obter snapshot parcial e converter seleção com ownership/expectedVersion;
- `catalog`: preço, reserva, consumo e liberação;
- `payment`: criar pagamento pendente/cancelar quando permitido;
- `shared`.

### Eventos publicados

`OrderCreated`, `OrderConfirmed`, `OrderCancelled`, `OrderReadyForPickup`, `OrderDelivered`.

### Eventos consumidos

`PaymentApproved`, `PaymentRejected`, `PaymentRefunded` publicados por Payment.

## 9. Payment

### Responsabilidade

Manter tentativa/estado de pagamento e executar provider sem acoplar domínios consumidores a uma empresa externa.

### Ownership

- `Payment`;
- provider, status, valor e PaymentAttempt;
- IDs externos, idempotência de worker/webhook e instrução efêmera cifrada.

### API pública interna

- `PaymentApi.createPending(referenceType, referenceId, amount, correlationId)`;
- `PaymentApi.queueAttempt(paymentId, clientRequestId, method, providerInput, correlationId)`;
- `PaymentApi.cancelPending(...)`;
- `PaymentQueryApi` para status mínimo autorizado;
- `PaymentProvider` é porta interna de infrastructure, não API de módulo.

### Dependências síncronas

- `shared`.

Payment usa referência genérica e não depende de Order/Sales.

### Eventos publicados

`PaymentCreated`, `payment.attempt-requested`, `PaymentApproved`, `PaymentRejected`, `PaymentRefunded`.

### Eventos consumidos

O processamento Fake pode usar evento interno. Checkout Transparente persiste PaymentAttempt e Outbox; o worker consome `payment.attempt-requested` por transporte local/AWS e chama a Orders API. Payment não consome `OrderCreated`, evitando ciclo Order ↔ Payment.

## 10. Sales

### Responsabilidade

Registrar, corrigir e excluir logicamente venda presencial pelo OWNER, com snapshots, baixa/recomposição imediata de estoque e sem passar pelo checkout online.

### Ownership

- `CounterSale`, `CounterSaleItem`;
- sequence de sale number;
- payment method de balcão e snapshots.

### API pública interna

Inicialmente nenhuma além do REST administrativo. Reporting consome evento e não repository/API de Sales.

### Dependências síncronas

- `catalog`: busca operacional, preço/custo e consumo COUNTER_SALE;
- `payment`: criar/processar pagamento Fake;
- `shared`.

### Eventos publicados

`SaleCompleted`, `SaleUpdated` e `SaleDeleted`.

### Eventos consumidos

Nenhum de outro módulo no fluxo síncrono do MVP.

## 11. Reporting

### Responsabilidade

Construir e consultar projeções gerenciais de vendas, faturamento, custo, lucro estimado e produtos.

### Ownership

- `DailySalesSummary`, `ProductSalesSummary` ou projeções equivalentes;
- tabela de `processed_message` do consumidor Reporting;
- timestamps de atualização/rebuild.

### API pública interna

Nenhuma no MVP; expõe REST administrativo de leitura.

### Dependências síncronas

- `catalog`: consulta atual/paginada de estoque baixo;
- `shared`.

Não consulta tabelas de Order/Sales/Payment.

### Eventos publicados

Nenhum evento de negócio no MVP.

### Eventos consumidos

Via SQS no profile AWS ou listener local mutuamente exclusivo: `OrderConfirmed`, `OrderCancelled`, `OrderDelivered`, `SaleCompleted`, `SaleUpdated`, `SaleDeleted`, `StockChanged`, eventos de Product relevantes.

## 12. Notification

### Responsabilidade

Preparar o link WhatsApp do cliente e enviar e-mails operacionais à loja sem se tornar fonte oficial do pedido, venda ou estoque.

### Ownership

- `PreparedNotification` para WhatsApp e e-mail;
- `EmailDelivery` e estado de envio/retry;
- status de preparação e eventId processado;
- templates versionados de canal.

### API pública interna

- `NotificationQueryApi` somente se Order precisar incorporar link em projeção interna. Preferência: REST autenticado consulta por orderId/customerId dentro do próprio módulo.

### Dependências síncronas

- `shared`.

Os payloads contêm os dados mínimos para renderizar cada comunicação, sem PickupCode ou custo. Notification não consulta repositories de Order, Sales ou Catalog.

### Eventos publicados

`NotificationPrepared` apenas se surgir consumidor; não publicar no MVP sem necessidade.

### Eventos consumidos

Via SQS ou listener local: `OrderConfirmed`, `OrderReadyForPickup`, `OrderCancelled`, `SaleCompleted` e `StockChanged`. No MVP prepara WhatsApp para o cliente e envia à loja um recibo de compra confirmada e um alerta quando a variante cruza o estoque mínimo.

## 13. Shared

### Responsabilidade

Oferecer poucos contratos técnicos transversais.

### Conteúdo permitido

- `EventEnvelope`, `EventMetadata`, correlation context;
- abstração `Clock` e geração técnica de UUID;
- `ApiError`, `FieldError`, `PageResponse`;
- contratos `AuditApi` e `CurrentActor`, sem repository/entidade;
- infraestrutura base de idempotência/messaging;

### Conteúdo proibido

- entities e repositories de negócio;
- `Money` global sem decisão de moeda/rounding por domínio;
- enums de Order/Payment/Stock;
- serviços genéricos CRUD;
- utilitários sem dono;
- regra movida para resolver dependência circular.

Shared não depende de nenhum módulo de negócio e não publica eventos de negócio.

## 14. Matriz de dependências síncronas

Linha depende da coluna. `✓` é permitido; `—` é ausente; `S` indica apenas shared.

| De \ Para | Catalog | Identity | Customer | Cart | Order | Payment | Sales | Reporting | Notification | Shared |
|---|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|
| Catalog | — | — | — | — | — | — | — | — | — | S |
| Identity | — | — | — | — | — | — | — | — | — | S |
| Customer | — | — | — | — | — | — | — | — | — | S |
| Cart | ✓ | — | — | — | — | — | — | — | — | S |
| Order | ✓ | — | ✓ | ✓ | — | ✓ | — | — | — | S |
| Payment | — | — | — | — | — | — | — | — | — | S |
| Sales | ✓ | — | — | — | — | ✓ | — | — | — | S |
| Reporting | ✓ | — | — | — | — | — | — | — | — | S |
| Notification | — | — | — | — | — | — | — | — | — | S |
| Shared | — | — | — | — | — | — | — | — | — | — |

Eventos públicos não invertem essa matriz: Order já depende da named interface pública de eventos do Payment; Payment não depende de Order.

### Dependências de contratos de eventos

Essas dependências são somente em named interfaces de eventos, nunca em domain/repository:

| Consumer | Named interfaces permitidas |
|---|---|
| Order | `payment::events` |
| Reporting | `order::events`, `sales::events`, `catalog::events` |
| Notification | `order::events` |

Elas também devem ser declaradas/verificadas pelo Spring Modulith. No profile AWS, o adapter desserializa o mesmo schema versionado; no profile local, o listener usa o record público correspondente.

## 15. Matriz de dados externos armazenados

| Módulo | ID externo armazenado | Motivo | FK cross-module? |
|---|---|---|:---:|
| Customer | `userId` | vínculo identidade-perfil | não |
| Cart | `customerId`, `productVariantId` | proprietário e item | não |
| Order | `customerId`, `productVariantId`, `paymentId` | referência e snapshot | não |
| Payment | `referenceId` + `referenceType` | Order ou CounterSale | não |
| Sales | `actorUserId`, `productVariantId`, `paymentId` | venda/snapshot | não |
| Reporting | aggregate IDs/eventIds | projeção/idempotência | não |
| Notification | `customerId`, `orderId`, `eventId` | autorização/preparação | não |

Ausência de FK cross-module é intencional: reduz acoplamento de migration. O caso de uso valida referência via API, e eventos usam snapshots mínimos.

## 16. Regras de evolução

- Nova dependência exige atualização desta matriz e teste Modulith.
- Se dois módulos precisarem um do outro, redesenhar a orquestração; não criar ciclo.
- API pública só cresce para consumidor real.
- Evento só nasce quando houver reação desacoplada real.
- Um novo módulo deve ter ownership, schema, API e dependências explícitos.
- Extração futura para serviço não é objetivo atual, mas contratos e ausência de acesso direto mantêm essa opção.
