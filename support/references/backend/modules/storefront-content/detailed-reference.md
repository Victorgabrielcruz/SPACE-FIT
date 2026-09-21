# Módulo Storefront Content - Especificação Técnica Detalhada

> **Classificação documental:** SUPPORT / REFERENCE / DUPLICATED. Material didático complementar; não é fonte canônica independente.

> Documento didático e de referência para manutenção. O objetivo é permitir que
> uma pessoa nova no time entenda o módulo, navegue pelo código com segurança e
> consiga alterar uma funcionalidade sem violar suas fronteiras arquiteturais.
>
> Este documento complementa o [`technical.md`](./technical.md), que registra as
> decisões e requisitos de arquitetura de forma mais enxuta.

---

## Sumário

1. [Visão geral](#1-visão-geral)
2. [Limites e responsabilidades](#2-limites-e-responsabilidades)
3. [Onde o código vive](#3-onde-o-código-vive)
4. [Arquitetura e direção das dependências](#4-arquitetura-e-direção-das-dependências)
5. [Diagrama de classes](#5-diagrama-de-classes)
6. [Modelo de domínio](#6-modelo-de-domínio)
7. [Passeio pelos pacotes](#7-passeio-pelos-pacotes)
8. [Composição da home](#8-composição-da-home)
9. [Fluxos administrativos](#9-fluxos-administrativos)
10. [Mídia e armazenamento](#10-mídia-e-armazenamento)
11. [Cache, ETag e consistência](#11-cache-etag-e-consistência)
12. [Integração com outros módulos](#12-integração-com-outros-módulos)
13. [API REST](#13-api-rest)
14. [Segurança e auditoria](#14-segurança-e-auditoria)
15. [Persistência e banco de dados](#15-persistência-e-banco-de-dados)
16. [Erros e contratos de falha](#16-erros-e-contratos-de-falha)
17. [Configuração e observabilidade](#17-configuração-e-observabilidade)
18. [Testes](#18-testes)
19. [Guia prático de manutenção](#19-guia-prático-de-manutenção)
20. [Glossário](#20-glossário)

---

## 1. Visão geral

O SPACE-FIT é um monolito modular: existe um único processo Spring Boot e um
único artefato de implantação, porém o código é dividido em módulos de negócio
com fronteiras explícitas. `storefront-content` é o módulo editorial da vitrine.

Ele responde à pergunta: **como a página inicial da loja deve ser apresentada
agora?** Para isso, mantém a configuração estrutural da home, conteúdo de Hero,
destaques Musa Fit, categorias editoriais, mídias e janelas de publicação. No
momento da leitura, combina esses dados com informações comerciais públicas do
módulo `catalog`.

O resultado principal é uma projeção única da home, consumível por desktop e
mobile. O frontend não precisa repetir regras de publicação, disponibilidade,
ordenação ou fallback de lançamentos.

### 1.1 Funcionalidades entregues

- leitura pública da home com cache HTTP, ETag e resposta `304 Not Modified`;
- preview administrativo em um instante controlado;
- edição, ativação e reordenação das quatro seções da home;
- seleção ordenada de categorias em destaque;
- criação, edição, listagem, publicação e arquivamento de Hero;
- criação, edição, listagem, reordenação, publicação e arquivamento de Musa Fit;
- upload, consulta e remoção segura de imagens JPEG e PNG;
- validação de CTA para produto, categoria ou caminho interno permitido;
- remoção automática de referências quando produto ou categoria é excluído;
- invalidação de cache somente quando a mudança relevante é confirmada;
- auditoria de operações administrativas e métricas operacionais.

## 2. Limites e responsabilidades

### 2.1 O que pertence ao módulo

| Responsabilidade | Motivo |
|---|---|
| Ordem e visibilidade das seções | É uma decisão editorial da home. |
| Texto, imagem e CTA de Hero e Musa Fit | São conteúdo editorial da vitrine. |
| Estado e janela de publicação | Determinam quando o conteúdo pode ser exibido. |
| Metadados e objeto privado de mídia | A mídia é criada e usada pelo conteúdo editorial. |
| Categorias escolhidas para destaque | A escolha é editorial, embora a categoria pertença ao catálogo. |
| Cache da projeção final | O módulo conhece quando sua composição deixa de ser válida. |

### 2.2 O que não pertence ao módulo

- nome, preço, variante, estoque, disponibilidade e imagem comercial de produto;
- nome, hierarquia, rota pública e imagem oficial de categoria;
- regra que seleciona lançamentos nas faixas 7, 30 e 90 dias;
- autenticação, sessão, papéis e implementação do log de auditoria;
- carrinho, pedido, pagamento ou dados do cliente;
- HTML livre, JavaScript, URL externa, CMS genérico ou construtor arbitrário de páginas.

Essas exclusões são importantes. `storefront-content` armazena apenas os UUIDs
de produto e categoria. No momento da leitura ou publicação, consulta a API
pública do catálogo. Assim não cria uma segunda fonte de verdade comercial.

## 3. Onde o código vive

```text
code/back/spacefit/src/main/java/com/spacefit/storefrontcontent/
├── api/                    controllers e DTOs HTTP
│   ├── admin/              operações autenticadas de administração
│   └── common/             contrato e tradução de erros
├── application/            casos de uso e coordenação transacional
│   ├── command/            comandos imutáveis de entrada
│   ├── event/              evento interno de mudança da home
│   ├── model/              projeções de saída da aplicação
│   └── port/               interfaces implementadas pela infraestrutura
├── domain/                 regras de negócio puras
│   ├── categoryspotlight/  categorias editoriais em destaque
│   ├── hero/               agregado e seleção determinística de Hero
│   ├── home/               configuração e seções da home
│   ├── media/              metadados e proteção de mídia
│   └── musafit/            agregado e ordenação Musa Fit
└── infrastructure/         adapters Spring, JPA, S3, cache e métricas
    ├── cache/
    ├── config/
    ├── event/
    ├── integration/
    ├── observability/
    ├── persistence/
    ├── storage/
    └── transaction/

code/back/spacefit/src/test/java/com/spacefit/storefrontcontent/
code/back/spacefit/src/main/resources/db/migration/storefront-content/
support/references/backend/modules/storefront-content/
```

## 4. Arquitetura e direção das dependências

O desenho segue arquitetura hexagonal, também chamada de ports and adapters.
A regra prática é: **o domínio não conhece Spring, HTTP, JPA, S3 nem outros
módulos**.

```mermaid
flowchart TB
    Client[Frontend público ou admin] --> API[api: controllers e DTOs]
    API --> APP[application: casos de uso]
    APP --> DOMAIN[domain: regras puras]
    APP --> PORTS[application.port: contratos]
    INFRA[infrastructure: adapters] -. implementa .-> PORTS
    INFRA --> DB[(PostgreSQL / schema storefront_content)]
    INFRA --> S3[(Bucket S3 privado)]
    APP --> CATALOG[CatalogStorefrontApi]
    INFRA --> SHARED[CurrentActor / AuditApi / CorrelationContext]
```

### 4.1 Como ler essa arquitetura

1. O controller recebe HTTP e converte DTO em comando.
2. O serviço de aplicação abre a transação e coordena o caso de uso.
3. O agregado de domínio valida e altera o próprio estado.
4. O serviço usa uma porta para salvar, publicar evento, ler contexto ou acessar mídia.
5. Um adapter de infraestrutura implementa a porta usando Spring, JPA ou S3.
6. O controller converte a projeção retornada em resposta HTTP.

Uma classe de domínio nunca deve importar `org.springframework`, `jakarta.persistence`
ou SDK AWS. Um controller não deve consultar repository diretamente. Um adapter
JPA não deve ser retornado pela API.

## 5. Diagrama de classes

### 5.1 Domínio

```mermaid
classDiagram
    class HomePageConfiguration {
        -UUID id
        -long version
        -Instant createdAt
        -Instant updatedAt
        -UUID updatedBy
        -List~HomeSection~ sections
        +updateSection(sectionId, title, enabled, actorId, now)
        +reorderSections(orderedIds, actorId, now)
        +markChanged(actorId, now)
    }
    class HomeSection {
        -UUID id
        -UUID homePageId
        -HomeSectionType type
        -String title
        -boolean enabled
        -int position
        +update(title, enabled)
        +reorder(position)
    }
    class HomeSectionType {
        <<enumeration>>
        HERO
        FEATURED_CATEGORIES
        NEW_ARRIVALS
        MUSA_FIT
    }
    class FeaturedCategorySlot {
        -UUID categoryId
        -int position
        +validateSelection(homeId, slots)$
        +reorderAll(slots, orderedIds, now)$
    }
    class HeroBanner {
        -String internalName
        -String title
        -UUID desktopMediaId
        -UUID mobileMediaId
        -ContentLink link
        -PublicationStatus status
        -PublicationWindow publicationWindow
        -int priority
        -long version
        +update(...)
        +publish(from, until, actorId, now)
        +archive(actorId, now) boolean
        +effectivelyPublishedAt(instant) boolean
    }
    class MusaFitFeature {
        -String internalName
        -String name
        -UUID desktopMediaId
        -UUID mobileMediaId
        -ContentLink link
        -int position
        -PublicationStatus status
        -PublicationWindow publicationWindow
        -long version
        +update(...)
        +reorder(position, actorId, now)
        +publish(from, until, actorId, now)
        +archive(actorId, now) boolean
    }
    class StorefrontMedia {
        -UUID id
        -String storageId
        -String contentType
        -long sizeBytes
        -int width
        -int height
        -String sha256
        +requireRemovable(referenced)
    }
    class ContentLink {
        -ContentLinkType type
        -UUID targetId
        -String internalPath
        -String ctaLabel
    }
    class PublicationWindow {
        -Instant from
        -Instant until
        +includes(instant) boolean
    }
    class FocalPoint {
        -int x
        -int y
    }

    HomePageConfiguration "1" *-- "4" HomeSection
    HomeSection --> HomeSectionType
    HomePageConfiguration "1" o-- "0..12" FeaturedCategorySlot
    HeroBanner --> ContentLink
    HeroBanner --> PublicationWindow
    HeroBanner --> FocalPoint
    MusaFitFeature --> ContentLink
    MusaFitFeature --> PublicationWindow
    MusaFitFeature --> FocalPoint
    HeroBanner ..> StorefrontMedia : referencia UUID
    MusaFitFeature ..> StorefrontMedia : referencia UUID
```

### 5.2 Aplicação, portas e adapters

```mermaid
classDiagram
    class StorefrontHomeApplicationService
    class HeroApplicationService
    class MusaFitApplicationService
    class StorefrontMediaApplicationService
    class StorefrontProductRemovalService
    class CatalogStorefrontApi

    class HomePageConfigurationRepository { <<interface>> }
    class HeroBannerRepository { <<interface>> }
    class MusaFitFeatureRepository { <<interface>> }
    class FeaturedCategorySlotRepository { <<interface>> }
    class StorefrontMediaRepository { <<interface>> }
    class StorefrontMediaStorage { <<interface>> }
    class StorefrontHomeCache { <<interface>> }
    class StorefrontTechnicalContext { <<interface>> }
    class StorefrontContentEventPublisher { <<interface>> }
    class AfterCommitExecutor { <<interface>> }

    class HomePageConfigurationRepositoryAdapter
    class HeroBannerRepositoryAdapter
    class MusaFitFeatureRepositoryAdapter
    class FeaturedCategorySlotRepositoryAdapter
    class StorefrontMediaRepositoryAdapter
    class S3StorefrontMediaStorage
    class InMemoryStorefrontHomeCache
    class SpringStorefrontTechnicalContext
    class SpringStorefrontContentEventPublisher
    class SpringAfterCommitExecutor

    StorefrontHomeApplicationService --> HomePageConfigurationRepository
    StorefrontHomeApplicationService --> HeroBannerRepository
    StorefrontHomeApplicationService --> MusaFitFeatureRepository
    StorefrontHomeApplicationService --> FeaturedCategorySlotRepository
    StorefrontHomeApplicationService --> CatalogStorefrontApi
    StorefrontHomeApplicationService --> StorefrontHomeCache
    HeroApplicationService --> HeroBannerRepository
    HeroApplicationService --> StorefrontMediaRepository
    HeroApplicationService --> CatalogStorefrontApi
    MusaFitApplicationService --> MusaFitFeatureRepository
    MusaFitApplicationService --> StorefrontMediaRepository
    MusaFitApplicationService --> CatalogStorefrontApi
    StorefrontMediaApplicationService --> StorefrontMediaRepository
    StorefrontMediaApplicationService --> StorefrontMediaStorage
    StorefrontMediaApplicationService --> AfterCommitExecutor

    HomePageConfigurationRepository <|.. HomePageConfigurationRepositoryAdapter
    HeroBannerRepository <|.. HeroBannerRepositoryAdapter
    MusaFitFeatureRepository <|.. MusaFitFeatureRepositoryAdapter
    FeaturedCategorySlotRepository <|.. FeaturedCategorySlotRepositoryAdapter
    StorefrontMediaRepository <|.. StorefrontMediaRepositoryAdapter
    StorefrontMediaStorage <|.. S3StorefrontMediaStorage
    StorefrontHomeCache <|.. InMemoryStorefrontHomeCache
    StorefrontTechnicalContext <|.. SpringStorefrontTechnicalContext
    StorefrontContentEventPublisher <|.. SpringStorefrontContentEventPublisher
    AfterCommitExecutor <|.. SpringAfterCommitExecutor
```

## 6. Modelo de domínio

### 6.1 Configuração da home

`HomePageConfiguration` é o aggregate root estrutural. Existe exatamente uma
configuração lógica, identificada por `LOGICAL_KEY = CURRENT`. Ela contém
exatamente uma seção de cada tipo suportado e exige posições contíguas iniciando
em zero. Atualização e reordenação recebem ator e instante para manter auditoria
e impedir que `updatedAt` volte no tempo.

As quatro seções são:

| Tipo | Conteúdo gerado |
|---|---|
| `HERO` | Um único Hero vencedor, ou carga vazia. |
| `FEATURED_CATEGORIES` | Categorias públicas ordenadas pelos slots editoriais. |
| `NEW_ARRIVALS` | Projeção calculada pelo catálogo. |
| `MUSA_FIT` | Lista ordenada de destaques publicados. |

### 6.2 Hero

`HeroBanner` é um agregado versionado. Guarda nome interno, eyebrow, título,
descrição, mídias desktop/mobile, acessibilidade, ponto focal, CTA, prioridade,
status, janela e dados de auditoria.

Se mais de um Hero estiver efetivamente publicado, `HeroBannerSelector` escolhe
um vencedor de forma determinística:

1. maior prioridade;
2. início de publicação mais recente, com início nulo depois dos definidos;
3. atualização mais recente;
4. menor UUID, como desempate final estável.

### 6.3 Musa Fit

`MusaFitFeature` usa o mesmo ciclo de vida editorial do Hero, mas a saída pode
conter vários itens. Itens não arquivados precisam ter posições únicas. A leitura
pública filtra os efetivamente publicados, ordena por posição e UUID e aplica o
limite configurado no serviço.

### 6.4 Ciclo de publicação

```mermaid
stateDiagram-v2
    [*] --> DRAFT: create
    DRAFT --> DRAFT: update
    DRAFT --> PUBLISHED: publish
    PUBLISHED --> ARCHIVED: archive
    ARCHIVED --> ARCHIVED: archive idempotente
```

- somente `DRAFT` pode ser editado ou publicado;
- somente `PUBLISHED` pode passar para `ARCHIVED`;
- arquivar conteúdo já arquivado não altera o estado;
- conteúdo com histórico de publicação não pode ser apagado fisicamente;
- não há reativação implícita de arquivado;
- `expectedVersion` deve coincidir com a versão persistida.

### 6.5 Janela de publicação

`PublicationWindow` representa `[from, until)`: início inclusivo e fim exclusivo.
`null` significa ausência daquele limite. Quando ambos existem, `from` deve ser
estritamente anterior a `until`.

Um item é público somente quando:

```text
status == PUBLISHED
e (from == null ou instante >= from)
e (until == null ou instante < until)
```

### 6.6 CTA seguro

`ContentLink` admite quatro formas:

| Tipo | Campos permitidos | Resultado |
|---|---|---|
| `NONE` | nenhum alvo e nenhum label | sem CTA |
| `PRODUCT` | `targetId` e `ctaLabel` | rota pública do produto ativo |
| `CATEGORY` | `targetId` e `ctaLabel` | rota pública da categoria ativa |
| `INTERNAL_PATH` | caminho relativo allowlisted e `ctaLabel` | caminho interno validado |

Caminhos absolutos, `//`, barra invertida, `:`, `..`, aspas, tags e caracteres de
controle são rejeitados. A allowlist padrão contém `/`, `/products`,
`/categories`, `/cart`, `/favorites` e `/login`.

### 6.7 Imagem e acessibilidade

- mídia desktop é obrigatória para Hero e Musa Fit;
- mídia mobile é opcional e usa desktop como fallback;
- `FocalPoint` aceita coordenadas percentuais entre 0 e 100;
- imagem decorativa não pode ter texto alternativo;
- imagem não decorativa deve ter texto alternativo não vazio;
- textos passam por normalização NFC, trim, limite e bloqueio de conteúdo executável.

## 7. Passeio pelos pacotes

### 7.1 `domain`

| Classe | Papel |
|---|---|
| `HomePageConfiguration` | Aggregate root da estrutura da home. |
| `HomeSection` / `HomeSectionType` | Conteúdo, estado e posição das quatro seções. |
| `HeroBanner` / `HeroBannerSelector` | Ciclo editorial e escolha do Hero público. |
| `MusaFitFeature` | Ciclo editorial, posição e seleção de Musa Fit. |
| `FeaturedCategorySlot` | Referência externa e ordem de categoria em destaque. |
| `StorefrontMedia` | Metadados validados da mídia privada. |
| `ContentLink` / `ContentLinkType` | CTA estruturado e seguro. |
| `PublicationWindow` / `PublicationStatus` | Tempo e estado de publicação. |
| `FocalPoint` | Enquadramento percentual da imagem. |
| `TextValues` | Normalização e proteção de texto editorial. |
| Exceções de domínio | Tornam violações de regra explícitas e traduzíveis pela API. |

### 7.2 `application`

| Classe | Papel |
|---|---|
| `StorefrontHomeApplicationService` | Compõe home pública/preview e altera estrutura/destaques. |
| `HeroApplicationService` | CRUD editorial, publicação e arquivamento de Hero. |
| `MusaFitApplicationService` | CRUD editorial, reorder, publicação e arquivamento Musa Fit. |
| `StorefrontMediaApplicationService` | Upload, leitura, listagem e remoção de mídia. |
| `StorefrontProductRemovalService` | Limpa referências depois de exclusões no catálogo. |
| `StorefrontContentPermissions` | Centraliza expressões de segurança dos casos de uso. |
| `command/*` | Entradas imutáveis, sem dependência de HTTP. |
| `model/*` | Projeções administrativas e públicas. |
| `port/*` | Contratos de persistência, storage, cache, eventos e contexto técnico. |

### 7.3 `api`

| Classe | Papel |
|---|---|
| `StorefrontHomeController` | Home pública, cache HTTP e ETag. |
| `StorefrontMediaContentController` | Download público somente de mídia publicada. |
| `AdminStorefrontHomeController` | Configuração, destaques e preview. |
| `AdminHeroController` | Endpoints administrativos de Hero. |
| `AdminMusaFitController` | Endpoints administrativos Musa Fit. |
| `AdminStorefrontMediaController` | Biblioteca e upload de mídia. |
| `*Request` / `*Response` | Validação e forma estável do contrato HTTP. |
| `StorefrontContentExceptionHandler` | Mapeamento sanitizado de falhas para HTTP. |

### 7.4 `infrastructure`

| Grupo | Classes e responsabilidade |
|---|---|
| Persistência | Entities, mapper, repositories Spring Data e adapters das portas. |
| Storage | `S3StorefrontMediaStorage` e propriedades do bucket privado. |
| Cache | `InMemoryStorefrontHomeCache`, TTL e SHA-256 da representação. |
| Eventos | Publicador, invalidação pós-commit e consumidores do catálogo. |
| Integração | `SpringStorefrontTechnicalContext` para ator, correlação e auditoria. |
| Observabilidade | `StorefrontContentMetrics` sobre Micrometer. |
| Transação | `SpringAfterCommitExecutor` para efeitos externos seguros. |
| Configuração | `StorefrontContentInfrastructureConfiguration` monta os beans. |

## 8. Composição da home

### 8.1 Leitura pública

```mermaid
sequenceDiagram
    participant B as Browser
    participant C as StorefrontHomeController
    participant S as StorefrontHomeApplicationService
    participant K as StorefrontHomeCache
    participant R as Repositories
    participant G as CatalogStorefrontApi

    B->>C: GET /api/v1/storefront/home + If-None-Match
    C->>S: getPublicStorefrontHomeResource()
    S->>K: get()
    alt cache válido
        K-->>S: Entry(etag, home)
    else cache ausente ou expirado
        S->>R: configuração + Hero + Musas + slots
        S->>G: produtos/categorias em lote + lançamentos
        G-->>S: projeções públicas ativas
        S->>S: filtra, resolve CTA e monta seções
        S->>K: put(home)
        K-->>S: Entry(etag, home)
    end
    S-->>C: Entry
    alt ETag coincide
        C-->>B: 304 sem body
    else conteúdo mudou
        C-->>B: 200 + body + ETag
    end
```

O serviço carrega primeiro a configuração. Em seguida determina quais seções
habilitadas precisam de dados. IDs de produto e categoria são reunidos em sets,
e cada tipo é consultado em lote. Isso evita N+1.

Referências inativas ou ausentes não são inventadas: o CTA correspondente é
omitido e a métrica de referência inválida é incrementada. Uma falha localizada
do catálogo degrada somente a projeção dependente, mantendo a home renderizável.

### 8.2 Preview

O preview:

- exige `STOREFRONT_CONTENT_READ`;
- aceita `at`, limitado a 365 dias antes ou depois do horário atual;
- não usa o cache público;
- retorna `Cache-Control: no-store`;
- inclui candidatos ainda não arquivados;
- pode apresentar warnings, como sobreposição de Heroes;
- usa o mesmo formato visual da resposta pública.

## 9. Fluxos administrativos

### 9.1 Alterar seções

1. API valida `expectedVersion`, lista de seções e ordem completa.
2. Aplicação bloqueia a configuração `CURRENT` para escrita.
3. Versão esperada é comparada com a persistida.
4. Cada seção é atualizada pelo agregado.
5. A ordem precisa conter todos os IDs exatamente uma vez.
6. Persistência salva posições em duas fases para não colidir com o índice único.
7. Auditoria registra somente metadados mínimos, sem texto editorial completo.
8. Evento interno sinaliza mudança da home.
9. Listener invalida o cache após commit.

### 9.2 Definir categorias em destaque

1. O comando limita a seleção a 12 categorias e rejeita nulos/duplicatas.
2. O catálogo é consultado em lote.
3. A ordem informada precisa corresponder ao conjunto de categorias públicas
   disponível conforme a regra aplicada pelo serviço.
4. Novos `FeaturedCategorySlot` recebem UUID e posições contíguas.
5. O conjunto é validado e substituído atomicamente.
6. A configuração da home é marcada como alterada, auditada e o cache é invalidado.

### 9.3 Criar ou editar Hero e Musa Fit

1. Controller converte request validado em command.
2. Serviço exige a permissão de gerenciamento.
3. Mídia desktop e mídia mobile opcional precisam existir.
4. Criação produz `DRAFT`, versão zero e ator obtido do contexto técnico.
5. Edição bloqueia o agregado, compara versão e aceita somente `DRAFT`.
6. Domínio valida textos, acessibilidade, CTA, posição e timestamps.
7. Adapter salva e converte de volta para a projeção administrativa.

### 9.4 Publicar

1. Exige `STOREFRONT_CONTENT_PUBLISH`.
2. Busca com intenção de atualização e valida `expectedVersion`.
3. Revalida as mídias.
4. Se o CTA aponta para catálogo, revalida que o alvo está público.
5. Domínio valida a janela e muda `DRAFT` para `PUBLISHED`.
6. JPA incrementa a versão otimista no flush.
7. Auditoria registra a publicação.
8. Evento de mudança invalida o cache após commit.

### 9.5 Arquivar e reordenar Musa Fit

O arquivamento preserva histórico. A reordenação bloqueia todo o conjunto, exige
todos os itens não arquivados exatamente uma vez e persiste em duas fases. A
primeira fase usa posições temporárias; a segunda aplica posições finais. Isso
evita violar o índice único parcial durante a troca de posições.

## 10. Mídia e armazenamento

### 10.1 Upload

```mermaid
sequenceDiagram
    participant A as Admin API
    participant S as StorefrontMediaApplicationService
    participant O as S3StorefrontMediaStorage
    participant R as StorefrontMediaRepository

    A->>S: upload(nome, contentType, bytes)
    S->>O: store(mediaId, ...)
    O->>O: tamanho + assinatura + decode + dimensões + SHA-256
    O->>O: PUT bucket privado / storefront-content/{storageId}
    O-->>S: metadados calculados
    S->>R: save(StorefrontMedia)
    alt persistência falha
        S->>O: delete(storageId) compensatório
        S-->>A: erro original com cleanup suprimido, se houver
    else sucesso
        S-->>A: StorefrontMediaAdminView
    end
```

Regras atuais:

- limite padrão de 8 MiB;
- dimensões máximas padrão de 4096 por 4096;
- apenas JPEG e PNG;
- o MIME declarado precisa corresponder à assinatura mágica;
- a imagem precisa ser decodificável por `ImageIO`;
- SHA-256 é calculado no servidor;
- `storageId` é opaco e gerado no servidor;
- chave S3 usa o prefixo exclusivo `storefront-content/`;
- bucket permanece privado.

### 10.2 Leitura e remoção

A rota pública só lê mídia referenciada por Hero ou Musa Fit efetivamente
publicado naquele instante. Uma mídia órfã ou usada apenas por rascunho responde
como não encontrada, reduzindo enumeração indevida.

A remoção administrativa é permitida somente quando nenhuma entidade referencia
a mídia. Primeiro remove os metadados na transação; a exclusão no S3 é agendada
por `AfterCommitExecutor`. Rollback não apaga o objeto ainda necessário.

## 11. Cache, ETag e consistência

`InMemoryStorefrontHomeCache` mantém uma única entrada em `AtomicReference`.
Cada entrada contém a projeção, seu ETag forte e expiração. O ETag é SHA-256 dos
bytes JSON serializados da projeção.

- TTL padrão: 60 segundos;
- cache da home: público, com `max-age` configurável;
- mídia: pública por até 365 dias e `immutable`;
- preview e endpoints admin: `no-store`;
- `If-None-Match` aceita lista de tags e `*`;
- entrada expirada é descartada antes de responder;
- mutações editoriais publicam `StorefrontHomeContentChanged`;
- `StorefrontHomeCacheInvalidationListener` escuta em `AFTER_COMMIT`;
- mudanças públicas de categoria também invalidam o cache;
- exclusão de produto/categoria limpa referências e invalida a projeção.

O cache é local ao processo. Em implantação com várias réplicas, uma evolução
deverá usar invalidação distribuída ou cache compartilhado.

## 12. Integração com outros módulos

### 12.1 Catálogo

A única leitura síncrona permitida é `CatalogStorefrontApi`. Ela fornece:

- produtos públicos por IDs e instante de referência;
- categorias públicas por IDs;
- lançamentos já calculados e ordenados.

O módulo não importa entity nem repository do catálogo e não cria FK para o
schema do catálogo.

Eventos do catálogo tratados:

| Evento | Reação |
|---|---|
| produto excluído | Remove CTAs `PRODUCT` de Hero e Musa Fit. |
| categoria excluída | Remove CTAs `CATEGORY` e slots em destaque. |
| categorias públicas alteradas | Invalida a home para recompor nome, path ou imagem. |

### 12.2 Shared e Identity

`SpringStorefrontTechnicalContext` usa contratos compartilhados para obter:

- ator autenticado por `CurrentActor`;
- correlação por `CorrelationContext`;
- gravação de auditoria por `AuditApi`.

Ator e correlation ID não são aceitos como campos controlados pelo request.

## 13. API REST

### 13.1 Rotas públicas

| Método e rota | Resposta | Observações |
|---|---|---|
| `GET /api/v1/storefront/home` | `200` ou `304` | Home composta, ETag e cache público. |
| `GET /api/v1/storefront-content/media/{mediaId}/content` | `200`, `304` ou `404` | Apenas mídia efetivamente publicada; cache imutável. |

A resposta da home contém `generatedAt`, `preview`, `sections` e `warnings`.
Cada seção possui `type`, `title`, `position` e um payload tipado. A API converte
UUIDs de mídia em URLs públicas e não expõe `storageId`, nome interno, versão,
atores ou timestamps administrativos.

### 13.2 Home administrativa

| Método e rota | Permissão | Função |
|---|---|---|
| `GET /api/v1/admin/storefront-content/home` | `STOREFRONT_CONTENT_READ` | Lê configuração. |
| `PUT /api/v1/admin/storefront-content/home/sections` | `STOREFRONT_CONTENT_MANAGE` | Atualiza e reordena seções. |
| `PUT /api/v1/admin/storefront-content/home/featured-categories` | `STOREFRONT_CONTENT_MANAGE` | Substitui destaques. |
| `GET /api/v1/admin/storefront-content/home/preview?at=` | `STOREFRONT_CONTENT_READ` | Pré-visualiza sem cache. |

### 13.3 Hero

Base: `/api/v1/admin/storefront-content/heroes`.

| Método e sufixo | Permissão | Função |
|---|---|---|
| `GET /` | leitura | Lista. |
| `GET /{heroId}` | leitura | Detalha. |
| `POST /` | gerenciamento | Cria rascunho. |
| `PUT /{heroId}` | gerenciamento | Atualiza rascunho. |
| `PATCH /{heroId}/publish` | publicação | Publica. |
| `PATCH /{heroId}/archive` | publicação | Arquiva. |

### 13.4 Musa Fit

Base: `/api/v1/admin/storefront-content/musas`.

| Método e sufixo | Permissão | Função |
|---|---|---|
| `GET /` | leitura | Lista. |
| `GET /{featureId}` | leitura | Detalha. |
| `POST /` | gerenciamento | Cria rascunho. |
| `PUT /{featureId}` | gerenciamento | Atualiza rascunho. |
| `PUT /order` | gerenciamento | Reordena todos os ativos. |
| `PATCH /{featureId}/publish` | publicação | Publica. |
| `PATCH /{featureId}/archive` | publicação | Arquiva. |

### 13.5 Mídia administrativa

Base: `/api/v1/admin/storefront-content/media`.

| Método e sufixo | Permissão | Função |
|---|---|---|
| `GET /` | leitura | Lista metadados. |
| `GET /{mediaId}/content` | leitura | Preview privado, sem cache. |
| `POST /upload` | `STOREFRONT_MEDIA_MANAGE` | Upload multipart no campo `file`. |
| `DELETE /{mediaId}` | `STOREFRONT_MEDIA_MANAGE` | Remove se não utilizada. |

Todas as mutações autenticadas dependem da proteção CSRF global da aplicação.

## 14. Segurança e auditoria

| Permissão | Escopo |
|---|---|
| `STOREFRONT_CONTENT_READ` | Listagens, detalhes, configuração e preview. |
| `STOREFRONT_CONTENT_MANAGE` | Criar/editar rascunhos, seções, destaques e ordem. |
| `STOREFRONT_CONTENT_PUBLISH` | Publicar e arquivar conteúdo. |
| `STOREFRONT_MEDIA_MANAGE` | Upload e exclusão de mídia. |

A proteção existe em controller e/ou serviço de aplicação. Isso evita que um
caso de uso seja exposto acidentalmente por outro adapter sem autorização.

Auditoria registra ação, tipo do recurso, ID, ator e correlation ID. Metadados
são mínimos, por exemplo status, tamanho, dimensões e quantidade de itens. Bytes,
`storageId`, credenciais e textos editoriais completos não entram no log.

## 15. Persistência e banco de dados

Schema proprietário: `storefront_content`.

Migration atual:
`db/migration/storefront-content/V202609082110__storefront_content_create_infrastructure.sql`.

| Tabela | Conteúdo e constraints importantes |
|---|---|
| `home_page_configuration` | Singleton lógico `CURRENT`, versão otimista e auditoria. |
| `home_section` | FK interna para home; tipo e posição únicos; posição não negativa. |
| `storefront_media` | `storage_id` único; MIME, tamanho, dimensões e SHA-256 validados. |
| `hero_banner` | FKs internas de mídia; estado, janela, CTA, focal point e versão. |
| `musa_fit_feature` | Mesmo núcleo editorial, com posição ativa única. |
| `featured_category_slot` | FK para home; categoria e posição únicas por home. |

Não existem FKs cross-schema para produto ou categoria. A migration cria apenas
a estrutura inicial da home e as quatro seções, sem conteúdo comercial de demo.

### 15.1 Mapeamento JPA

Entities vivem somente em `infrastructure.persistence`. O mapper chama os
métodos `restore` do domínio, o que reaplica invariantes ao materializar dados.
Adapters convertem domain para entity no save e entity para domain no retorno.

Home, Hero e Musa usam versão otimista. Reordenações usam locks de conjunto e
persistência em duas fases. Consultas públicas filtram status e janela no banco,
reduzindo dados carregados e preservando ordenação determinística.

## 16. Erros e contratos de falha

`StorefrontContentExceptionHandler` impede que SQL, bucket, object key, stack
trace ou detalhes do provider cheguem ao cliente.

| Situação | HTTP | Código |
|---|---:|---|
| request ou domínio inválido | 400 | `VALIDATION_ERROR` / `INVALID_REQUEST` |
| mídia acima do limite | 413 | `MEDIA_TOO_LARGE` |
| recurso inexistente | 404 | `STOREFRONT_CONTENT_NOT_FOUND` |
| versão, estado, referência ou integridade conflitante | 409 | `STOREFRONT_CONTENT_CONFLICT` |
| acesso sem permissão | 403 | `ACCESS_DENIED` |
| storage indisponível | 503 | `MEDIA_STORAGE_UNAVAILABLE` |
| falha inesperada | 500 | `INTERNAL_ERROR` |

`ApiErrorResponse` inclui timestamp, status, código, mensagem segura, path,
correlation ID e erros de campo. O mesmo correlation ID é retornado no header
`X-Correlation-ID` para facilitar suporte.

## 17. Configuração e observabilidade

### 17.1 Propriedades

| Propriedade | Padrão | Regra |
|---|---:|---|
| `spacefit.storefront-content.home-cache-ttl` | `60s` | deve ser positiva |
| `spacefit.storefront-content.media.maximum-size` | `8MB` | deve ser positiva |
| `spacefit.storefront-content.media.maximum-width` | `4096` | deve ser positiva |
| `spacefit.storefront-content.media.maximum-height` | `4096` | deve ser positiva |
| `spacefit.storefront-content.media.s3.region` | sem padrão | obrigatória |
| `spacefit.storefront-content.media.s3.bucket` | sem padrão | obrigatória |
| `spacefit.storefront-content.media.s3.endpoint` | AWS padrão | opcional para S3 compatível/LocalStack |
| `spacefit.storefront-content.media.s3.access-key` | provider chain | deve vir junto de secret-key |
| `spacefit.storefront-content.media.s3.secret-key` | provider chain | deve vir junto de access-key |

Nunca registrar ou documentar valores reais de credenciais. Em produção, usar o
mecanismo seguro de resolução de secrets definido pela plataforma.

### 17.2 Métricas

`StorefrontContentMetrics` registra:

- duração da composição, separando home pública e preview;
- acertos e ausências do cache;
- referências externas inválidas;
- falhas de storage por operação (`store`, `read` ou `delete`).

Tags não incluem UUID, texto editorial, nome de arquivo, chave S3 ou outro dado
de alta cardinalidade/sensível.

## 18. Testes

### 18.1 Domínio

- `StorefrontValueObjectsTest`: janela, focal point, texto seguro e CTA;
- `HomePageConfigurationTest`: singleton, quatro seções, atualização e ordem;
- `HeroBannerTest`: ciclo, janela, acessibilidade, fallback e desempate;
- `MusaFitFeatureTest`: ciclo, ordem, limite e posições únicas;
- `FeaturedCategorySlotTest`: duplicidade e posições contíguas;
- `StorefrontMediaTest`: metadados, formatos, digest e referência.

### 18.2 Aplicação e API

- `StorefrontHomeApplicationServiceTest`: composição batch, degradação,
  categorias, auditoria e invalidação;
- `HeroApplicationServiceTest` e `MusaFitApplicationServiceTest`: versão,
  publicação, archive, reorder e auditoria;
- `StorefrontMediaApplicationServiceTest`: compensação, hash, publicação e
  exclusão pós-commit;
- `StorefrontProductRemovalServiceTest`: limpeza de referências;
- `StorefrontSecurityPolicyTest`: permissões em todos os casos de uso;
- `StorefrontContentApiTest`: formato público/admin, CSRF, permissões e erros;
- `StorefrontCachingControllerTest`: ETag e `304` da home e da mídia.

### 18.3 Infraestrutura

- `StorefrontContentPersistenceIntegrationTest`: schema, seed, queries,
  reorder, locks e tradução de optimistic lock;
- `S3StorefrontMediaStorageTest`: assinatura, decode, hash, prefixo e limites;
- `StorefrontMediaStoragePropertiesTest`: propriedades e par de credenciais;
- `InMemoryStorefrontHomeCacheTest`: ETag, leitura condicional e invalidação;
- `StorefrontHomeCacheInvalidationListenerTest`: invalidação após commit;
- `SpringAfterCommitExecutorTest`: commit versus rollback;
- `SpringStorefrontTechnicalContextTest`: ator, correlação e auditoria.

Ao alterar uma regra, procure primeiro o teste que descreve a intenção atual.
Adicione o cenário de falha antes ou junto da alteração, especialmente em
publicação, concorrência, segurança, storage e referências cross-module.

## 19. Guia prático de manutenção

### 19.1 Adicionar campo editorial a Hero ou Musa Fit

1. Defina regra e limite no agregado de domínio e em `TextValues` se reutilizável.
2. Atualize command, request, view e response.
3. Atualize entity, mapper, tabela por nova migration forward-only e constraints.
4. Atualize create/update/publish e garanta revalidação na publicação.
5. Decida se o campo é público, administrativo ou ambos.
6. Não coloque texto completo em auditoria, log ou métrica.
7. Cubra domínio, aplicação, serialização e persistência.
8. Atualize este documento e `TECHNICAL.md` se a decisão arquitetural mudou.

### 19.2 Adicionar um novo tipo de seção

1. Confirme se a origem é editorial ou pertence a outro módulo.
2. Adicione o enum e a regra que exige exatamente uma seção de cada tipo.
3. Crie payload de aplicação e resposta HTTP.
4. Estenda a composição sem introduzir N+1.
5. Adicione constraint e seed por migration.
6. Defina preview, estado vazio, segurança, cache e invalidação.
7. Atualize contratos frontend e testes de ordem completa.

### 19.3 Adicionar um novo tipo de CTA

1. Atualize `ContentLinkType` e a validação de forma em `ContentLink`.
2. Evite URL arbitrária; prefira identificador estruturado ou allowlist.
3. Atualize persistência e constraints SQL.
4. Resolva o destino via API pública do módulo proprietário.
5. Revalide na publicação e degrade com segurança na leitura.
6. Trate exclusão/desativação do alvo.

### 19.4 Diagnóstico rápido

| Sintoma | Onde investigar primeiro |
|---|---|
| home não mudou após publicação | evento, listener `AFTER_COMMIT` e cache |
| CTA sumiu | `loadCatalogData`, alvo inativo e métrica de referência inválida |
| mídia pública responde 404 | `isPubliclyReferenced` e janela/status do conteúdo |
| update responde 409 | `expectedVersion`, `@Version` e alteração concorrente |
| reorder viola unicidade | locks e algoritmo de duas fases do adapter |
| upload responde 400/413 | MIME, assinatura, decode, dimensões e tamanho |
| storage responde 503 | região, bucket, endpoint, credenciais e métrica de falha |
| preview mostra item diferente | seleção de preview versus seleção efetivamente pública |

### 19.5 Checklist antes de entregar uma mudança

- fronteira do módulo permanece respeitada;
- regra está no domínio, orquestração na aplicação e tecnologia na infraestrutura;
- DTO HTTP não vazou entity, storage ID, ator ou versão em resposta pública;
- leitura externa continua em lote;
- clock é injetado, não obtido por `Instant.now()` no domínio;
- mutação concorrente valida versão;
- evento/cache ocorre na fase transacional correta;
- operação crítica é auditada sem dados sensíveis;
- migration é forward-only e sem FK cross-schema;
- testes e documentação descrevem o novo comportamento.

## 20. Glossário

| Termo | Explicação |
|---|---|
| Adapter | Implementação técnica de uma porta, por exemplo JPA ou S3. |
| Aggregate root | Entidade que controla as alterações e invariantes de um conjunto do domínio. |
| Allowlist | Lista explícita do que é permitido; tudo fora dela é rejeitado. |
| API REST | Interface HTTP organizada por recursos, verbos e códigos de status. |
| Ator | Usuário autenticado responsável por uma ação administrativa. |
| Auditoria | Registro rastreável de quem fez o quê, quando e sobre qual recurso. |
| Batch | Consulta de vários IDs de uma vez, usada para evitar N+1. |
| Bounded context | Fronteira dentro da qual termos e regras têm significado próprio. |
| Cache | Cópia temporária de um resultado para evitar recomputação ou nova consulta. |
| Cache hit/miss | Resultado encontrado ou não encontrado no cache. |
| Cache-Control | Header HTTP que define como clientes e intermediários podem armazenar resposta. |
| Caso de uso | Operação de aplicação que coordena uma intenção do usuário. |
| CMS | Sistema de gerenciamento de conteúdo. Este módulo é editorial, mas não é um CMS genérico. |
| Commit | Confirmação definitiva de uma transação no banco. |
| Compensação | Ação que desfaz efeito externo quando uma etapa posterior falha. |
| Constraint | Regra garantida pelo banco, como unicidade, FK ou check. |
| Correlation ID | UUID usado para ligar logs, erros, auditoria e eventos do mesmo fluxo. |
| CSRF | Ataque que tenta fazer o navegador autenticado executar mutação não autorizada. |
| CTA | Call to action; botão ou link editorial que conduz a outra página. |
| Degradação segura | Continuar retornando parte útil da resposta quando uma dependência falha. |
| DTO | Objeto usado apenas para transportar dados entre camadas ou sistemas. |
| Entity JPA | Representação de uma linha/tabela usada pelo Hibernate. |
| ETag | Identificador da versão dos bytes de uma resposta HTTP. |
| Evento | Fato ocorrido que pode ser observado por outro componente. |
| Fallback | Valor ou comportamento usado quando o preferencial não está disponível. |
| FK | Foreign key; vínculo de integridade entre tabelas. |
| Focal point | Ponto percentual que orienta o recorte responsivo de uma imagem. |
| Forward-only | Estratégia de migration em que correções são novas migrations, sem editar as aplicadas. |
| Hash SHA-256 | Resumo criptográfico usado para detectar mudança no conteúdo. |
| Header | Metadado de uma requisição ou resposta HTTP. |
| Hero | Banner editorial principal da página inicial. |
| Idempotente | Operação repetida produz o mesmo estado final sem efeitos extras. |
| Imutável | Objeto cujo estado observável não muda após a criação. |
| Invariante | Regra que deve ser verdadeira em todo estado válido do domínio. |
| Janela `[from, until)` | Intervalo com início incluído e fim excluído. |
| Lock pessimista | Bloqueio no banco adquirido antes de alterar dados concorridos. |
| MIME type | Identificador do formato do arquivo, como `image/png`. |
| Micrometer | Biblioteca que abstrai publicação de métricas na aplicação Spring. |
| Migration | Script versionado que evolui a estrutura do banco de dados. |
| Monolito modular | Aplicação única dividida em módulos internos com fronteiras verificáveis. |
| N+1 | Problema em que uma consulta inicial provoca uma consulta adicional por item. |
| NFC | Forma canônica de normalização Unicode para textos equivalentes. |
| Open Host Service | API pública e estável que um módulo expõe a outros módulos. |
| Optimistic locking | Concorrência baseada em versão; rejeita gravação sobre dado alterado. |
| Payload | Parte de dados específica transportada por uma mensagem ou resposta. |
| Porta | Interface definida pela aplicação para depender de uma capacidade, não de uma tecnologia. |
| Preview | Visualização administrativa antes de o conteúdo se tornar público. |
| Projeção | Estrutura de leitura preparada para um consumidor específico. |
| Repository | Abstração de carregamento e persistência de agregados. |
| Rollback | Cancelamento de todas as alterações da transação. |
| S3 | Serviço de armazenamento de objetos usado para guardar os bytes das imagens. |
| Seed estrutural | Dados mínimos criados pela migration para o sistema funcionar, sem conteúdo demo. |
| Singleton lógico | Registro único garantido por chave de negócio, não pela quantidade de instâncias Java. |
| Spring Modulith | Ferramenta que verifica e documenta fronteiras de módulos Spring. |
| Storage ID | Identificador opaco do objeto; não deve ser exposto ao cliente público. |
| Text block | Literal Java multilinha delimitado por três aspas. |
| TTL | Time to live; duração máxima de validade de uma entrada de cache. |
| Value object | Objeto identificado pelo valor e usado para encapsular validação. |
| XSS | Injeção de conteúdo executável em páginas web. |
