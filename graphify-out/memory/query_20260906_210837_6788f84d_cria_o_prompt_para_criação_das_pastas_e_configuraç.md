---
type: "query"
date: "2026-09-06T21:08:37.278292+00:00"
question: "cria o prompt para criação das pastas e configuração sem telas, com conexões do backend e tipos para futura integração Google Stitch"
contributor: "graphify"
outcome: "useful"
source_nodes: ["Google Stitch Storefront Guide", "Stitch Export and Reconciliation Workflow", "SPACE FIT Frontend Design System", "Security Architecture", "AuthController.java", "PublicCatalogController.java"]
---

# Q: cria o prompt para criação das pastas e configuração sem telas, com conexões do backend e tipos para futura integração Google Stitch

## Answer

Expanded via graph vocab: [frontend, storefront, google, stitch, api, types, backend, configuration]. Prompt definido para scaffold pnpm monorepo com React, TypeScript e Vite, apps storefront/admin, pacotes contracts/api-client/auth/config e espaços reservados para UI/tokens. Proíbe telas, estilos e componentes visuais. Configura proxy /api, cookies de sessão, CSRF XSRF-TOKEN/X-XSRF-TOKEN, erros/paginação/correlation ID, clientes tipados derivados dos DTOs Java existentes e testes sem UI. O código exportado do Stitch será integrado depois e não deve ser antecipado.

## Outcome

- Signal: useful

## Source Nodes

- Google Stitch Storefront Guide
- Stitch Export and Reconciliation Workflow
- SPACE FIT Frontend Design System
- Security Architecture
- AuthController.java
- PublicCatalogController.java