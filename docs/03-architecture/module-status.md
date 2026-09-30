# Estado atual dos módulos do backend

## Finalidade e autoridade

Este documento substitui as referências de suporte como ponto canônico para responder **quais módulos existem hoje e qual é seu estado geral de implementação**. O código, as migrations, a configuração e os testes continuam sendo a autoridade para detalhes implementados; requisitos e ADRs definem o comportamento esperado.

Inventário verificado em 2026-09-21. Contagens representam arquivos Java encontrados, não cobertura nem aprovação de qualidade. Testes não foram executados nesta fase.

| Módulo/pacote | Estado implementado | Evidência resumida | Referência de suporte |
|---|---|---|---|
| `cart` | IMPLEMENTED para carrinho atual | 51 fontes; 13 arquivos de teste; controllers e migrations próprios | `support/references/backend/modules/cart/` |
| `catalog` | IMPLEMENTED para catálogo, imagens e estoque atual | 208 fontes; 29 testes; APIs públicas/admin e migrations próprias | `support/references/backend/modules/catalog/` |
| `customer` | IMPLEMENTED para perfil, endereços e consulta admin atual | 73 fontes; 22 testes; migrations próprias | `support/references/backend/modules/customer/` |
| `favorites` | IMPLEMENTED, com evidência de teste limitada | 16 fontes; 1 teste; API do cliente e migration própria | `support/references/backend/modules/favorites/` |
| `identity` | IMPLEMENTED para registro, login, sessão, usuários, roles e auditoria; password recovery NOT IMPLEMENTED | 117 fontes; 24 testes; Spring Security e Spring Session JDBC | referências antigas em `support/legacy-docs/backend/modules/identity/` |
| `messaging` | PARTIAL / NEEDS REVIEW | 27 fontes; 5 testes; outbox e transporte existem; [PEND-TECH-010 foi decidido](event-publication-decisions.md), mas migrações Identity/Customer, Catalog/Reporting e Catalog/Storefront, recovery e validação ainda pendem; CONF-011 continua aberto | sem referência modular canônica independente |
| `newsletter` | IMPLEMENTED para assinatura atual | 5 fontes; 2 testes; endpoint público e migration própria | sem referência modular canônica independente |
| `order` | IMPLEMENTED para checkout, consulta e tentativas de pagamento; PARTIAL para o ciclo canônico: Payment aprovado inicia `IN_PREPARATION`; novos totais/Payment excluem entrega; envio/entrega autorizados, aceite e projeções finais ainda pendentes | migrations de checkout/pagamento, lifecycle e finanças de entrega; testes de Order das Tasks 001/003 | desenho anterior em `support/legacy-docs/backend/modules/order/`; CONF-001–CONF-003 |
| `payment` | IMPLEMENTED para cobrança atual e webhook do Mercado Pago; Refund ledger NOT IMPLEMENTED | 89 fontes; 22 testes; migrations de cobrança e attempts | `support/references/backend/modules/payment/`; CONF-004/CONF-005 |
| `sales` | IMPLEMENTED para venda de balcão atual | 7 fontes; 2 testes; usa boundaries de Catalog e Payment | `support/references/backend/modules/sales/` |
| `shared` | IMPLEMENTED como suporte transversal | 7 fontes; sem diretório de testes próprio | fonte direta |
| `storefrontcontent` | IMPLEMENTED para home, mídia, heroes e Musas atuais | 104 fontes; 21 testes; APIs públicas/admin, storage e métricas | `support/references/backend/modules/storefront-content/` |

## Capacidades sem módulo implementado correspondente

| Capacidade esperada | Estado | Fonte canônica |
|---|---|---|
| Cancellation durável | NOT IMPLEMENTED | FR-002/FR-013; ADR-001; CONF-002 |
| Return | NOT IMPLEMENTED | FR-004/FR-005/FR-013; ADR-003; CONF-007 |
| Exchange | NOT IMPLEMENTED | FR-006; ADR-003; CONF-007 |
| Refund ledger, Attempts de Refund, allocations e reconciliação | NOT IMPLEMENTED | FR-007/FR-008/FR-012; ADR-002; CONF-005 |
| Notification para os novos fluxos | NOT IMPLEMENTED | FR-009; PEND-TECH-003 ainda pendente; PEND-TECH-010 decidiu boundary interno/externo, sem implementar módulo |
| Reporting como módulo autônomo | NOT IMPLEMENTED / não aprovado como boundary | nenhum módulo no código; drafts históricos não definem arquitetura |
| Recuperação de senha por código de e-mail | NOT IMPLEMENTED | FR-011; ADR-006; CONF-008–CONF-010 |

O diretório Java `inventory` está vazio. A capacidade de estoque atual vive dentro de `catalog`; a presença do diretório não comprova um módulo independente.

## Classificação das referências antigas

- `support/references/backend/modules/` contém descrições úteis do comportamento implementado no momento em que foram produzidas, mas não é fonte canônica e pode ficar obsoleto.
- `support/legacy-docs/backend/modules/identity/` e `.../order/` preservam desenhos incompatíveis com a baseline atual.
- documentos de `notification` e `reporting` preservados como drafts não comprovam implementação nem uma decisão arquitetural aceita.
- divergências materiais devem ser lidas em [conflitos](../09-management/conflicts.md), não resolvidas pelas referências de suporte.
