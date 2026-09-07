# Cart Module — Implementation Tasks

## 1. Cart-Domain

- [x] Criar aggregate `Cart`, `CartItem` e enum ACTIVE/CONVERTED.
- [x] Criar `CartQuantity` positivo com limite configurado.
- [x] Implementar add/increment/change/remove/clear/convert.
- [x] Impedir alteração de cart convertido.
- [x] Implementar conversão idempotente pelo mesmo orderId.
- [x] Garantir que Cart não armazene preço confiável/snapshot de produto.

## 2. Cart-Application

- [x] Implementar get/create lazy de cart ativo.
- [x] Implementar CRUD de itens com CatalogQueryApi.
- [x] Implementar quote batch e subtotal BigDecimal.
- [x] Implementar snapshot para checkout.
- [x] Implementar conversão com expected version.
- [x] Criar novo cart ativo após conversão quando necessário.

## 3. Cart-Infrastructure

- [x] Criar adapters JPA internos.
- [x] Implementar query por customerId e item ownership.
- [x] Tratar optimistic/unique conflicts como conflito de cart.
- [x] Implementar mapper de Catalog views para response.

## 4. Cart-API

- [x] Criar Add/Update requests sem preço/customerId.
- [x] Criar Cart/CartItem responses.
- [x] Implementar GET `/api/v1/cart`.
- [x] Implementar POST/PATCH/DELETE de cart items.
- [x] Implementar DELETE de cart para clear.
- [x] Padronizar 400/401/403/404/409.

## 5. Cart-Database

- [x] Criar schema `cart` via Flyway.
- [x] Criar cart com status/version/external IDs.
- [x] Criar partial unique de cart ACTIVE por customer.
- [x] Criar cart_item com FK interna, quantity check e unique cart/variant.
- [x] Criar índices e validar schema.

## 6. Cart-Events

- [x] Confirmar que não há evento sem consumer no MVP.
- [x] Não usar evento para conversão que exige atomicidade.

## 7. Cart-Security

- [x] Exigir CART_MANAGE_OWN.
- [x] Derivar customerId da sessão.
- [x] Incluir customer ownership em toda query.
- [x] Bloquear Customer A em item/cart B.
- [x] Rejeitar mass assignment de preço/status/customer.

## 8. Cart-Validation

- [x] Validar UUID/quantity/limite.
- [x] Validar variante ativa e disponibilidade informativa.
- [x] Não prometer reserva ao adicionar.
- [x] Tratar dados Catalog ausentes/inativos.

## 9. Cart-Tests

- [ ] Testar regras domain e casos de uso.
- [ ] Testar add repetido incrementando sem duplicar.
- [ ] Testar subtotal oficial e BigDecimal.
- [ ] Testar preço manipulado ignorado/rejeitado.
- [ ] Testar cart não reserva stock.
- [ ] Testar ownership/IDOR.
- [ ] Testar optimistic concurrency e unique active.
- [ ] Testar conversão idempotente/expected version.
- [ ] Testar controllers/repositories/PostgreSQL.
- [ ] Executar module/architecture tests.

## 10. Cart-Integration

- [ ] Consumir CatalogQueryApi em batch, sem repository Catalog.
- [ ] Expor CartCheckoutApi apenas ao Order.
- [ ] Testar checkout contra cart alterado simultaneamente.
- [ ] Testar novo cart após Order criado.

## 11. Cart-Definition of Done

- [ ] Carrinho próprio funciona e não reserva estoque.
- [ ] Preços/subtotal vêm do Catalog e são apenas informativos.
- [ ] Checkout obtém snapshot e converte atomicamente.
- [ ] Ownership e concorrência estão cobertos.
- [ ] DTOs/entities/repositories respeitam fronteiras.
- [ ] Migrations/testes/Modulith passam.
- [ ] Documentação está atualizada.
