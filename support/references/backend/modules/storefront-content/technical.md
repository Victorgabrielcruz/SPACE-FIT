# Storefront Content Module — Technical Documentation

> **Classificação documental:** SUPPORT / REFERENCE / NEEDS REVIEW. Este arquivo é útil para compreender o desenho anterior, mas não substitui código/migrations/testes como evidência do implementado nem requisitos/ADRs como baseline-alvo.

## 1. Objetivo

O módulo `storefront-content` é a fonte de verdade para a composição editorial da Home pública da SPACE FIT. Ele permite que a proprietária configure, pré-visualize e publique Hero, Musa Fit, categorias em destaque e a ordem/visibilidade das seções sem alterar código ou duplicar dados comerciais do Catálogo.

O módulo entrega uma projeção pública única para desktop e mobile. Produtos, variantes, preços, disponibilidade, lançamentos, categorias e imagens de categoria continuam pertencendo ao módulo `catalog` e são consultados através de uma API Java pública pequena.

## 2. Escopo e não escopo

### Incluído

- configuração das seções da Home, ordem, título e visibilidade;
- Hero editorial com conteúdo responsivo, CTA e janela de publicação;
- Musa Fit com imagem responsiva, texto, CTA e ordenação;
- seleção e ordenação de categorias em destaque por referência externa;
- mídia editorial própria armazenada em bucket S3 privado ou API compatível no ambiente local;
- rascunho, publicação, agendamento, arquivamento e preview administrativo;
- composição da resposta pública da Home com projeções atuais do Catálogo;
- cache HTTP, ETag e invalidação após publicação;
- versionamento otimista e auditoria das alterações administrativas.

### Não incluído

- Product, ProductVariant, preço, estoque ou regra de disponibilidade;
- algoritmo de lançamentos por data, que pertence ao Catálogo;
- imagem de Category, que pertence ao aggregate Category;
- páginas de produto, categoria, carrinho, checkout ou pedido;
- newsletter, favoritos, campanhas de e-mail ou comunicação com clientes;
- CMS genérico, editor de HTML livre, blog ou construtor arbitrário de páginas;
- upload de vídeo, transformação avançada, geração automática de imagem ou CDN no MVP;
- recomendação personalizada por cliente;
- tracking/analytics de clique ou impressão;
- dependência direta de repositories, entities ou tabelas de `catalog`.

## 3. Arquitetura

O nome documental e de API usa `storefront-content`; o package Java usa `storefrontcontent` porque hífen não é válido em identificadores.

```text
com.spacefit.storefrontcontent
├── StorefrontContentQueryApi
├── domain
│   ├── home
│   ├── hero
│   ├── musafit
│   ├── categoryspotlight
│   └── media
├── application
│   ├── command
│   ├── query
│   ├── preview
│   └── port
├── infrastructure
│   ├── persistence
│   ├── storage
│   └── cache
└── api
    ├── publicstorefront
    └── admin
```

Dependências síncronas permitidas:

- `catalog`, somente através de `CatalogStorefrontApi` ou named interface equivalente;
- `shared`, para Clock, CurrentActor, AuditApi, correlation e erros técnicos;
- nenhum outro módulo de negócio no MVP.

`storefront-content` não acessa `ProductRepository`, `CategoryRepository`, entities JPA ou schema `catalog`. IDs de produto/categoria são referências externas sem FK cross-module.

## 4. HomePageConfiguration

Aggregate responsável pela estrutura publicada da Home.

| Atributo | Tipo | Obrigatório | Regra |
|---|---|:---:|---|
| `id` | UUID | sim | singleton lógico do storefront atual |
| `version` | long | sim | optimistic lock |
| `createdAt` | Instant | sim | UTC |
| `updatedAt` | Instant | sim | UTC |
| `updatedBy` | UUID | sim | CurrentActor, nunca request |

### HomeSection

