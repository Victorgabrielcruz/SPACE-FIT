# SPACE FIT Admin — reconciliação Stitch/API

Fonte visual: projeto privado Google Stitch `3324361861713833242`, **SPACE FIT Portal Operacional**. Os HTMLs e screenshots consultados estão registrados em `.stitch/metadata.json` e separados nos lotes `SF-GT-01` e `SF-GT-02`.

## Decisões canônicas

- A tela `d3ed0a1875a748c6ba91e3e4e269a1b7` (Visão Geral — Painel da Proprietária) é a referência canônica do dashboard. A tela `a5fd11dd59f64f4384d099e130930799` foi tratada como variante anterior; sua composição em cards/tabelas foi preservada, mas valores financeiros fictícios foram removidos.
- A prancha `b10e29b589814dc9be1580d20a0fceae` é a referência dos tokens e componentes. Tailwind/CDN, handlers inline e dados demonstrativos do HTML exportado não foram copiados.
- Desktop usa sidebar de 260px e topbar de 64px. Mobile usa drawer de navegação e transforma tabelas em blocos operacionais, seguindo as nove referências mobile.

## Rotas e referências principais

| Rota                                               | Stitch                                             | Situação funcional                               |
| -------------------------------------------------- | -------------------------------------------------- | ------------------------------------------------ |
| `/login`                                           | `dda560...`, `ea7f75...`                           | AuthClient real                                  |
| `/`                                                | `d3ed0a...`, `d777a7...`                           | Catalog/stock reais; métricas aguardam Reporting |
| `/products`, `/products/new`, `/products/:id/edit` | `f1bd99...`, `995d91...`, `12aadf...`              | AdminClient real                                 |
| `/categories`                                      | `f282af...`                                        | AdminClient real                                 |
| `/stock`, `/stock/:variantId`                      | `e8469a...`, `7fadae...`, `2dd409...`, `55755a...` | AdminClient real                                 |
| `/labels`                                          | `a4ae4d...`                                        | AdminClient real                                 |
| `/customers`, `/customers/:id`                     | `0576b0...`, `05703b...`                           | AdminClient real                                 |
| `/users`, `/users/:id`, `/roles`                   | `4cf163...`, `ed6798...`, `a9b523...`              | AdminClient real                                 |
| `/audit`                                           | `a93381...`, `ed6798...`                           | AdminClient real                                 |
| `/orders`, `/orders/:id`                           | `369104...`, `ad3764...`, `c1689a...`              | aguarda Order público                            |
| `/sales/new`                                       | `4638f3...`                                        | aguarda Sales público                            |
| `/payments`, `/payments/:id`                       | `b61865...`, `08bf0c...`                           | aguarda Payment público                          |
| `/reports`                                         | `1d7671...`, `df92a5...`                           | aguarda Reporting público                        |

## Divergências de contrato

- O Stitch contém faturamento, pedidos, vendas, pagamentos, relatórios, notificações, exportação CSV e dados comerciais demonstrativos. Esses módulos/ações não têm contratos públicos completos e aparecem somente como estados indisponíveis.
- O DTO administrativo de cliente não contém e-mail nem endereços; a UI não inventa nem busca esses dados por endpoints de autoatendimento.
- A API de estoque não lista todo o estoque; a rota mostra a lista real de estoque baixo e detalha uma variante por ID.
- Roles `EMPLOYEE` e `MANAGER` existem no tipo compartilhado, porém não são atribuíveis pela UI do MVP.
