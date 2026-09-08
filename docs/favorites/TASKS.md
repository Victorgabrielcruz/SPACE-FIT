# Favorites Module — Implementation Tasks

## 1. Domain

- [ ] Criar aggregate `Favorite` com id, customerId, productId e createdAt.
- [ ] Validar IDs obrigatórios e timestamp UTC.
- [ ] Definir unicidade lógica customerId/productId.
- [ ] Definir `FavoriteAvailabilityStatus` como projeção AVAILABLE/OUT_OF_STOCK/UNAVAILABLE.
- [ ] Manter favorito no nível de Product, não ProductVariant.
- [ ] Não persistir preço, imagem, estoque, status comercial ou dados de Customer.
- [ ] Não adicionar active/version/updatedAt sem requisito de negócio.

## 2. Application

- [ ] Implementar `AddFavorite` idempotente.
- [ ] Implementar `RemoveFavorite` idempotente.
- [ ] Implementar `ListOwnFavorites` paginado.
- [ ] Implementar `LookupOwnFavoriteStatus` em lote.
- [ ] Validar Product publicamente ativo antes de adicionar.
- [ ] Permitir favoritar Product ativo sem estoque.
- [ ] Hidratar uma página de favoritos com uma chamada batch ao Catalog.
- [ ] Projetar AVAILABLE quando houver variante vendável.
- [ ] Projetar OUT_OF_STOCK quando Product ativo não possuir variante vendável.
- [ ] Projetar UNAVAILABLE quando Product não estiver publicamente disponível.
- [ ] Preservar relação indisponível e permitir sua remoção.
- [ ] Diferenciar falha técnica do Catalog de Product indisponível.
- [ ] Propagar correlationId sem aceitar customerId do request.

## 3. Catalog Integration

- [ ] Avaliar/reutilizar `CatalogQueryApi` antes de criar nova interface pública.
- [ ] Expor consulta individual segura para validar Product favoritado.
- [ ] Expor consulta batch de produtos por IDs para Favoritos.
- [ ] Retornar somente projeção pública sem entity/repository/cost/estoque interno.
- [ ] Incluir status público agregado de disponibilidade/sellable.
- [ ] Calcular sellable com `quantity - reservedQuantity`, nunca apenas quantity.
- [ ] Filtrar Product/Category/ancestral inativos conforme regra pública.
- [ ] Garantir que Catalog não dependa de Favorites.
- [ ] Testar contrato e named interface com Spring Modulith.

## 4. Infrastructure

- [ ] Criar `FavoriteRepository` interno.
- [ ] Criar entity JPA e mapper internos.
- [ ] Implementar find/exists/delete por customerId+productId.
- [ ] Implementar paginação por customerId, createdAt DESC e id ASC.
- [ ] Implementar lookup de interseção por customerId e productIds.
- [ ] Traduzir corrida de unique em retorno idempotente.
- [ ] Evitar lock durante consulta ao Catalog.
- [ ] Evitar N+1 na hidratação.
- [ ] Adicionar métricas agregadas sem IDs pessoais como tags.

## 5. API

- [ ] Criar `FavoriteResponse`.
- [ ] Criar `FavoriteItemResponse` com availabilityStatus e product opcional.
- [ ] Criar `FavoriteListResponse` paginado.
- [ ] Criar `FavoriteStatusResponse`.
- [ ] Implementar GET `/api/v1/customers/me/favorites`.
- [ ] Implementar PUT `/api/v1/customers/me/favorites/{productId}`.
- [ ] Implementar DELETE `/api/v1/customers/me/favorites/{productId}`.
- [ ] Implementar GET `/api/v1/customers/me/favorites/status?productIds=...`.
- [ ] Aplicar page>=0, size padrão 20 e intervalo 1..50.
- [ ] Limitar lookup a 50 UUIDs distintos.
- [ ] Definir PUT repetido como 200 com o recurso atual.
- [ ] Definir DELETE existente/inexistente como 204.
- [ ] Mapear 400/401/403/404/503 sem detalhes internos.
- [ ] Aplicar `Cache-Control: private, no-store`.
- [ ] Não criar endpoint toggle ou endpoint admin.

