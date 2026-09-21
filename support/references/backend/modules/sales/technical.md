# Sales Module — Technical Documentation

> **Classificação documental:** SUPPORT / REFERENCE / NEEDS REVIEW. Este arquivo é útil para compreender o desenho anterior, mas não substitui código/migrations/testes como evidência do implementado nem requisitos/ADRs como baseline-alvo.

## 1. Objetivo

O módulo `sales` registra e mantém vendas presenciais/balcão realizadas por usuário autorizado. A venda é lançada diretamente no POS, sem carrinho e sem checkout. O módulo reutiliza Catalog para busca/preço/custo/estoque, Payment para processamento Fake e eventos para Reporting e Notification.

## 2. Decisão Online versus POS

### Alternativa A: um único Order com channel ONLINE/POS

Vantagem: um aggregate/relatório aparente. Desvantagem: Order acumularia cart, customer opcional, fulfillment, pickup, delivery e venda instantânea, com muitas transições condicionais.

### Alternativa B: Order e CounterSale separados

Vantagem: lifecycles coesos. CounterSale é registrada na hora, sem checkout; Order possui carrinho, checkout, pagamento eventual e fulfillment. Reuso ocorre nas APIs de preço/estoque/payment e eventos, não por herança.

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
- lista/detalhe administrativo;
- correção de itens/quantidades de uma venda de balcão já registrada;
- exclusão lógica e auditável somente de venda de balcão, com recomposição de estoque e projeções.

### Não incluído

- caixa fiscal/NFC-e;
- terminal/cartão/PIX real;
- cliente obrigatório;
- edição ou exclusão de pedidos/compras online;
- hard delete de venda, movimento de estoque, pagamento ou trilha de auditoria;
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
| `status` | CounterSaleStatus | COMPLETED ou DELETED |
| `subtotal` | BigDecimal | soma itens |
| `discount` | BigDecimal | zero no primeiro incremento, não negativo |
| `total` | BigDecimal | subtotal-discount |
| `costTotalSnapshot` | BigDecimal | custo histórico |
| `paymentMethod` | SalePaymentMethod | FAKE ativo |
| `completedAt` | Instant | obrigatório |
| `updatedAt` | Instant | UTC; alterado em correção/exclusão |
| `deletedAt` | Instant? | preenchido na exclusão lógica |
| `deletionReason` | String? | obrigatório na exclusão |
| `createdAt` | Instant | UTC |
| `version` | long | concorrência/admin |

### CounterSaleItem

Mesmos snapshots comerciais de OrderItem: productVariantId, productName, variantDescription, sku, quantity, unitPrice, totalPrice, unitCostSnapshot.

### Enums/value objects

- `CounterSaleStatus`: COMPLETED, DELETED.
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
  updatedAt: Instant
  deletedAt: Instant?
  deletionReason: String?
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
11. Apenas `CounterSale` pode ser editada ou excluída; `Order` online nunca é alterado por endpoints de Sales.
12. A edição substitui o conjunto de itens, recalcula valores oficiais e aplica somente o delta de estoque em uma transação, com `expectedVersion` para concorrência.
13. A exclusão é lógica, exige motivo, recompõe o estoque com movimentos `RETURN` referenciando a `COUNTER_SALE` e preserva o registro para auditoria.
14. Venda `DELETED` não pode ser editada nem excluída novamente.
15. O Payment Fake original permanece imutável; a correção administrativa da venda registra o valor antes/depois na auditoria, sem operação financeira externa. Providers reais exigirão refund/ajuste financeiro antes de permitir correção/exclusão.
16. `SaleCompleted`, `SaleUpdated` e `SaleDeleted` só publicam após commit.
17. Falha em qualquer item reverte toda a criação, edição ou exclusão.

## 7. Casos de uso

- `SearchSaleProducts`: facade de CatalogSalesApi.
- `CreateCounterSale`: quote, payment, consume, persist, event.
- `UpdateCounterSale`: re-quote, validar versão, aplicar delta de estoque, persistir snapshots e publicar evento.
- `DeleteCounterSale`: validar versão/motivo, devolver estoque, marcar `DELETED` e publicar evento.
- `GetCounterSale`, `ListCounterSales`.

## 8. API pública interna

Nenhuma necessária no MVP. Reporting consome SaleCompleted. Outros módulos não consultam SalesRepository.

## 9. REST API

