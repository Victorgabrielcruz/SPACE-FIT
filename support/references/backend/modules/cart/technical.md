# Cart Module — Technical Documentation

> **Classificação documental:** SUPPORT / REFERENCE / NEEDS REVIEW. Este arquivo é útil para compreender o desenho anterior, mas não substitui código/migrations/testes como evidência do implementado nem requisitos/ADRs como baseline-alvo.

## 1. Objetivo

O módulo `cart` registra a intenção de compra do CUSTOMER autenticado. Ele mantém variantes e quantidades, monta subtotal informativo usando preço oficial do Catalog e fornece snapshot ao checkout.

Adicionar ao carrinho **não reserva estoque**. Disponibilidade e preço são revalidados no checkout.

## 2. Escopo e não escopo

### Incluído

- `Cart` e `CartItem`;
- um carrinho ativo por Customer;
- adicionar, incrementar, alterar, remover e limpar;
- subtotal atual consultado no Catalog;
- conversão explícita de uma seleção de CartItems em Order, preservando os demais em um sucessor ACTIVE.

### Não incluído

- carrinho anônimo/merge de sessão no MVP;
- reserva de estoque;
- preço confiável persistido;
- cupom, frete, pagamento e Order;
- recomendação de produtos.

## 3. Arquitetura

```text
com.spacefit.cart
├── CartCheckoutApi
├── domain
│   ├── cart
│   └── item
├── application
├── infrastructure/persistence
└── api
```

Cart depende de `CatalogQueryApi` para validar/precificar variantes em lote. `customerId` vem do principal; Cart não acessa CustomerRepository.

## 4. Modelo de domínio

### 4.1 Cart

| Atributo | Tipo | Regra |
|---|---|---|
| `id` | UUID | PK |
| `customerId` | UUID | externo, um ACTIVE por customer |
| `status` | CartStatus | ACTIVE ou CONVERTED |
| `convertedOrderId` | UUID? | preenchido na conversão |
| `createdAt` | Instant | UTC |
| `updatedAt` | Instant | muda a cada item |
| `version` | long | optimistic locking |

### 4.2 CartItem

| Atributo | Tipo | Regra |
|---|---|---|
| `id` | UUID | PK |
| `cartId` | UUID | FK interna |
| `productVariantId` | UUID | ID externo Catalog |
| `quantity` | int | `>0`, limite operacional configurado |
| `createdAt` | Instant | UTC |
| `updatedAt` | Instant | UTC |

Preço, nome e imagem não são persistidos em CartItem. São dados atuais de apresentação; Order criará snapshots históricos.
Seleção também não é estado do CartItem: não existe `selected`, `checked`,
`selectedForCheckout` ou `includeInOrder` na entidade ou em `cart.cart_item`.
Os checkboxes pertencem à tela e somente seus `cartItemIds` são enviados no checkout.

### 4.3 Value Objects/enums

- `CartStatus`: `ACTIVE`, `CONVERTED`.
- `CartQuantity`: inteiro positivo, máximo inicial configurável (por exemplo 99), sem prometer estoque.
- `CartSnapshot`: cartId/version/customerId e somente os itens explicitamente selecionados para checkout.
- `CartSnapshotItem`: cartItemId/productVariantId/quantity carregados do carrinho persistido, sem preço.
- `CartPriceView`: subtotal/linhas calculados a partir do Catalog.

## 5. Relacionamentos

```text
Customer 1 ---- 0..* Cart   [um ACTIVE]
Cart 1 ---- 0..* CartItem
CartItem * ---- 1 ProductVariant [ID externo]
```

## 6. UML

```plantuml
@startuml
title Cart Module

enum CartStatus {
  ACTIVE
  CONVERTED
}

class Cart <<Aggregate>> {
  id: UUID
  customerId: UUID
  status: CartStatus
  convertedOrderId: UUID?
  createdAt: Instant
  updatedAt: Instant
  version: long
  +addItem(variantId, quantity)
  +changeQuantity(itemId, quantity)
  +removeItem(itemId)
  +clear()
  +checkoutSelection(cartItemIds)
  +splitAndConvert(cartItemIds, orderId, successorIds)
}

class CartItem {
  id: UUID
  productVariantId: UUID
  quantity: int
  createdAt: Instant
  updatedAt: Instant
}

Cart "1" *-- "0..*" CartItem
Cart --> CartStatus
@enduml
```

