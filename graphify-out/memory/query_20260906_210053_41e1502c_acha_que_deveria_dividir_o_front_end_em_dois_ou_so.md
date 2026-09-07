---
type: "query"
date: "2026-09-06T21:00:53.803745+00:00"
question: "acha que deveria dividir o front end em dois ou so um unificado w"
contributor: "graphify"
outcome: "useful"
source_nodes: ["SPACE FIT Frontend Design System", "PublicCatalogController.java", "AdminCustomerController", "AuthenticatedIdentity"]
---

# Q: acha que deveria dividir o front end em dois ou so um unificado w

## Answer

Expanded from original query via vocab: [frontend, web, mobile, app, client, admin, customer]. Recomendação: um monorepo frontend com duas aplicações web separadas: storefront para cliente e backoffice para owner/employee, compartilhando design tokens, componentes básicos, cliente HTTP, tipos e autenticação. O projeto já distingue experiência editorial mobile-first do storefront e APIs públicas/self-service das APIs /api/v1/admin; juntar tudo em uma única aplicação aumenta acoplamento, bundle e risco de misturar permissões. Para o MVP, manter no mesmo repositório e pipeline evita sobrecarga operacional.

## Outcome

- Signal: useful

## Source Nodes

- SPACE FIT Frontend Design System
- PublicCatalogController.java
- AdminCustomerController
- AuthenticatedIdentity