| Atributo | Tipo | Obrigatório | Regra |
|---|---|:---:|---|
| `id` | UUID | sim | PK |
| `homePageId` | UUID | sim | FK interna |
| `type` | HomeSectionType | sim | única por Home |
| `title` | String | não | até 120; pode usar padrão por tipo |
| `enabled` | boolean | sim | seção pública somente quando true |
| `position` | int | sim | `>=0`, única por Home |

Tipos do MVP:

- `HERO`;
- `FEATURED_CATEGORIES`;
- `NEW_ARRIVALS`;
- `MUSA_FIT`.

Regras:

- os tipos são fechados no backend; o request não cria componentes arbitrários;
- reordenação recebe o conjunto completo de seções e ocorre em uma transação;
- posições são normalizadas de zero a `n-1`;
- tipos obrigatórios podem ser desabilitados, mas não removidos fisicamente;
- o título de `NEW_ARRIVALS` pode ser substituído pelo título calculado pelo Catálogo quando o fallback temporal for usado;
- alterações salvas ficam disponíveis no preview, mas somente conteúdo publicado aparece no endpoint público.

## 5. HeroBanner

| Atributo | Tipo | Obrigatório | Regra |
|---|---|:---:|---|
| `id` | UUID | sim | PK |
| `internalName` | String | sim | identificação administrativa, até 120 |
| `eyebrow` | String | não | texto curto, até 60 |
| `title` | String | sim | até 160 |
| `description` | String | não | até 500 |
| `desktopMediaId` | UUID | sim | FK interna para StorefrontMedia |
| `mobileMediaId` | UUID | não | fallback para desktop quando ausente |
| `imageAlt` | String | não | obrigatório quando imagem não é decorativa, até 180 |
| `decorativeImage` | boolean | sim | quando true, `imageAlt` deve ser vazio |
| `focalPointX` | int | sim | percentual `0..100`, padrão 50 |
| `focalPointY` | int | sim | percentual `0..100`, padrão 50 |
| `linkType` | ContentLinkType | sim | NONE/PRODUCT/CATEGORY/INTERNAL_PATH |
| `linkTargetId` | UUID | não | obrigatório para PRODUCT/CATEGORY |
| `internalPath` | String | não | somente path relativo allowlisted |
| `ctaLabel` | String | não | obrigatório quando linkType != NONE, até 40 |
| `status` | PublicationStatus | sim | DRAFT/PUBLISHED/ARCHIVED |
| `publishedFrom` | Instant | não | início inclusivo |
| `publishedUntil` | Instant | não | fim exclusivo |
| `priority` | int | sim | desempate de publicação, maior vence |
| `version` | long | sim | optimistic lock |
| `createdAt`, `updatedAt` | Instant | sim | UTC |
| `createdBy`, `updatedBy` | UUID | sim | actor autenticado |

Um Hero está efetivamente publicado quando:

```text
status == PUBLISHED
AND (publishedFrom IS NULL OR publishedFrom <= now)
AND (publishedUntil IS NULL OR now < publishedUntil)
```

O endpoint público retorna no máximo um Hero. Se houver janelas sobrepostas, vence `priority DESC`, depois `publishedFrom DESC NULLS LAST`, `updatedAt DESC` e `id ASC`. O painel deve alertar sobre sobreposição, mas a leitura pública permanece determinística.

Publicar valida a referência de PRODUCT/CATEGORY pela API pública do Catálogo. Se a referência for desativada depois, o Hero continua visível sem CTA até nova publicação, sem expor item inativo.

## 6. MusaFitFeature

