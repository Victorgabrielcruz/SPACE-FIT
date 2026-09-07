---
type: "query"
date: "2026-09-06T23:44:13.913762+00:00"
question: "quais modulos do backend faltam ser feitos ?"
contributor: "graphify"
outcome: "useful"
source_nodes: ["Cart Module", "Order Aggregate", "Payment Module", "Reporting Module", "Notification Module", "SalesItemView"]
---

# Q: quais modulos do backend faltam ser feitos ?

## Answer

Expansão pelo vocabulário do grafo: backend, controller, module, order, payment, sales, reporting, notification, catalog, customer, identity, inventory. Módulos de negócio documentados mas sem pacote Java ou controllers: Cart, Order, Payment, Sales, Reporting e Notification. Identity, Customer e Catalog já possuem implementação; estoque/inventory está implementado dentro de Catalog. Messaging existe como infraestrutura de confiabilidade, mas não substitui Notification.

## Outcome

- Signal: useful

## Source Nodes

- Cart Module
- Order Aggregate
- Payment Module
- Reporting Module
- Notification Module
- SalesItemView