## 7. Regras de negócio

1. Customer possui no máximo um Cart ACTIVE.
2. Cart é criado de forma lazy no primeiro GET/add.
3. Variante precisa existir e estar ativa para ser adicionada.
4. Pode-se exigir disponibilidade positiva no add para UX, mas isso não reserva nem garante checkout.
5. Mesma variante no mesmo cart incrementa a linha, não duplica item.
6. Quantity é inteira e positiva.
7. Alterar para zero não é permitido; usar DELETE.
8. CUSTOMER não altera cart de outro customer.
9. Request nunca contém preço, desconto ou subtotal confiável.
10. Subtotal é soma de `officialEffectivePrice * quantity`, com BigDecimal.
11. Cart CONVERTED não aceita alteração.
12. Checkout informa uma seleção não vazia e sem IDs duplicados; nenhum ID ausente ou de outro carrinho é ignorado.
13. O carrinho CONVERTED mantém exatamente os itens selecionados que originaram uma Order.
14. Itens não selecionados recebem novos CartItem IDs e permanecem, com variantes e quantidades preservadas, em um sucessor ACTIVE do mesmo Customer.
15. Seleção integral não cria sucessor vazio; o próximo GET cria o novo ACTIVE de forma lazy.
16. Checkout revalida tudo e chama Cart na mesma transação local do Order.
17. Retry só é idempotente para mesmo orderId e mesmo conjunto de cartItemIds; seleção diferente é conflito.
18. `expectedVersion` impede converter snapshot desatualizado e produz `CART_CONCURRENTLY_UPDATED`.
19. `customerId` autenticado é revalidado também na API Java interna.
20. Falha de catálogo não retorna subtotal inventado; informa erro/retry.

## 8. Casos de uso

- `GetOrCreateActiveCart`.
- `GetCart`: batch quote e response.
- `AddCartItem`: valida variant, incrementa ou cria.
- `ChangeCartItemQuantity`.
- `RemoveCartItem`.
- `ClearCart`.
- `GetCheckoutSnapshot`: seleção explícita por `cartItemIds`.
- `ConvertSelection`: customerId + cartId + expectedVersion + orderId + `cartItemIds`, idempotente pelo comando semântico completo.

## 9. API pública interna

### `CartCheckoutApi`

- `getCheckoutSnapshot(customerId, selectedCartItemIds)` retorna somente linhas solicitadas, em ordem determinística, com cartItemId, variant e quantity persistidos;
- `convertSelection(customerId, cartId, expectedVersion, orderId, selectedCartItemIds)` valida ownership, status, versão e seleção;
- repetição com mesmo orderId e mesmo conjunto selecionado retorna sucesso sem novo efeito;
- mesmo orderId com seleção diferente ou outro orderId em cart convertido gera conflito.

Nenhuma operação permite converter implicitamente o carrinho inteiro. Snapshot não consulta
nem reserva estoque e nunca trata preço como dado confiável.

Order não recebe Cart entity nem chama repository.

## 10. REST API

Todos exigem CUSTOMER/CART_MANAGE_OWN.

| Método/URL | Objetivo | Request/Response |
|---|---|---|
| `GET /api/v1/cart` | obter/criar cart e subtotal atual | `CartResponse` |
| `POST /api/v1/cart/items` | adicionar/incrementar variante | `AddCartItemRequest`; `200/201` |
| `PATCH /api/v1/cart/items/{itemId}` | alterar quantity | `UpdateCartItemRequest`; `200` |
| `DELETE /api/v1/cart/items/{itemId}` | remover linha própria | `204` |
| `DELETE /api/v1/cart` | limpar itens | `204` |

Códigos: `400` validação, `401`, `403` authority, `404` item próprio/variant, `409` cart concorrente/inativo/indisponibilidade relevante.

## 11. DTOs

- `AddCartItemRequest`: `productVariantId`, `quantity`;
- `UpdateCartItemRequest`: `quantity`;
- `CartItemResponse`: itemId, variant/product summary, quantity, unitPrice atual, lineTotal, availability, image;
- `CartResponse`: id, items, subtotal, currency, updatedAt, version;
- `CartSnapshot` interno: cartId/version/customerId e linhas selecionadas com cartItemId/productVariantId/quantity;
- nenhuma request aceita unitPrice/subtotal/customerId.