| Atributo | Tipo | Obrigatório | Regra |
|---|---|:---:|---|
| `id` | UUID | sim | PK |
| `internalName` | String | sim | identificação administrativa |
| `name` | String | sim | nome exibido, até 120 |
| `subtitle` | String | não | até 160 |
| `quote` | String | não | até 600 |
| `desktopMediaId` | UUID | sim | FK interna |
| `mobileMediaId` | UUID | não | fallback para desktop |
| `imageAlt` | String | não | mesma regra de acessibilidade do Hero |
| `decorativeImage` | boolean | sim | explícito |
| `focalPointX`, `focalPointY` | int | sim | `0..100` |
| `linkType` | ContentLinkType | sim | NONE/PRODUCT/CATEGORY/INTERNAL_PATH |
| `linkTargetId` | UUID | não | conforme linkType |
| `internalPath` | String | não | path relativo validado |
| `ctaLabel` | String | não | obrigatório quando há link |
| `position` | int | sim | ordem administrativa |
| `status` | PublicationStatus | sim | DRAFT/PUBLISHED/ARCHIVED |
| `publishedFrom`, `publishedUntil` | Instant | não | janela UTC |
| `version` | long | sim | optimistic lock |
| `createdAt`, `updatedAt` | Instant | sim | UTC |
| `createdBy`, `updatedBy` | UUID | sim | actor autenticado |

Regras:

- a Home retorna somente Musas efetivamente publicadas;
- a ordem é `position ASC`, `id ASC`;
- `position` é única entre registros não arquivados;
- reordenação usa estratégia de duas fases para evitar colisão de unique intermediária;
- arquivar remove da Home sem delete físico;
- o limite público padrão é configurado no backend e nunca aceita tamanho ilimitado do cliente.

## 7. FeaturedCategorySlot

`storefront-content` escolhe quais categorias aparecem na Home, mas não copia nome, descrição, path ou imagem da categoria.

| Atributo | Tipo | Obrigatório | Regra |
|---|---|:---:|---|
| `id` | UUID | sim | PK |
| `homePageId` | UUID | sim | FK interna |
| `categoryId` | UUID | sim | referência externa, sem FK cross-schema |
| `position` | int | sim | única por Home |
| `createdAt`, `updatedAt` | Instant | sim | UTC |

Regras:

- a seleção administrativa aceita no máximo 12 categorias; o limite é aplicado no servidor;

- `categoryId` não se repete na Home;
- inclusão valida que a categoria existe e está ativa;
- na leitura pública, categorias removidas/inativas são omitidas;
- imagem, nome e `publicPath` são hidratados pelo Catálogo;
- reordenação recebe o conjunto completo e é transacional;
- ausência de categorias válidas não impede Hero, Musa Fit ou lançamentos de serem retornados.

## 8. StorefrontMedia

Entidade de mídia editorial do próprio módulo.

| Atributo | Tipo | Regra |
|---|---|---|
| `id` | UUID | PK |
| `storageId` | String | chave opaca única, nunca path fornecido pelo usuário |
| `originalFileName` | String | sanitizado, somente admin |
| `contentType` | String | JPEG/PNG no MVP |
| `sizeBytes` | long | positivo e limitado por configuração |
| `width`, `height` | int | positivos, extraídos do conteúdo |
| `sha256` | String | integridade/deduplicação opcional |
| `createdAt` | Instant | UTC |
| `createdBy` | UUID | CurrentActor |

Regras de storage:

- validar assinatura real do arquivo, não apenas extensão/content-type;
- armazenar objeto em bucket privado sob prefixo exclusivo do módulo;
- local usa a mesma porta `StorefrontMediaStorage` com adapter S3 compatível/LocalStack;
- nenhuma credencial, bucket interno ou storageId bruto é exposto em logs;
- mídia referenciada não pode ser removida;
- falha entre upload e persistência deve ter compensação/limpeza segura;
- leitura pública é mediada por endpoint controlado ou CDN configurada, nunca por bucket público;
- `imageAlt` pertence ao local de uso, não ao arquivo, pois a mesma mídia pode ter significados diferentes.

Configuração de runtime (sem valores secretos em documentação):