## 6. Database

- [ ] Criar schema `favorites`.
- [ ] Adicionar localização Flyway `db/migration/favorites`.
- [ ] Criar tabela `favorites.favorite`.
- [ ] Criar PK UUID e created_at TIMESTAMPTZ.
- [ ] Criar unique nomeada `(customer_id, product_id)`.
- [ ] Criar índice `(customer_id, created_at DESC, id ASC)`.
- [ ] Criar índice por product_id se justificado pelas consultas/reconciliação.
- [ ] Não criar FK para Customer ou Product.
- [ ] Não criar colunas duplicadas de Product/Customer.
- [ ] Não inserir favoritos de demonstração.
- [ ] Validar migration limpa/upgrade e `ddl-auto=validate` no PostgreSQL.

## 7. Security and Privacy

- [ ] Adicionar permission `FAVORITE_MANAGE_OWN`.
- [ ] Conceder FAVORITE_MANAGE_OWN ao CUSTOMER na migration/seed controlado.
- [ ] Exigir autenticação e permission em todos os endpoints.
- [ ] Derivar customerId exclusivamente da sessão autenticada.
- [ ] Incluir customerId em todas as queries públicas de ownership.
- [ ] Bloquear Customer A em Favorite B sem confirmar existência.
- [ ] Exigir CSRF em PUT/DELETE.
- [ ] Impedir mass assignment de customerId/product data/timestamps.
- [ ] Não permitir OWNER consultar favoritos individuais por endpoint administrativo.
- [ ] Evitar listas completas e associações pessoais em logs/métricas.
- [ ] Documentar revisão LGPD antes de exportação, analytics ou recomendação.

## 8. Validation

- [ ] Validar UUID do Product.
- [ ] Validar paginação e limites.
- [ ] Normalizar duplicatas do lookup.
- [ ] Validar Product ativo sem exigir estoque positivo.
- [ ] Não aceitar Favorite de Product/Category publicamente inativo.
- [ ] Validar resposta Catalog ausente/incompleta sem inventar dados.
- [ ] Garantir que falha técnica não seja tratada como UNAVAILABLE.

## 9. Events

- [ ] Confirmar que não há evento externo sem consumidor no MVP.
- [ ] Não consumir eventos Product para manter cópia local.
- [ ] Não publicar FavoriteAdded/FavoriteRemoved antecipadamente.
- [ ] Documentar contrato versionado antes de futura integração Reporting/Recommendation.
- [ ] Planejar anonimização/exclusão futura sem acessar CustomerRepository.

## 10. Frontend Contracts and Client

- [ ] Adicionar contratos Favorites em `packages/contracts`.
- [ ] Exportar contratos no index do pacote.
- [ ] Adicionar client methods tipados em `packages/api-client`.
- [ ] Não aceitar/store customerId no client público.
- [ ] Invalidar/refetch listagem e status após PUT/DELETE.
- [ ] Tratar 401 direcionando ao login sem perder contexto de navegação quando possível.
- [ ] Tratar 503 sem marcar corações incorretamente como removidos.

## 11. Frontend Storefront

- [ ] Criar interface/repository de Favoritos sem acoplamento a mocks.
- [ ] Integrar coração do Product Card ao lookup em lote.
- [ ] Integrar ação no detalhe do produto.
- [ ] Implementar página “Seus favoritos” desktop 1440px.
- [ ] Implementar página “Seus favoritos” mobile 390px.
- [ ] Reutilizar Product Card oficial.
- [ ] Exibir coração preenchido Space Navy quando favoritado.
- [ ] Manter alvos interativos mínimos de 44px e labels para leitor de tela.
- [ ] Anunciar “Salvo nos seus favoritos.” em live region moderada.
- [ ] Anunciar “Removido dos favoritos.” em live region moderada.
- [ ] Implementar estado vazio “Seus favoritos começam aqui.” com CTA “VER NOVIDADES”.
- [ ] Exibir OUT_OF_STOCK sem permitir compra direta indisponível.
- [ ] Exibir/remover item UNAVAILABLE sem dados comerciais inventados.
- [ ] Implementar optimistic UI com rollback visual em falha.
- [ ] Manter catálogo utilizável quando serviço de Favoritos falhar.
- [ ] Não usar a palavra wishlist na interface.

