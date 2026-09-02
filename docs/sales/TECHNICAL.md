# Sales Module — Technical Documentation

## 1. Objetivo

O módulo `sales` registra vendas presenciais/balcão realizadas por usuário autorizado. Ele reutiliza Catalog para busca/preço/custo/estoque, Payment para processamento Fake e eventos para Reporting.

## 2. Decisão Online versus POS

### Alternativa A: um único Order com channel ONLINE/POS

Vantagem: um aggregate/relatório aparente. Desvantagem: Order acumularia cart, customer opcional, fulfillment, pickup, delivery e venda instantânea, com muitas transições condicionais.

### Alternativa B: Order e CounterSale separados

Vantagem: lifecycles coesos. CounterSale conclui na hora; Order possui pagamento eventual e fulfillment. Reuso ocorre nas APIs de preço/estoque/payment e eventos, não por herança.

### Escolha

**CounterSale separado**. Evita aggregate gigante e duplicação continua baixa porque snapshots/cálculo seguem políticas equivalentes e Reporting recebe ambos os canais.

## 3. Escopo e não escopo

### Incluído

- busca operacional por nome, SKU, label e barcode;
- `CounterSale`/itens snapshots;
- cálculo server-side;
- pagamento Fake;
- baixa de estoque `COUNTER_SALE`;
- número público e evento SaleCompleted;
- lista/detalhe administrativo.

### Não incluído

- caixa fiscal/NFC-e;
- terminal/cartão/PIX real;
- cliente obrigatório;
- refund/cancelamento após conclusão no primeiro MVP;
- abertura/fechamento de caixa;
- comissão.

## 4. Modelo de domínio

### CounterSale

| Atributo | Tipo | Regra |
|---|---|---|
| `id` | UUID | aggregate |
| `saleNumber` | String | único, `VD-00000128` |
| `actorUserId` | UUID | OWNER/authorized |
| `paymentId` | UUID | externo Payment, único |
| `status` | CounterSaleStatus | COMPLETED no MVP; CANCELLED reservado |
| `subtotal` | BigDecimal | soma itens |
| `discount` | BigDecimal | zero no primeiro incremento, não negativo |
| `total` | BigDecimal | subtotal-discount |
| `costTotalSnapshot` | BigDecimal | custo histórico |
| `paymentMethod` | SalePaymentMethod | FAKE ativo |
| `completedAt` | Instant | obrigatório |
| `createdAt` | Instant | UTC |
| `version` | long | concorrência/admin |

### CounterSaleItem

Mesmos snapshots comerciais de OrderItem: productVariantId, productName, variantDescription, sku, quantity, unitPrice, totalPrice, unitCostSnapshot.

### Enums/value objects

- `CounterSaleStatus`: COMPLETED; CANCELLED reservado para reversão formal.
- `SalePaymentMethod`: FAKE; CASH/CARD/PIX somente quando registro real for definido.
- `SaleNumber`, `SaleItemSnapshot`, Money BRL.

## 5. UML

```plantuml
@startuml
title Sales Module

class CounterSale <<Aggregate>> {
  id: UUID
  saleNumber: String
  actorUserId: UUID
  paymentId: UUID
  status: CounterSaleStatus
  subtotal: BigDecimal
  discount: BigDecimal
  total: BigDecimal
  costTotalSnapshot: BigDecimal
  paymentMethod: SalePaymentMethod
  completedAt: Instant
  createdAt: Instant
  version: long
}

class CounterSaleItem <<Snapshot>> {
  productVariantId: UUID
  productName: String
  variantDescription: String
  sku: String
  quantity: int
  unitPrice: BigDecimal
  totalPrice: BigDecimal
  unitCostSnapshot: BigDecimal
}

CounterSale "1" *-- "1..*" CounterSaleItem
@enduml
```

## 6. Regras de negócio

1. Somente SALE_CREATE registra venda.
2. Venda possui ao menos um item.
3. Quantity é positiva.
4. Variant/Product precisam estar ativos.
5. Backend resolve preço/custo; request não os define.
6. Estoque disponível precisa suportar todos os itens.
7. Locks de estoque são ordenados por variantId.
8. Pagamento precisa ser aprovado antes do commit final.
9. Payment, baixa e Sale persistem na mesma transação com Fake local.
10. StockMovement COUNTER_SALE é criado para cada item.
11. Snapshots não mudam depois.
12. `SaleCompleted` só publica após commit.
13. Falha em qualquer item reverte toda a venda.
14. Cancelar/reverter venda concluída não é delete; exige fluxo futuro de refund/RETURN e audit.

