# Storefront Content Module — Implementation Tasks

## 1. Domain

- [x] Criar `HomePageConfiguration` com version/audit e regra de singleton lógico.
- [x] Criar `HomeSection` com type/title/enabled/position.
- [x] Definir `HomeSectionType` somente com HERO, FEATURED_CATEGORIES, NEW_ARRIVALS e MUSA_FIT no MVP.
- [x] Criar aggregate `HeroBanner` com conteúdo, mídia responsiva, CTA, publicação, prioridade e version.
- [x] Criar aggregate `MusaFitFeature` com conteúdo, mídia responsiva, CTA, posição, publicação e version.
- [x] Criar `FeaturedCategorySlot` com referência externa e ordenação.
- [x] Criar `StorefrontMedia` com metadata, storageId opaco e audit.
- [x] Criar value objects/enums `PublicationStatus`, `ContentLink`, `ContentLinkType` e `FocalPoint`.
- [x] Implementar transições DRAFT → PUBLISHED → ARCHIVED sem reativação implícita.
- [x] Implementar cálculo de publicação efetiva por Clock e janela `[from, until)`.
- [x] Implementar seleção determinística de um Hero em sobreposição.
- [x] Impedir delete físico de conteúdo já publicado.
- [x] Impedir remoção de mídia referenciada.

## 2. Application

- [x] Implementar `GetPublicStorefrontHome` como composição batch.
- [x] Implementar `GetStorefrontHomePreview` com instante controlado e warnings.
- [x] Implementar leitura/alteração da configuração da Home.
- [x] Implementar reordenação atômica e normalização de HomeSection.
- [x] Implementar seleção/reordenação atômica de categorias em destaque.
- [x] Implementar create/update/list/get/publish/archive de Hero.
- [x] Implementar create/update/list/get/reorder/publish/archive de Musa Fit.
- [x] Revalidar mídia, CTA, versão e janela no momento da publicação.
- [x] Validar Product/Category em lote através de `CatalogStorefrontApi`.
- [x] Omitir referências desativadas na leitura pública sem copiar dados comerciais.
- [x] Implementar upload, leitura e remoção segura de mídia não utilizada.
- [x] Implementar compensação para objeto enviado quando a persistência falhar.
- [x] Invalidar cache da Home somente depois do commit.
- [x] Propagar actorId e correlationId sem recebê-los do request.

## 3. Catalog Integration

- [x] Criar named interface/contrato público `CatalogStorefrontApi` no módulo Catalog.
- [x] Implementar `getPublicProductsByIds` em lote, sem cost/estoque interno/entity.
- [x] Implementar `getPublicCategoriesByIds` em lote com nome, publicPath e imagem pública.
- [x] Implementar `getNewArrivals(limit, referenceTime)` no Catálogo.
- [x] Aplicar fallback 7 dias → 30 dias → 90 dias → mais recentes somente quando a faixa estiver vazia.
- [x] Retornar `selectionWindow` e título calculado pelo backend.
- [x] Filtrar Product/Category/Variant inativos e produto sem variante vendável.
- [x] Ordenar lançamentos por createdAt DESC e id ASC.
- [x] Adicionar imagem e alt text ao aggregate/DTO público de Category no Catálogo.
- [x] Garantir que Storefront Content não acesse repository, entity ou schema Catalog.
- [x] Testar contrato público e dependência Modulith permitida.

## 4. Infrastructure

- [x] Criar repositories JPA internos por aggregate.
- [x] Criar adapters/mappers sem expor entities.
- [x] Implementar queries de publicação e preview sem N+1.
- [x] Implementar optimistic lock em Home, Hero e Musa Fit.
- [x] Implementar reorder em duas fases sob lock do conjunto.
- [x] Criar porta `StorefrontMediaStorage`.
- [x] Implementar adapter S3 com prefixo exclusivo e bucket privado.
- [x] Implementar configuração LocalStack/API S3 compatível para desenvolvimento.
- [x] Validar assinatura JPEG/PNG, limite, dimensões e metadata.
- [x] Gerar storageId/object key no servidor.
- [x] Implementar ETag/cache da Home, 304 e invalidação pós-commit.
- [x] Implementar ETag imutável/cache longo para mídia.
- [x] Adicionar métricas de composição, cache, referência inválida e falha de storage.

## 5. API

- [x] Criar contratos frontend públicos/admin em `packages/contracts`.
- [x] Criar client methods tipados em `packages/api-client`.
- [x] Implementar `GET /api/v1/storefront/home`.
- [x] Implementar `GET /api/v1/storefront-content/media/{id}/content` com autorização de publicação.
- [x] Implementar GET/PUT admin de configuração/seções da Home.
- [x] Implementar PUT admin de categorias em destaque.
- [x] Implementar GET admin de preview com `Cache-Control: no-store`.
- [x] Implementar endpoints admin de Hero.
- [x] Implementar endpoints admin de Musa Fit e ordenação.
- [x] Implementar endpoints admin de list/upload/delete de mídia.
- [x] Usar `expectedVersion` ou `If-Match` nas mutações concorrentes.
- [x] Mapear 400/404/409/413 sem expor SQL/storage/provider.
- [x] Garantir que response público omita campos internos e referências inativas.