## 12. Repositories e queries

- `CartRepository`: find active by customer, lock/unique, by id+customer e persistência atômica da conversão/divisão;
- `CartItemRepository` pode ser detalhe do aggregate/adapter;
- unique `(cart_id, product_variant_id)`;
- repository sempre interno.

Catalog quote deve ser batch para evitar uma chamada/query por item. A montagem de response ocorre fora da entity, em application mapper.

## 13. Transações e concorrência

- add/update/remove/clear/convertSelection são transacionais;
- optimistic version detecta duas abas alterando o mesmo cart;
- unique active/cart item resolve races finais;
- em conflito, retornar `409 CART_CONCURRENTLY_UPDATED` e cliente refaz GET;
- checkout usa expected cart version para não converter snapshot desatualizado;
- na seleção parcial, o update/flush do original para CONVERTED ocorre antes do insert do sucessor ACTIVE; isso respeita `uk_cart_active_customer` sem depender da ordenação acidental do Hibernate;
- falha ao inserir o sucessor reverte a conversão original;
- não manter transação aberta durante chamada externa; Catalog é chamada Java local.

## 14. Segurança

- customerId sempre deriva do principal;
- query de item inclui cart/customer ownership;
- item de outro customer retorna 404;
- CUSTOMER não lê cart de outro;
- OWNER não manipula cart alheio por endpoint genérico no MVP;
- mass assignment de preço/customer/status é impossível por DTO.

## 15. Eventos

Nenhum evento público no MVP. Conversão é chamada síncrona do Order. Não publicar `CartUpdated` sem consumer.

## 16. Exceptions

- `ActiveCartNotFoundException` normalmente causa criação lazy;
- `CartItemNotFoundException` → 404;
- `CartNotActiveException` → 409;
- `InvalidCartQuantityException` → 400;
- `VariantUnavailableForCartException` → 409;
- `CartConcurrentUpdateException` → 409;
- `CartAlreadyConvertedException` → 409, salvo mesma order idempotente.
- `EmptyCartSelectionException` e `DuplicateCartSelectionItemException` → seleção inválida;
- `CartSelectionItemNotFoundException` → nenhum ID inválido é ignorado;
- `CartSelectionMismatchException` → retry semanticamente diferente;
- `CartOwnershipException` → resposta pública equivalente sem revelar carrinho alheio.

## 17. Migrations e testes

Migrations criam cart/cart_item, status checks, partial unique active e unique variant por cart.

Testes:

- add novo/repetido, update, remove, clear;
- zero/negativo/max;
- nenhum preço do frontend é aceito;
- subtotal usa preço efetivo oficial BigDecimal;
- integração real Cart–Catalog confirma que add não altera nem reserva estoque;
- snapshot desatualizado é rejeitado por `expectedVersion`;
- ownership Customer A/B;
- duas abas/version conflict;
- snapshot integral/parcial, ordem determinística, cartItemId e seleções inválidas;
- conversão integral/parcial, sucessor, novos IDs e preservação de quantidades;
- idempotência por orderId + conjunto selecionado e conflitos semânticos;
- flush seguro contra partial unique, rollback e conversões concorrentes em PostgreSQL;
- repository/controller/integration/Modulith.

`CartModuleIntegrationTest` valida o módulo isolado com PostgreSQL e a fronteira
`CartCheckoutApi`. `CartCatalogIntegrationTest` valida cotação oficial em lote contra o
Catalog real e comprova ausência de `stock_reservation` e `stock_movement` ao adicionar.
A revalidação final de preço/estoque e a atomicidade entre criação do pedido e conversão
do carrinho serão testadas pelo módulo Order quando ele for implementado.

## 18. Decisões/evoluções

- Apenas cart autenticado reduz complexidade inicial.
- Preço não é snapshot no Cart.
- Sem reserva antes do checkout.
- Seleção é transitória no frontend e nunca persistida no CartItem.
- Itens desmarcados permanecem em um Cart ACTIVE e não ficam no Cart CONVERTED.
- Futuro: guest cart/merge, cupom, expiração/abandono e analytics, apenas com requisitos reais.