| Variável | Default local | Uso |
|---|---|---|
| `SPACEFIT_STOREFRONT_MEDIA_S3_REGION` | `us-east-1` | região do bucket/API compatível |
| `SPACEFIT_STOREFRONT_MEDIA_S3_BUCKET` | `spacefit-local-storefront-media` | bucket privado exclusivo |
| `SPACEFIT_STOREFRONT_MEDIA_S3_ENDPOINT` | `http://localhost:4566` | endpoint LocalStack; vazio no profile AWS |
| `SPACEFIT_STOREFRONT_MEDIA_MAXIMUM_SIZE` | `8MB` | limite server-side do objeto |
| `SPACEFIT_STOREFRONT_MEDIA_MAXIMUM_WIDTH` | `4096` | largura máxima decodificada |
| `SPACEFIT_STOREFRONT_MEDIA_MAXIMUM_HEIGHT` | `4096` | altura máxima decodificada |
| `SPACEFIT_STOREFRONT_HOME_CACHE_TTL` | `60s` | TTL da projeção pública da Home |

O adapter usa sempre o prefixo interno `storefront-content/`, gera a object key no servidor e usa a cadeia padrão de credenciais da AWS no profile `aws`. Access key e secret key existem apenas como valores locais do LocalStack e não devem ser configurados no profile AWS.

## 9. ContentLink

`ContentLinkType`:

- `NONE`: sem CTA, sem destino;
- `PRODUCT`: `linkTargetId` de Product ativo;
- `CATEGORY`: `linkTargetId` de Category ativa;
- `INTERNAL_PATH`: `internalPath` relativo iniciado por `/` e allowlisted.

URLs absolutas, `javascript:`, `data:`, esquemas customizados e open redirect são proibidos no MVP. O backend gera o href público a partir do tipo estruturado. Um request nunca envia um `href` confiável pronto.

## 10. Lançamentos

A seleção de lançamentos é responsabilidade do Catálogo, pois depende de Product ativo, data de criação, variantes vendáveis, preço e disponibilidade atuais.

Política implementada no Catálogo por `CatalogStorefrontApi.getNewArrivals(limit, referenceTime)`:

1. buscar produtos ativos e publicáveis criados nos últimos 7 dias corridos;
2. se o resultado for vazio, buscar nos últimos 30 dias;
3. se continuar vazio, ampliar para 90 dias;
4. por último, buscar os produtos ativos mais recentes sem limite inferior de data;
5. ordenar por `createdAt DESC`, depois `id ASC`;
6. nunca retornar produto sem variante ativa/vendável;
7. aplicar `limit` server-side dentro do intervalo seguro configurado.

O fallback ocorre somente quando a faixa atual não possui nenhum item. Não se amplia a faixa apenas para completar a quantidade máxima.

Retorno mínimo:

```text
NewArrivalsView
├── title: "Lançamentos da Semana" | "Últimos Lançamentos"
├── selectionWindow: LAST_7_DAYS | LAST_30_DAYS | LAST_90_DAYS | LATEST
└── products[]: projeções públicas atuais
```

`storefront-content` apenas inclui essa projeção na Home. Não persiste cópia dos produtos e não reproduz o algoritmo no frontend.
Enquanto a composição da Home ainda não existe, o storefront pode consumir
`GET /api/v1/products/new-arrivals?limit=8`; o título e a janela continuam calculados exclusivamente pelo Catálogo.

## 11. Relacionamentos

```text
HomePageConfiguration 1 ---- 1..* HomeSection
HomePageConfiguration 1 ---- 0..* FeaturedCategorySlot
HeroBanner * ---- 1 StorefrontMedia : desktop
HeroBanner * ---- 0..1 StorefrontMedia : mobile
MusaFitFeature * ---- 1 StorefrontMedia : desktop
MusaFitFeature * ---- 0..1 StorefrontMedia : mobile
FeaturedCategorySlot * ---- 1 CategoryId : referência externa
HeroBanner/MusaFitFeature * ---- 0..1 ProductId|CategoryId : referência externa
StorefrontHomeQuery ..> CatalogStorefrontApi
```

Não existem FKs de `storefront_content` para `catalog`.

## 12. UML