## 6. Database

- [x] Criar schema `storefront_content`.
- [x] Adicionar localização Flyway do módulo com versão global única.
- [x] Criar `home_page_configuration` com version/audit/singleton lógico.
- [x] Criar `home_section` com FKs/uniques/checks de tipo e posição.
- [x] Criar `storefront_media` com unique storageId e checks de metadata.
- [x] Criar `hero_banner` com FKs internas, link, publicação, focal point e version.
- [x] Criar `musa_fit_feature` com FKs internas, link, ordem, publicação e version.
- [x] Criar `featured_category_slot` com unique home/category e home/position.
- [x] Não criar FK cross-schema para Product ou Category.
- [x] Criar índices de conteúdo efetivamente publicado e listagem admin.
- [x] Inserir somente configuração estrutural inicial, sem conteúdo comercial demo.
- [x] Validar migration limpa, upgrade e `ddl-auto=validate` no PostgreSQL.

## 7. Security and Audit

- [x] Adicionar `STOREFRONT_CONTENT_READ`.
- [x] Adicionar `STOREFRONT_CONTENT_MANAGE`.
- [x] Adicionar `STOREFRONT_CONTENT_PUBLISH`.
- [x] Adicionar `STOREFRONT_MEDIA_MANAGE`.
- [x] Conceder permissions ao OWNER na migration/seed controlado.
- [x] Proteger cada rota e caso de uso com permission específica.
- [x] Exigir CSRF em toda mutação autenticada.
- [x] Bloquear CUSTOMER e usuário sem escopo administrativo.
- [x] Criar AuditLog para publish/archive/reorder/configuração/categoria/mídia.
- [x] Obter actor somente por CurrentActor.
- [x] Rejeitar HTML, JavaScript, URL absoluta e path interno não allowlisted.
- [x] Proteger preview contra acesso público e cache compartilhado.
- [x] Impedir enumeração/download de mídia nunca publicada ou órfã pela API pública.
- [x] Evitar conteúdo binário, storageId e textos completos em logs/métricas.

## 8. Validation

- [x] Validar limites/trim/Unicode seguro de textos.
- [x] Validar `publishedFrom < publishedUntil` quando ambos existem.
- [x] Validar estados e version em publish/archive/update.
- [x] Validar regras ContentLink por tipo e CTA label.
- [x] Validar alt text versus decorativeImage.
- [x] Validar focalPoint entre 0 e 100.
- [x] Validar conjunto completo/sem duplicata nos requests de ordem.
- [x] Validar categoria ativa ao configurar destaque.
- [x] Validar Product/Category ativos ao publicar CTA.
- [x] Validar limite server-side de Hero, Musas, categorias e lançamentos.
- [x] Retornar warning administrativo para janelas de Hero sobrepostas.

## 9. Events and Cache

- [x] Não publicar evento externo sem consumidor real.
- [x] Implementar evento/reação interna pós-commit apenas para invalidação de cache.
- [x] Não consumir eventos Catalog para manter cópia local.
- [x] Documentar evento versionado antes de futura integração com CDN/analytics.
- [x] Garantir que rollback não invalide conteúdo publicado válido.

## 10. Frontend Admin

- [x] Adicionar item reutilizável `Conteúdo da Loja` na navegação lateral.
- [x] Implementar visão geral da Home com status das seções.
- [x] Implementar editor de Hero com preview desktop/mobile.
- [x] Implementar upload/seleção de imagem desktop e mobile.
- [x] Implementar focal point e texto alternativo/decorativo.
- [x] Implementar editor estruturado de CTA Product/Category/Internal Path.
- [x] Implementar agendamento, publicação, arquivamento e conflito de versão.
- [x] Exibir warning de sobreposição de Hero antes de publicar.
- [x] Implementar catálogo/listagem e editor de Musa Fit.
- [x] Implementar reordenação acessível de Musas e seções.
- [x] Implementar seleção/reordenação de categorias em destaque.
- [x] Implementar preview autenticado orientado pelo mesmo contrato público do storefront.
- [x] Exibir estados loading/empty/error/success e confirmação de ações críticas.
- [x] Respeitar permissions da sessão para ocultar/desabilitar ações sem confiar apenas na UI.

## 11. Frontend Storefront

