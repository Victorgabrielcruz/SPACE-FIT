---
type: "query"
date: "2026-09-06T21:05:23.180547+00:00"
question: "acha melhor ja começar o front ou terminar o back todo ?"
contributor: "graphify"
outcome: "useful"
source_nodes: ["PublicCatalogController.java", "SPACE FIT Frontend Design System", "CartCheckoutApi", "Transactional Checkout Orchestration", "Payment Module"]
---

# Q: acha melhor ja começar o front ou terminar o back todo ?

## Answer

Expanded from original query via graph vocab: [frontend, backend, storefront, catalog, identity, customer, cart, checkout, order, payment, api, security]. Recomendação: começar o frontend agora, sem esperar todo o backend. Catalog, Identity e Customer estão concluídos e já expõem endpoints suficientes para uma fatia vertical real; Cart, Order e Payment continuam pendentes. Iniciar pelo storefront, design system, catálogo, produto, autenticação e perfil; para carrinho/checkout usar contratos e mocks temporários e substituir por APIs reais módulo a módulo. Priorizar integração por fatias verticais e deixar o admin amplo para depois.

## Outcome

- Signal: useful

## Source Nodes

- PublicCatalogController.java
- SPACE FIT Frontend Design System
- CartCheckoutApi
- Transactional Checkout Orchestration
- Payment Module