```plantuml
@startuml
title Storefront Content Module

class HomePageConfiguration <<Aggregate>> {
  id: UUID
  version: long
  createdAt: Instant
  updatedAt: Instant
  updatedBy: UUID
}

class HomeSection {
  id: UUID
  type: HomeSectionType
  title: String?
  enabled: boolean
  position: int
}

class HeroBanner <<Aggregate>> {
  id: UUID
  internalName: String
  title: String
  status: PublicationStatus
  publishedFrom: Instant?
  publishedUntil: Instant?
  priority: int
  version: long
}

class MusaFitFeature <<Aggregate>> {
  id: UUID
  name: String
  quote: String?
  position: int
  status: PublicationStatus
  publishedFrom: Instant?
  publishedUntil: Instant?
  version: long
}

class FeaturedCategorySlot {
  id: UUID
  categoryId: UUID
  position: int
}

class StorefrontMedia {
  id: UUID
  storageId: String
  contentType: String
  sizeBytes: long
  width: int
  height: int
  sha256: String?
}

HomePageConfiguration "1" *-- "1..*" HomeSection
HomePageConfiguration "1" *-- "0..*" FeaturedCategorySlot
HeroBanner --> StorefrontMedia : desktop/mobile
MusaFitFeature --> StorefrontMedia : desktop/mobile
FeaturedCategorySlot ..> Category : external ID
HeroBanner ..> Product : optional external ID
HeroBanner ..> Category : optional external ID
MusaFitFeature ..> Product : optional external ID
MusaFitFeature ..> Category : optional external ID
@enduml
```

## 13. Casos de uso

### Home

- `GetPublicStorefrontHome`;
- `GetStorefrontHomePreview`;
- `GetHomeConfiguration`;
- `UpdateHomeSections`;
- `SetFeaturedCategories`.

### Hero

- `CreateHeroDraft`;
- `UpdateHeroDraft`;
- `ListHeroesAdmin`;
- `GetHeroAdmin`;
- `PublishHero`;
- `ArchiveHero`.

### Musa Fit

- `CreateMusaFitDraft`;
- `UpdateMusaFitDraft`;
- `ListMusaFitAdmin`;
- `GetMusaFitAdmin`;
- `ReorderMusaFit`;
- `PublishMusaFit`;
- `ArchiveMusaFit`.

### Media

- `UploadStorefrontMedia`;
- `GetStorefrontMediaContent`;
- `ListStorefrontMediaAdmin`;
- `RemoveUnusedStorefrontMedia`.

## 14. API pública interna

### Dependência consumida: `CatalogStorefrontApi`

Contrato público fornecido pelo Catálogo:

- `getNewArrivals(limit, referenceTime)`, retornando `NewArrivalsView` e `NewArrivalsSelectionWindow`;
- `getPublicProductsByIds(ids)` para validar/hidratar links;
- `getPublicCategoriesByIds(ids)` para categorias em destaque e links;
- sempre retorna projeções imutáveis, sem entities, custo ou estoque interno.

Consultas em lote evitam N+1. O Catálogo filtra inativos e calcula preço/disponibilidade.

### API fornecida: `StorefrontContentQueryApi`

Opcional no MVP. Pode expor `getPublishedHome(now)` se outro consumidor real precisar da projeção dentro da aplicação. O storefront web usa REST; não criar interface Java sem consumidor.

## 15. REST API

### Público

| Método/URL | Objetivo | Cache |
|---|---|---|
| `GET /api/v1/storefront/home` | composição publicada atual | ETag + cache público curto |
| `GET /api/v1/storefront-content/media/{mediaId}/content` | conteúdo de mídia autorizada/publicada | ETag imutável pelo conteúdo |

O endpoint da Home é `permitAll`, não aceita data arbitrária de preview e nunca retorna rascunho, internalName, actor, storageId, version ou referência inativa.

### Admin Home

| Método/URL | Permission | Objetivo |
|---|---|---|
| `GET /api/v1/admin/storefront-content/home` | STOREFRONT_CONTENT_READ | configuração completa |
| `PUT /api/v1/admin/storefront-content/home/sections` | STOREFRONT_CONTENT_MANAGE | títulos, visibilidade e ordem |
| `PUT /api/v1/admin/storefront-content/home/featured-categories` | STOREFRONT_CONTENT_MANAGE | seleção e ordem |
| `GET /api/v1/admin/storefront-content/home/preview?at=...` | STOREFRONT_CONTENT_READ | preview administrativo |