## 12. Tests

- [ ] Testar Favorite e validações unitariamente.
- [ ] Testar PUT idempotente sequencial.
- [ ] Testar dois PUTs concorrentes criando uma linha.
- [ ] Testar DELETE idempotente.
- [ ] Testar Product ativo com e sem estoque.
- [ ] Testar Product/Category/ancestral inativo.
- [ ] Testar preservação e remoção de UNAVAILABLE.
- [ ] Testar reativação e atualização de preço/imagem via Catalog.
- [ ] Testar paginação, total e ordenação determinística.
- [ ] Testar lookup vazio, duplicado, parcial e acima de 50.
- [ ] Testar Catalog indisponível retornando 503.
- [ ] Testar ausência de N+1 e uma chamada Catalog por página.
- [ ] Testar ownership/IDOR/401/403/CSRF.
- [ ] Testar que DTOs não expõem customerId/cost/stock interno.
- [ ] Testar migrations/repository/PostgreSQL/Testcontainers.
- [ ] Testar controllers e Spring Modulith.
- [ ] Testar contratos/api-client/componentes frontend.
- [ ] Testar teclado, leitor de tela e live region.
- [ ] Testar visualmente as telas Stitch EC25 e EC26.

## 13. Architecture Documentation

- [ ] Adicionar Favorites à visão e ownership de `MODULES.md`.
- [ ] Atualizar matriz síncrona: Favorites → Catalog e Shared.
- [ ] Adicionar schema/tabela/localização Flyway em `DATABASE.md`.
- [ ] Adicionar FAVORITE_MANAGE_OWN e matriz CUSTOMER em `SECURITY.md`.
- [ ] Registrar ausência de eventos externos no MVP em `EVENTS.md`.
- [ ] Atualizar configuração/testes Spring Modulith.
- [ ] Atualizar README de contratos e rotas frontend.

## 14. Integration

- [ ] Integrar AuthenticatedIdentity/CurrentCustomer sem consultar CustomerRepository.
- [ ] Integrar Catalog em batch e por API pública.
- [ ] Garantir ausência de repository/entity/FK cross-module.
- [ ] Integrar Product Card, detalhe, header/conta e página Favoritos.
- [ ] Confirmar que favoritar não reserva nem altera estoque.
- [ ] Confirmar que falha em Favorites não impede navegar pelo Catalog.
- [ ] Confirmar que produto reativado reaparece sem recriar a relação.

## 15. Definition of Done

- [ ] CUSTOMER adiciona e remove favoritos de forma idempotente.
- [ ] Cada Product aparece no máximo uma vez por Customer.
- [ ] Listagem é própria, paginada e hidratada em batch.
- [ ] Product ativo sem estoque permanece favorito como OUT_OF_STOCK.
- [ ] Product inativo permanece removível como UNAVAILABLE.
- [ ] Favorito nunca reserva estoque ou copia dados comerciais.
- [ ] Product Cards carregam estado de coração em lote.
- [ ] Página desktop/mobile e estado vazio seguem o Stitch/design system.
- [ ] Ownership, CSRF, permission e privacidade estão testados.
- [ ] Nenhum endpoint administrativo de preferências individuais existe.
- [ ] Nenhum repository/entity/FK cross-module foi introduzido.
- [ ] Migrations/Testcontainers/Modulith/backend/frontend passam.
- [ ] Documentação arquitetural global está atualizada.
