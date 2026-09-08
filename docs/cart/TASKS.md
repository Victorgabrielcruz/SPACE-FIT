# Cart Module — Implementation Tasks

## 1. Cart-Domain

- [x] Criar aggregate `Cart`, `CartItem` e enum ACTIVE/CONVERTED.
- [x] Criar `CartQuantity` positivo com limite configurado.
- [x] Implementar add/increment/change/remove/clear e split/conversão por seleção explícita.
- [x] Impedir alteração de cart convertido.
- [x] Implementar conversão idempotente pelo mesmo orderId e mesmo conjunto de cartItemIds.
- [x] Validar seleção vazia, duplicada, ausente e pertencente a outro carrinho.
- [x] Manter somente selecionados no CONVERTED e copiar restantes com novos IDs para sucessor ACTIVE.
- [x] Garantir que CartItem não persiste estado de seleção.
- [x] Garantir que Cart não armazene preço confiável/snapshot de produto.

## 2. Cart-Application

- [x] Implementar get/create lazy de cart ativo.
- [x] Implementar CRUD de itens com CatalogQueryApi.
- [x] Implementar quote batch e subtotal BigDecimal.
- [x] Implementar snapshot parcial por `cartItemIds`, com cartItemId/variant/quantity e ordem determinística.
- [x] Implementar conversão da seleção com ownership e expected version.
- [x] Criar imediatamente sucessor ativo somente quando houver itens não selecionados.

## 3. Cart-Infrastructure

- [x] Criar adapters JPA internos.
- [x] Implementar query por customerId e item ownership.
- [x] Tratar optimistic/unique conflicts como conflito de cart.
- [x] Flushar o original CONVERTED antes de inserir o sucessor ACTIVE.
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

- [x] Testar regras domain e casos de uso.
- [x] Testar add repetido incrementando sem duplicar.
- [x] Testar subtotal oficial e BigDecimal.
- [x] Testar preço manipulado ignorado/rejeitado.
- [x] Testar cart não reserva stock.
- [x] Testar ownership/IDOR.
- [x] Testar optimistic concurrency e unique active.
- [x] Testar snapshot e conversão integral/parcial, seleções inválidas e ownership.
- [x] Testar idempotência semântica/expected version/sucessor e novos CartItem IDs.
- [x] Testar controllers/repositories/PostgreSQL.
- [x] Executar module/architecture tests.

## 10. Cart-Integration

- [x] Consumir CatalogQueryApi em batch, sem repository Catalog.
- [ ] Expor CartCheckoutApi apenas ao Order (bloqueado até o módulo Order existir).
- [x] Testar checkout contra cart alterado simultaneamente.
- [ ] Testar novo cart após Order criado (bloqueado até o módulo Order existir).

## 11. Cart-Definition of Done

- [x] Carrinho próprio funciona e não reserva estoque.
- [x] Preços/subtotal vêm do Catalog e são apenas informativos.
- [ ] Checkout obtém snapshot e converte atomicamente com Order (bloqueado até o módulo Order existir).
- [x] Ownership e concorrência estão cobertos.
- [x] DTOs/entities/repositories respeitam fronteiras.
- [x] Migrations/testes/Modulith passam.
- [x] Documentação está atualizada.

As pendências restantes pertencem à orquestração transacional do módulo Order. O Cart já
expõe `CartCheckoutApi`, valida `customerId`, `expectedVersion` e `cartItemIds`, converte
idempotentemente a seleção e preserva os itens restantes em um sucessor ACTIVE; a integração
definitiva deve ser concluída pelo consumer real em Order.