| Método/URL | Permission | Objetivo |
|---|---|---|
| `GET /api/v1/admin/sales/catalog-search?query=` | SALE_CREATE | buscar name/SKU/label/barcode |
| `POST /api/v1/admin/sales` | SALE_CREATE | criar/concluir venda |
| `GET /api/v1/admin/sales` | SALE_READ | listar por data/status |
| `GET /api/v1/admin/sales/{saleId}` | SALE_READ | detalhe/snapshots |
| `PUT /api/v1/admin/sales/{saleId}` | SALE_UPDATE | corrigir somente venda de balcão |
| `DELETE /api/v1/admin/sales/{saleId}` | SALE_DELETE | excluir logicamente somente venda de balcão |

Request conceitual:

```json
{
  "items": [
    { "productVariantId": "...", "quantity": 2 }
  ],
  "paymentMethod": "FAKE"
}
```

Sem price, cost, total, stock ou status. A atualização envia a lista completa corrigida, `expectedVersion` e uma razão de auditoria. A exclusão envia `expectedVersion` e razão obrigatória. Não existe rota equivalente em `/orders`.

## 10. DTOs

- `CreateCounterSaleRequest`, `UpdateCounterSaleRequest`, `DeleteCounterSaleRequest`, `CounterSaleItemRequest`;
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

Update/Delete também são transações únicas: bloqueiam a venda e os estoques envolvidos, validam `expectedVersion`, preservam o Payment Fake original, registram movimentos compensatórios/delta, mantêm o antes/depois na auditoria e só então publicam o evento correspondente. Aumentos usam `COUNTER_SALE`; reduções/exclusão usam `RETURN` com referência à venda.

Nenhuma chamada de rede. Mercado futuro exigirá redesenho async antes de ativar no POS.

## 12. Eventos

`SaleCompleted v1`, `SaleUpdated v1` e `SaleDeleted v1` são externalizados pelo SNS. Reporting mantém as projeções dos três eventos. Notification consome `SaleCompleted` para enviar à loja um e-mail-recibo com número, itens, quantidades e totais. Consumers são idempotentes por eventId/saleId/aggregateVersion.

## 13. Segurança/auditoria

- endpoints somente admin;
- SALE_CREATE/SALE_READ/SALE_UPDATE/SALE_DELETE;
- actorUserId deriva da sessão;
- cost nunca vem do request;
- conclusão, edição e exclusão geram AuditLog `COUNTER_SALE_COMPLETED`, `COUNTER_SALE_UPDATED` e `COUNTER_SALE_DELETED`;
- edição/exclusão exigem razão, versão esperada e registram antes/depois;
- busca label/barcode não expõe endpoint público indevido.

## 14. Exceptions

- `CounterSaleNotFoundException` → 404;
- `EmptyCounterSaleException` → 400;
- `CounterSaleStockUnavailableException` → 409;
- `CounterSalePaymentRejectedException` → 409/422;
- `CounterSaleConcurrentException` → 409;
- `CounterSaleAlreadyDeletedException` → 409;
- `UnsupportedSalePaymentMethodException` → 422;
- `CounterSaleCorrectionNotSupportedForProviderException` → 409.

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
- edição aplica apenas o delta e publica SaleUpdated;
- exclusão recompõe estoque, preserva auditoria e publica SaleDeleted;
- endpoints de Sales rejeitam qualquer referência de Order online;
- evento SaleCompleted envia um único e-mail-recibo idempotente à loja;
- CUSTOMER 403, OWNER permitido/auditado;
- repository/controller/integration/Modulith.

## 16. Decisões/evoluções

### Incremento Payment [24]

O caso de uso interno `CounterSaleApi.create` recebe somente variantes, quantidades e IDs de
requisição/ator/correlação. Sob uma única transação, obtém preço e custo no `CatalogSalesApi`,
calcula o total, chama `PaymentApi.createAndProcessCounterSale` com a referência da venda e
exige `APPROVED` por `FAKE`. Em seguida confirma a baixa `COUNTER_SALE` no Catalog e grava
o recibo e os snapshots em `sales.counter_sale` e `sales.counter_sale_item`. O request ID é
único e um replay com a mesma composição retorna a venda existente. Rejeição, resultado
pendente ou falha de estoque abortam a transação local. O endpoint POS, eventos, auditoria,
correção e exclusão administrativa permanecem para os incrementos próprios de Sales.

- Aggregate separado de Order.
- Sem cliente obrigatório no balcão.
- Não há checkout no balcão: busca, revisão e registro acontecem em um único fluxo POS.
- Edição/exclusão administrativa existe apenas para CounterSale e usa compensação auditável; pedido online permanece imutável fora das transições próprias de Order.
- Futuro: métodos cash/card/pix, caixa, comprovante/PDF para cliente, cliente opcional, desconto autorizado e fiscal. Provider real exigirá refund antes de habilitar correções pós-venda.