- [ ] Consumir somente `GET /api/v1/storefront/home` para composição editorial.
- [ ] Renderizar seções pela ordem e type allowlisted.
- [ ] Implementar Hero responsivo com fallback de mídia mobile para desktop.
- [ ] Implementar imagens responsivas, alt/decorative e focal point.
- [ ] Renderizar CTA somente quando href resolvido for retornado.
- [ ] Implementar categorias em destaque com imagem pública do Catálogo.
- [ ] Implementar título dinâmico de lançamentos conforme `selectionWindow`.
- [ ] Implementar seção Musa Fit responsiva.
- [ ] Não refazer filtro de lançamentos ou disponibilidade no cliente.
- [ ] Tratar seções vazias/indisponíveis sem quebrar a Home.
- [ ] Usar skeletons com dimensões estáveis para evitar layout shift.
- [ ] Testar desktop, mobile 390px, teclado, leitor de tela e reduced motion.

## 12. Tests

- [ ] Testar entities/value objects/regras unitariamente.
- [ ] Testar publicação efetiva nos limites exatos de from/until.
- [ ] Testar Hero vencedor com prioridade, data e id de desempate.
- [ ] Testar transições inválidas e arquivamento idempotente.
- [ ] Testar optimistic lock em duas edições concorrentes.
- [ ] Testar reorder concorrente e unique de posições.
- [ ] Testar featured categories duplicadas/inativas/removidas.
- [x] Testar CTA seguro e rejeição de open redirect/XSS.
- [ ] Testar alt/decorative/focal point.
- [ ] Testar upload por assinatura/tamanho/dimensão e compensação de falha.
- [ ] Testar mídia referenciada e mídia pública não publicada.
- [ ] Testar endpoint público sem dados internos/rascunhos/arquivados.
- [ ] Testar preview e endpoints admin com 401/403/CSRF/permissions.
- [x] Testar AuditLog das operações críticas.
- [ ] Testar cache hit, ETag/304, invalidação pós-commit e rollback.
- [ ] Testar composição batch e ausência de N+1.
- [ ] Testar Catálogo indisponível e referências desativadas sem vazamento.
- [x] Testar fallback 7/30/90/latest e timezone com Clock fixo.
- [ ] Testar repositories/controllers/PostgreSQL/LocalStack/Modulith.
- [ ] Testar contratos TypeScript e componentes admin/storefront.
- [ ] Testar visualmente Home Desktop e Mobile 390px contra Stitch.

## 13. Architecture Documentation

- [ ] Adicionar Storefront Content à visão e ownership de `MODULES.md`.
- [ ] Atualizar matriz síncrona: Storefront Content → Catalog e Shared.
- [x] Adicionar schema/tabelas/localização Flyway em `DATABASE.md`.
- [x] Adicionar permissions e matriz OWNER em `SECURITY.md`.
- [x] Registrar ausência de eventos externos no MVP em `EVENTS.md`.
- [ ] Atualizar configuração Modulith/named interfaces e testes arquiteturais.
- [x] Documentar variáveis de bucket/prefixo/tamanho sem incluir secrets.
- [ ] Atualizar contratos/README do frontend e rotas implementadas.

## 14. Integration

- [ ] Garantir composição Catalog por API pública e em lote.
- [ ] Garantir ausência de entity/repository/FK cross-module.
- [x] Integrar CurrentActor/AuditApi/CorrelationContext via shared.
- [ ] Integrar storage local/AWS sem tornar bucket público.
- [ ] Integrar tela administrativa à navbar lateral reutilizável.
- [ ] Integrar Home desktop/mobile ao contrato único.
- [ ] Confirmar que categoria/produto desativado desaparece sem editar conteúdo manualmente.
- [ ] Confirmar que falha editorial nunca altera catálogo, estoque ou pedido.

## 15. Definition of Done

- [ ] Proprietária cria, edita, pré-visualiza, publica e arquiva Hero e Musa Fit.
- [ ] Proprietária ordena/oculta seções e seleciona categorias em destaque.
- [ ] Home pública retorna somente conteúdo efetivamente publicado.
- [ ] Desktop e mobile usam o mesmo contrato com imagens responsivas.
- [x] Lançamentos seguem 7/30/90/latest no backend Catalog.
- [ ] Categorias públicas possuem imagem gerenciada no Catálogo.
- [ ] Preço, disponibilidade e dados comerciais não são duplicados.
- [ ] CTA não permite URL insegura/open redirect.
- [ ] Upload é validado e objetos privados não são enumeráveis.
- [ ] Concorrência, cache, ETag e invalidação pós-commit estão testados.
- [x] Permissions, CSRF e AuditLog estão aplicados no backend.
- [ ] Nenhum repository/entity/FK cross-module foi introduzido.
- [ ] Migrations/Testcontainers/LocalStack/Modulith/testes frontend passam.
- [ ] Home Desktop e Mobile 390px correspondem às telas Stitch aprovadas.
- [ ] Documentação arquitetural global e contratos estão atualizados.