## 7. Casos de uso

- `SearchSaleProducts`: facade de CatalogSalesApi.
- `CreateCounterSale`: quote, payment, consume, persist, event.
- `GetCounterSale`, `ListCounterSales`.
- `CancelCounterSale` reservado, não implementado até reversão/refund.

## 8. API pública interna

Nenhuma necessária no MVP. Reporting consome SaleCompleted. Outros módulos não consultam SalesRepository.

## 9. REST API

| Método/URL | Permission | Objetivo |
|---|---|---|
| `GET /api/v1/admin/sales/catalog-search?query=` | SALE_CREATE | buscar name/SKU/label/barcode |
| `POST /api/v1/admin/sales` | SALE_CREATE | criar/concluir venda |
| `GET /api/v1/admin/sales` | SALE_READ | listar por data/status |
| `GET /api/v1/admin/sales/{saleId}` | SALE_READ | detalhe/snapshots |

Request conceitual:

```json
{
  "items": [
    { "productVariantId": "...", "quantity": 2 }
  ],
  "paymentMethod": "FAKE"
}
```

Sem price, cost, total, stock ou status.

## 10. DTOs

- `CreateCounterSaleRequest`, `CounterSaleItemRequest`;
- `CatalogSaleSearchResponse`;
- `CounterSaleResponse`, `CounterSaleSummaryResponse`, `CounterSaleItemResponse`;
- CUSTOMER não tem DTO/endpoint de Sales;
- cost pode aparecer apenas para OWNER autorizado em detalhe/relatório conforme necessidade.

## 11. Repositories e transações

- `CounterSaleRepository`: by id/number, specs por data/status/actor;
- items internos ao aggregate;
- SaleNumber sequence adapter.

Create é uma transação:

1. resolver actor;
2. batch quote Catalog;
3. validar/calc;
4. criar/processar Payment Fake;
5. Catalog consumeCounterSale com locks;
6. persistir Sale/snapshots;
7. publish SaleCompleted;
8. commit.

Nenhuma chamada de rede. Mercado futuro exigirá redesenho async antes de ativar no POS.

## 12. Eventos

`SaleCompleted v1` externalizado ao SNS/Reporting com totals/cost/items snapshots mínimos. Consumer idempotente por eventId/saleId. `SaleCancelled` só quando reversão existir.

## 13. Segurança/auditoria

- endpoints somente admin;
- SALE_CREATE/SALE_READ;
- actorUserId deriva da sessão;
- cost nunca vem do request;
- venda concluída gera AuditLog opcional `COUNTER_SALE_COMPLETED`/correlation;
- futura reversão exige razão e audit;
- busca label/barcode não expõe endpoint público indevido.

## 14. Exceptions

- `CounterSaleNotFoundException` → 404;
- `EmptyCounterSaleException` → 400;
- `CounterSaleStockUnavailableException` → 409;
- `CounterSalePaymentRejectedException` → 409/422;
- `CounterSaleConcurrentException` → 409;
- `UnsupportedSalePaymentMethodException` → 422;
- `SaleCancellationNotSupportedException` → 409.

## 15. Migrations/testes

Migration cria schema, sequence, sale/items, money checks e índices.

Testes:

- search name/SKU/label/barcode;
- preço/custo manipulados são ignorados/rejeitados;
- múltiplos itens e BigDecimal;
- estoque insuficiente reverte Payment/Sale/movements;
- baixa COUNTER_SALE e snapshot;
- duas vendas última unidade: uma;
- Fake rejected não baixa;
- SaleCompleted duplicado não duplica Reporting;
- CUSTOMER 403, OWNER permitido/auditado;
- repository/controller/integration/Modulith.

## 16. Decisões/evoluções

- Aggregate separado de Order.
- Sem cliente obrigatório no balcão.
- Sem cancelamento incompleto; futura reversão usa Payment refund + Stock RETURN + evento.
- Futuro: métodos cash/card/pix, caixa, comprovante/PDF, cliente opcional, desconto autorizado e fiscal.