`at` é opcional, limitado a uma janela segura e nunca disponível no endpoint público.

### Admin Hero

| Método/URL | Permission |
|---|---|
| `GET /api/v1/admin/storefront-content/heroes` e `/{id}` | STOREFRONT_CONTENT_READ |
| `POST /api/v1/admin/storefront-content/heroes` | STOREFRONT_CONTENT_MANAGE |
| `PUT /api/v1/admin/storefront-content/heroes/{id}` | STOREFRONT_CONTENT_MANAGE |
| `PATCH /api/v1/admin/storefront-content/heroes/{id}/publish` | STOREFRONT_CONTENT_PUBLISH |
| `PATCH /api/v1/admin/storefront-content/heroes/{id}/archive` | STOREFRONT_CONTENT_PUBLISH |

### Admin Musa Fit

| Método/URL | Permission |
|---|---|
| `GET /api/v1/admin/storefront-content/musas` e `/{id}` | STOREFRONT_CONTENT_READ |
| `POST /api/v1/admin/storefront-content/musas` | STOREFRONT_CONTENT_MANAGE |
| `PUT /api/v1/admin/storefront-content/musas/{id}` | STOREFRONT_CONTENT_MANAGE |
| `PUT /api/v1/admin/storefront-content/musas/order` | STOREFRONT_CONTENT_MANAGE |
| `PATCH /api/v1/admin/storefront-content/musas/{id}/publish` | STOREFRONT_CONTENT_PUBLISH |
| `PATCH /api/v1/admin/storefront-content/musas/{id}/archive` | STOREFRONT_CONTENT_PUBLISH |

### Admin Media

| Método/URL | Permission |
|---|---|
| `GET /api/v1/admin/storefront-content/media` | STOREFRONT_CONTENT_READ |
| `GET /api/v1/admin/storefront-content/media/{id}/content` | STOREFRONT_CONTENT_READ |
| `POST /api/v1/admin/storefront-content/media/upload` | STOREFRONT_MEDIA_MANAGE |
| `DELETE /api/v1/admin/storefront-content/media/{id}` | STOREFRONT_MEDIA_MANAGE |

Não há delete físico de Hero/Musa publicados. Draft sem histórico público pode ser removido futuramente, mas no MVP é arquivado.

## 16. DTOs

### Público

- `StorefrontHomeResponse`: generatedAt, sections, hero?, featuredCategories[], newArrivals, musaFit[];
- `HomeSectionResponse`: type, title, position, payload tipado;
- `HeroResponse`: eyebrow, title, description, desktopImage, mobileImage, imageAlt, focalPoint, cta?;
- `MusaFitResponse`: name, subtitle, quote, images, imageAlt, focalPoint, cta?;
- `FeaturedCategoryResponse`: projeção pública do Catálogo;
- `NewArrivalsResponse`: title, selectionWindow, products[].

### Admin

- `HomeConfigurationAdminResponse` com version;
- `CreateHeroRequest`, `UpdateHeroRequest`, `PublicationRequest`;
- `CreateMusaFitRequest`, `UpdateMusaFitRequest`, `ReorderMusaFitRequest`;
- `UpdateHomeSectionsRequest`, `SetFeaturedCategoriesRequest`;
- `StorefrontMediaAdminResponse`.

Requests mutáveis recebem `expectedVersion` ou usam `If-Match`. Actor, status efetivo, href final, timestamps e IDs de auditoria nunca são controlados pelo cliente.

## 17. Repositories, transações e concorrência

