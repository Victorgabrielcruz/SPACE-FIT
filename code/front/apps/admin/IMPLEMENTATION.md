# SPACE FIT Admin — reconciliação Stitch/API

Fonte visual: projeto privado Google Stitch `3324361861713833242`, **SPACE FIT Portal Operacional**. Os HTMLs e screenshots consultados estão registrados em `.stitch/metadata.json` e separados nos lotes `SF-GT-01` e `SF-GT-02`.

## Decisões canônicas

- A tela `d3ed0a1875a748c6ba91e3e4e269a1b7` (Visão Geral — Painel da Proprietária) é a referência canônica do dashboard. A tela `a5fd11dd59f64f4384d099e130930799` foi tratada como variante anterior. Os valores financeiros e pedidos demonstrativos estão isolados em `dashboard-mocks.ts` e são consumidos por `DashboardRepository`, prontos para substituição pelos módulos reais.
- A prancha `b10e29b589814dc9be1580d20a0fceae` é a referência dos tokens e componentes. Tailwind/CDN, handlers inline e dados demonstrativos do HTML exportado não foram copiados.
- Desktop usa sidebar de 260px e topbar de 64px. Mobile usa drawer de navegação e transforma tabelas em blocos operacionais, seguindo as nove referências mobile.
- A responsividade do dashboard é orientada pela largura útil do conteúdo: a grade principal passa para uma coluna em 1080px, os indicadores passam de quatro para dois em 900px, pedidos viram cards em 860px, ações e estoque crítico passam para uma coluna em 620px e os indicadores passam para uma coluna em 340px. A moldura global recolhe a sidebar em 1024px e simplifica a topbar em 1240px para evitar colisões em notebooks.

## Rotas e referências principais

| Rota                                               | Stitch                                             | Situação funcional                               |
| -------------------------------------------------- | -------------------------------------------------- | ------------------------------------------------ |
| `/login`                                           | `dda560...`, `ea7f75...`                           | AuthClient real                                  |
| `/`                                                | `d3ed0a...`, `d777a7...`                           | Catalog/stock reais; métricas e pedidos isolados em mock |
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

- O Stitch contém faturamento, pedidos, vendas, pagamentos, relatórios, notificações, exportação CSV e dados comerciais demonstrativos. Faturamento, resumo mensal, pedidos recentes e notificações usam repositories mockados e substituíveis; as demais páginas continuam como estados indisponíveis até existirem contratos públicos.
- Endpoints pendentes para remover os mocks do dashboard: `GET /api/v1/admin/dashboard/summary?date=YYYY-MM-DD`, `PUT /api/v1/admin/dashboard/monthly-goals/{yyyy-MM}`, `GET /api/v1/admin/orders`, `GET /api/v1/admin/orders/{orderId}`, `GET /api/v1/admin/notifications` e `PATCH /api/v1/admin/notifications/{notificationId}/read` (nomes propostos, ainda inexistentes no backend).
- `GET /api/v1/admin/dashboard/summary` deve aceitar `date` em ISO `YYYY-MM-DD` e devolver o faturamento e os indicadores correspondentes ao dia e ao mês da data selecionada. `PUT /api/v1/admin/dashboard/monthly-goals/{yyyy-MM}` deve aceitar `{ "amount": number }`, validar valor positivo, restringir alteração à proprietária ou a uma futura permissão administrativa de relatórios e devolver `month`, `amount` e `updatedAt`.
- A listagem `GET /api/v1/admin/orders` deve executar filtros no servidor e aceitar, no mínimo, `date`, `search`, `status`, `page` e `size`, com ordenação padrão por `placedAt` decrescente. A resposta esperada segue `PageResponse<DashboardOrder>`. O frontend já aplica debounce à busca, inclui todos os filtros na chave do React Query e os encaminha de forma tipada ao `DashboardRepository`; a implementação mockada reproduz o contrato sem acoplar os componentes aos dados locais.
- `GET /api/v1/admin/notifications` deve devolver notificações ordenadas por `createdAt` decrescente, incluindo `id`, `title`, `description`, `createdAt`, `href`, `icon`, `tone` e `read`. `PATCH /api/v1/admin/notifications/{notificationId}/read` deve registrar a leitura de forma idempotente para a usuária autenticada. Até esses contratos existirem, `NotificationRepository` consome dados isolados em `notification-mocks.ts`.
- O DTO administrativo de cliente não contém e-mail nem endereços; a UI não inventa nem busca esses dados por endpoints de autoatendimento.
- A API de estoque não lista todo o estoque; a rota mostra a lista real de estoque baixo e detalha uma variante por ID.
- Roles `EMPLOYEE` e `MANAGER` existem no tipo compartilhado, porém não são atribuíveis pela UI do MVP.