- um repository interno por aggregate;
- queries públicas usam projections e batch fetch;
- Hero/Musa/Home usam optimistic lock;
- publicação revalida mídia, CTA e janela dentro da transação;
- reorder bloqueia o conjunto e usa posições temporárias antes das definitivas;
- featured categories são substituídas/reordenadas atomicamente;
- upload e persistência usam compensação para evitar objeto órfão;
- cache público é invalidado somente depois do commit;
- Clock injetável define conteúdo efetivamente publicado;
- nenhuma chamada de rede é feita mantendo lock de banco;
- falha na hidratação de uma referência do Catálogo omite somente o item inválido e registra métrica, sem expor rascunho ou derrubar conteúdo independente.

## 18. Segurança e auditoria

- leitura pública retorna somente conteúdo efetivamente publicado;
- admin usa permission por método, não apenas role OWNER;
- permissões: `STOREFRONT_CONTENT_READ`, `STOREFRONT_CONTENT_MANAGE`, `STOREFRONT_CONTENT_PUBLISH`, `STOREFRONT_MEDIA_MANAGE`;
- OWNER recebe todas no MVP; EMPLOYEE/MANAGER permanecem decisão futura;
- comandos críticos repetem a autorização no application service;
- mutações autenticadas exigem CSRF;
- publish/archive, mudança estrutural, categorias em destaque e remoção de mídia geram AuditLog;
- CurrentActor fornece actorId; request não aceita createdBy/updatedBy;
- textos são plain text; não aceitar HTML/JavaScript;
- ContentLink estruturado impede open redirect;
- media valida assinatura, tamanho, dimensões e chave gerada pelo servidor;
- responses públicas não retornam internalName, storageId, version ou dados de auditoria;
- endpoints administrativos não registram conteúdo binário ou body completo em logs;
- preview usa `Cache-Control: no-store` e nunca é acessível anonimamente.

## 19. Cache, disponibilidade e observabilidade

- `GET /storefront/home` calcula ETag a partir da versão publicada e das versões/projeções retornadas pelo Catálogo;
- `Cache-Control` público deve ser curto no MVP, por exemplo `max-age=60, stale-while-revalidate=300`;
- publish/archive/reorder invalida a chave da Home após commit;
- mídia usa ETag por hash e cache longo, pois o conteúdo de um mediaId é imutável;
- preview e endpoints admin usam `no-store`;
- medir latência da composição, cache hit/miss, referências inválidas e falha de storage;
- não incluir textos editoriais completos ou nomes internos em tags de métrica/log;
- indisponibilidade do Catálogo não deve transformar rascunho em conteúdo público. O comportamento degradado pode retornar conteúdo editorial independente e listas comerciais vazias, acompanhado de correlação e métrica; não usar dados comerciais indefinidamente obsoletos sem política explícita.

## 20. Eventos

Nenhum evento externo é necessário no MVP.

- cache local é invalidado por reação interna pós-commit do próprio módulo;
- não publicar `ContentUpdated` sem consumidor real;
- não consumir eventos de Product/Category apenas para manter uma cópia local;
- se CDN, busca ou analytics precisarem reagir no futuro, criar eventos versionados `StorefrontContentPublished`/`StorefrontContentArchived` com snapshot mínimo e atualizar EVENTS.md.

## 21. Exceptions

- `HomeConfigurationNotFoundException` → 404 administrativa;
- `HeroNotFoundException` → 404;
- `MusaFitNotFoundException` → 404;
- `StorefrontMediaNotFoundException` → 404;
- `StorefrontMediaInUseException` → 409;
- `ContentVersionConflictException` → 409;
- `InvalidPublicationWindowException` → 400;
- `InvalidContentLinkException` → 400;
- `InactiveCatalogReferenceException` → 409 ao publicar/configurar;
- `InvalidSectionOrderException` → 400;
- `DuplicateFeaturedCategoryException` → 409;
- `InvalidMediaContentException` → 400/413 conforme causa;
- `OverlappingHeroWarning` não bloqueia publicação no MVP, mas aparece no response administrativo/preview.

Exceptions de infraestrutura não expõem bucket, object key, SQL ou detalhes do provider.

## 22. Banco e migrations

Schema proprietário: `storefront_content`.

Tabelas:

| Tabela | Colunas principais | Constraints/índices essenciais |
|---|---|---|
| `home_page_configuration` | id, version, created_at, updated_at, updated_by | PK; singleton lógico |
| `home_section` | id, home_page_id, type, title, enabled, position | FK interna; unique home/type; unique home/position; checks |
| `storefront_media` | id, storage_id, original_file_name, content_type, size_bytes, width, height, sha256, created_at, created_by | unique storage_id; checks de tamanho/dimensões; índice sha256 |
| `hero_banner` | conteúdo, media IDs, link, status, janela, priority, version, audit | FKs internas de media; checks status/janela/link/focal point; índices publicação |
| `musa_fit_feature` | conteúdo, media IDs, link, position, status, janela, version, audit | FKs internas; unique position não arquivada; índices publicação |
| `featured_category_slot` | id, home_page_id, category_id, position, timestamps | FK home; unique home/category; unique home/position; sem FK Catalog |

Requisitos:

- adicionar localização Flyway `db/migration/storefront-content` ou nome Java-safe equivalente;
- version global única e migration forward-only;
- `ddl-auto=validate`;
- constraints nomeadas;
- timestamps `TIMESTAMPTZ`;
- IDs externos sem FK cross-schema;
- migration pode criar a configuração estrutural inicial e os quatro tipos de seção, mas não insere conteúdo comercial demonstrativo;
- atualizar `docs/03-architecture/data-model.md` antes da conclusão.

## 23. Testes

### Domain/application

- estados DRAFT/PUBLISHED/ARCHIVED e transições válidas;
- janela inclusiva/exclusiva com Clock fixo;
- Hero determinístico com prioridades e janelas sobrepostas;
- CTA estruturado e rejeição de URLs inseguras;
- alt text/decorative/focal point;
- Musa Fit reorder e positions concorrentes;
- featured category unique/order/inactive;
- optimistic version conflict;
- mídia em uso não é removida.

### API/security

- público nunca retorna draft, archived, internalName, actor, storageId ou version;
- CUSTOMER e usuário sem permission recebem 403 no admin;
- OWNER com permission gerencia e publica;
- publish/reorder/archive geram AuditLog sem conteúdo binário;
- CSRF obrigatório nas mutações;
- preview exige autenticação, usa no-store e respeita `at` permitido;
- media content não permite enumeração de objetos não publicados/órfãos.

### Integration

- migrations PostgreSQL/Testcontainers e `ddl-auto=validate`;
- testes de repository, controller e Spring Modulith;
- módulo acessa somente `CatalogStorefrontApi`;
- composição usa batch e não produz N+1;
- produto/categoria desativado é omitido ou perde CTA;
- fallback de lançamentos 7/30/90/latest é testado no Catálogo;
- upload valida assinatura, tamanho e dimensões;
- LocalStack e adapter de storage usam o mesmo contrato;
- cache/ETag/304 e invalidação depois do commit;
- desktop usa mídia mobile quando presente e fallback desktop quando ausente.

## 24. Decisões e evoluções

- conteúdo editorial pertence a `storefront-content`; verdade comercial pertence a `catalog`;
- CategoryImage será adicionada ao Catálogo, não a este módulo;
- lançamentos são calculados pelo Catálogo e apenas compostos pela Home;
- Hero e Musa Fit usam o mesmo pipeline de mídia, publicação, CTA e auditoria;
- desktop e mobile recebem o mesmo conteúdo sem endpoints divergentes;
- não armazenar HTML livre no MVP;
- sobreposição de Hero tem vencedor determinístico e warning, sem constraint temporal complexa inicialmente;
- arquivamento preserva histórico; não há delete físico de conteúdo publicado;
- futuro: múltiplas vitrines, campanhas, experimentos A/B, locale, vídeo, CDN, analytics e preview por token, somente com requisito e revisão de segurança;
- antes de implementar, atualizar MODULES.md, DATABASE.md e SECURITY.md com ownership, schema, permissões e matriz de dependências definitivos.
