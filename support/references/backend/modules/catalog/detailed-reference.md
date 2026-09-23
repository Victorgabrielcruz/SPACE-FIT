# Módulo Catalog - Especificação Técnica Detalhada

> **Classificação documental:** SUPPORT / REFERENCE / DUPLICATED. Material didático complementar; não é fonte canônica independente.

> Documento didático e de referência para manutenção. O objetivo é permitir que uma
> pessoa nova no time entenda o que o módulo faz, como as responsabilidades foram
> separadas e por onde uma requisição percorre o sistema.
>
> Este documento complementa o [`technical.md`](./technical.md), que mantém a especificação
> normativa e as tabelas de referência. Quando houver divergência, o código e as migrations
> são a fonte de verdade.

---

## Sumário

1. [Visão geral](#1-visão-geral)
2. [Limites e responsabilidades](#2-limites-e-responsabilidades)
3. [Localização e organização](#3-localização-e-organização)
4. [Arquitetura](#4-arquitetura)
5. [Modelo de domínio](#5-modelo-de-domínio)
6. [Diagrama de classes](#6-diagrama-de-classes)
7. [Casos de uso](#7-casos-de-uso)
8. [Fluxos ponta a ponta](#8-fluxos-ponta-a-ponta)
9. [APIs entre módulos](#9-apis-entre-módulos)
10. [API REST](#10-api-rest)
11. [Persistência e banco de dados](#11-persistência-e-banco-de-dados)
12. [Transações e concorrência](#12-transações-e-concorrência)
13. [Segurança, auditoria e privacidade](#13-segurança-auditoria-e-privacidade)
14. [Eventos e integrações](#14-eventos-e-integrações)
15. [Imagens](#15-imagens)
16. [Erros](#16-erros)
17. [Guia de manutenção](#17-guia-de-manutenção)
18. [Glossário](#18-glossário)

---

## 1. Visão geral

O `catalog` é o módulo que possui a fonte de verdade dos itens comercializáveis da
SPACE-FIT. Ele responde perguntas como:

- quais categorias existem e qual é a hierarquia entre elas;
- quais produtos e variantes podem aparecer na vitrine;
- qual é o preço efetivo de uma variante;
- quanto estoque físico, reservado e disponível existe;
- como reservar, consumir, liberar, ajustar e auditar estoque;
- qual etiqueta identifica uma variante;
- quais imagens representam categorias e produtos;
- quais produtos recentes podem compor a seção de lançamentos.

O sistema é um **monólito modular**: existe um único processo Spring Boot e um único
deploy, mas cada pacote de negócio tem fronteiras verificadas pelo Spring Modulith. Outros
módulos não devem importar repositórios, entidades JPA ou serviços internos do Catalog.
Eles usam somente os contratos públicos localizados diretamente em `com.spacefit.catalog`.

### O que o Catalog não faz

- não mantém carrinho: responsabilidade de `cart`;
- não cria pedidos: responsabilidade de `order`;
- não registra vendas: responsabilidade de `sales`;
- não processa pagamentos: responsabilidade de `payment`;
- não autentica usuários: responsabilidade de `identity`;
- não monta o conteúdo editorial da página inicial: responsabilidade de
  `storefrontcontent`;
- não deve expor custo unitário na API pública da loja.

## 2. Limites e responsabilidades

| Área | Responsabilidade do Catalog | Resultado principal |
|---|---|---|
| Categoria | Criar, editar, mover, ordenar, ativar e excluir uma hierarquia acíclica | `Category` e árvore de categorias |
| Produto | Manter dados comerciais, preços, tags, status e destaque | `Product` |
| Variante | Manter SKU, cor, tamanho, barcode, custo, preço e variante principal | `ProductVariant` |
| Imagem | Validar metadados, ordenar, definir principal e armazenar bytes | `ProductImage` e conteúdo binário |
| Estoque | Manter saldo físico, reservado, disponível e mínimo | `Stock` |
| Reserva | Garantir reserva atômica e idempotente para uma referência externa | `StockReservation` |
| Movimento | Registrar toda alteração de estoque como histórico imutável | `StockMovement` |
| Etiqueta | Gerar código `SF-*`, pesquisar e preparar dados de impressão | `Label` |
| Vitrine | Retornar somente categorias e produtos publicáveis e vendáveis | projeções `Storefront*` |
| Integração | Cotar itens e alterar estoque por contratos estáveis | `Catalog*Api` |

## 3. Localização e organização

```text
code/back/spacefit/src/main/java/com/spacefit/catalog/
|-- Catalog*Api.java e records públicos      contratos entre módulos
|-- domain/                                   regras de negócio puras
|   |-- category/                             hierarquia de categorias
|   |-- product/                              produto, variante e imagem
|   |-- stock/                                saldo, reserva e movimento
|   `-- label/                                etiqueta e código
|-- application/                              casos de uso e orquestração
|   |-- model/                                comandos, filtros e views
|   `-- port/                                 interfaces de saída
|-- api/
|   |-- publiccatalog/                        endpoints da vitrine
|   |-- admin/                                endpoints administrativos
|   `-- common/                               erros e paginação HTTP
`-- infrastructure/
    |-- config/                               criação dos beans
    |-- persistence/                          JPA, SQL, mappers e adapters
    |-- event/                                publicação confiável
    |-- integration/                          ator e correlação
    `-- storage/                              armazenamento compatível com S3

code/back/spacefit/src/main/resources/db/migration/catalog/
docs/catalog/
```

## 4. Arquitetura

O módulo usa arquitetura hexagonal. A dependência conceitual aponta para dentro:

```mermaid
flowchart LR
    Browser[Frontend ou cliente HTTP] --> Rest[api: controllers e DTOs]
    Other[Cart, Order, Sales, Reporting] --> Contract[contratos públicos Catalog*Api]
    Rest --> App[application: casos de uso]
    Contract --> Facade[CatalogModuleApi e serviços de consulta]
    Facade --> App
    App --> Domain[domain: entidades e invariantes]
    App --> Ports[application.port: portas]
    Adapters[infrastructure: adapters] -. implementam .-> Ports
    Adapters --> DB[(PostgreSQL / schema catalog)]
    Adapters --> Storage[(S3 compatível)]
    Adapters --> Events[(eventos internos e outbox)]
```

### 4.1 Domain

Não conhece Spring MVC, JPA, SQL, S3 ou HTTP. Contém as regras que precisam continuar
verdadeiras independentemente da tecnologia usada. Alterações de saldo, por exemplo,
acontecem primeiro em `Stock`; o repositório apenas persiste o estado válido resultante.

### 4.2 Application

Coordena transação, autorização, relógio, geração de IDs, carregamento de agregados,
chamada das regras de domínio, persistência, auditoria e eventos. As classes terminadas em
`ApplicationService` representam casos de uso, não simples wrappers de repositório.

### 4.3 Ports

São interfaces que descrevem o que a aplicação precisa sem escolher uma tecnologia:
`ProductRepository`, `StockRepository`, `CatalogImageStorage`, `CatalogEventPublisher`,
`CatalogSecurityContext`, geradores de IDs e repositórios de leitura.

### 4.4 Infrastructure

Implementa as portas. Converte domínio para JPA, executa consultas otimizadas, traduz
constraints, fala com armazenamento S3, resolve ator/correlação e publica eventos.

### 4.5 API

Converte HTTP em comandos de aplicação. O controller valida formato, status HTTP e
permissões de endpoint; a regra de negócio continua no domínio/aplicação.

## 5. Modelo de domínio

### 5.1 Category

Forma uma árvore por autorreferência. O nome normalizado deve ser único entre irmãs.
Uma categoria ativa somente é publicamente visível se todos os ancestrais estiverem ativos.
Movimentos não podem criar ciclos. Uma categoria com filhos ou produtos dependentes não é
removida/desativada de forma insegura. `position` ordena irmãs; `imageUrl` e `imageAlt`
precisam ser informados de forma consistente.

### 5.2 Product

É o aggregate root de variantes e imagens. Pertence a exatamente uma categoria. Guarda
nome, descrição, marca, preço regular, preço promocional, tags, flags `active` e `featured`,
timestamps e versão. O preço promocional não pode superar o regular. O produto precisa ter
ao menos uma variante e exatamente uma variante principal.

O preço efetivo segue a ordem:

1. preço específico da variante, se existir;
2. preço promocional do produto, se existir;
3. preço regular do produto.

### 5.3 ProductVariant

Representa uma combinação vendável de cor e tamanho. SKU é obrigatório e globalmente
único; barcode é opcional, mas também único. Custo nunca é exposto na vitrine. Uma
variante pode sobrescrever o preço do produto. A flag `primary` escolhe a representação
padrão do produto.

### 5.4 ProductImage

Pertence ao produto, possui URL, posição e flag principal. IDs e posições não se repetem
dentro do produto. Um produto com imagens possui exatamente uma imagem principal.

### 5.5 Stock

Existe um saldo por variante. As invariantes centrais são:

```text
quantity >= 0
reservedQuantity >= 0
reservedQuantity <= quantity
minimumStock >= 0
availableQuantity = quantity - reservedQuantity
lowStock = availableQuantity <= minimumStock
```

Toda operação retorna um `StockMovement` com snapshots antes/depois. Isso evita alteração
silenciosa de saldo.

### 5.6 StockReservation

Agrupa um ou mais itens sob `(referenceType, referenceId)`, par que é único. Nasce como
`RESERVED` e pode terminar em `CONSUMED` ou `RELEASED`. Estados terminais não revertem.
Repetir a mesma requisição com os mesmos itens é idempotente; reutilizar a referência com
itens diferentes é conflito.

### 5.7 StockMovement

É o ledger imutável do estoque. Tipos e efeitos:

| Tipo | Físico | Reservado | Referência | Motivo |
|---|---:|---:|---|---|
| `ENTRY` | aumenta | igual | proibida | opcional |
| `RETURN` | aumenta | igual | obrigatória | obrigatório |
| `MANUAL_EXIT` | diminui | igual | proibida | obrigatório |
| `DAMAGE` | diminui | igual | proibida | obrigatório |
| `ADJUSTMENT` | ajusta ao alvo | igual | proibida | obrigatório |
| `RESERVATION` | igual | aumenta | obrigatória | proibido |
| `RESERVATION_RELEASE` | igual | diminui | obrigatória | proibido |
| `ONLINE_SALE` | diminui | diminui | obrigatória | proibido |
| `COUNTER_SALE` | diminui | igual | obrigatória | proibido |

### 5.8 Label

Uma etiqueta identifica uma variante. O código sequencial usa o formato `SF-00000000`.
Code e barcode são únicos. A etiqueta pode ser desativada sem apagar o histórico. Os
dados de impressão combinam etiqueta, produto e variante.

## 6. Diagrama de classes

```mermaid
classDiagram
    class Category {
        +UUID id
        +String name
        +String normalizedName
        +String description
        +String imageUrl
        +String imageAlt
        +int position
        +boolean active
        +create(...)
        +updateAndMove(...)
        +reorder(...)
        +activate(...)
        +deactivate(...)
        +publiclyVisible() boolean
    }
    class Product {
        +UUID id
        +String name
        +String brand
        +BigDecimal price
        +BigDecimal promotionalPrice
        +Set~String~ tags
        +boolean active
        +boolean featured
        +create(...)
        +addVariant(...)
        +removeVariant(...)
        +addImage(...)
        +reorderImages(...)
        +effectivePrice(variantId) BigDecimal
        +sellable(variantId, stock) boolean
    }
    class ProductVariant {
        +UUID id
        +String sku
        +String color
        +String size
        +String barcode
        +BigDecimal cost
        +BigDecimal price
        +boolean primary
        +boolean active
    }
    class ProductImage {
        +UUID id
        +String url
        +int position
        +boolean primary
    }
    class Stock {
        +UUID id
        +UUID productVariantId
        +long quantity
        +long reservedQuantity
        +long minimumStock
        +availableQuantity() long
        +entry(...)
        +reserve(...)
        +releaseReservation(...)
        +consumeReservation(...)
        +consumeCounterSale(...)
        +adjust(...)
    }
    class StockMovement {
        +UUID id
        +StockMovementType type
        +long quantity
        +long previousQuantity
        +long newQuantity
        +long previousReservedQuantity
        +long newReservedQuantity
        +String referenceType
        +UUID referenceId
        +String reason
        +UUID createdBy
    }
    class StockReservation {
        +UUID id
        +StockReference reference
        +StockReservationStatus status
        +consume(now)
        +release(now)
        +requireCompatible(items)
    }
    class StockReservationItem {
        +UUID productVariantId
        +long quantity
    }
    class Label {
        +UUID id
        +UUID productVariantId
        +LabelCode code
        +String barcode
        +boolean active
    }

    Category "0..1" <-- "0..*" Category : pai
    Category "1" <-- "0..*" Product : classifica
    Product "1" *-- "1..*" ProductVariant : agrega
    Product "1" *-- "0..*" ProductImage : agrega
    ProductVariant "1" -- "1" Stock : possui saldo
    ProductVariant "1" -- "0..1" Label : identificada por
    Stock "1" ..> "0..*" StockMovement : gera
    StockReservation "1" *-- "1..*" StockReservationItem : contém
    ProductVariant "1" -- "0..*" StockReservationItem : reservada em
```

O losango cheio indica composição: variante e imagem fazem parte do agregado Product.
A seta pontilhada indica criação: Stock produz movements, mas não carrega todo o ledger em
memória. As cardinalidades mostram quantas instâncias podem existir em cada lado.

## 7. Casos de uso

| Serviço | Responsabilidade |
|---|---|
| `CategoryApplicationService` | CRUD, mudança de pai, ordem, status, árvore e contagens |
| `ProductApplicationService` | CRUD, duplicação, status, destaque, variantes, imagens e resumo |
| `CatalogQueryService` | busca por ID/SKU/label/barcode, cotação e itens de venda |
| `InventoryApplicationService` | entrada, saída, dano, devolução, ajuste e estoque mínimo |
| `InventoryQueryService` | busca paginada, resumo, baixo estoque e movimentos |
| `StockReservationApplicationService` | reservar, consumir, liberar e venda de balcão |
| `LabelApplicationService` | gerar, buscar, ativar/desativar e imprimir etiquetas |
| `ProductImageUploadService` | validar, armazenar, ler e apagar imagem de produto |
| `CategoryImageUploadService` | validar e substituir imagem de categoria |
| `NewArrivalsApplicationService` | selecionar lançamentos vendáveis por janelas temporais |
| `CatalogModuleApi` | adaptar contratos usados por Order e Sales aos serviços internos |

## 8. Fluxos ponta a ponta

### 8.1 Criação de produto

1. `AdminProductController` recebe e valida `CreateProductRequest`.
2. O request vira `CreateProductCommand` e `VariantInput`.
3. `ProductApplicationService` exige `PRODUCT_CREATE`.
4. A categoria é carregada e os SKUs/barcodes são verificados.
5. IDs e timestamp são gerados dentro do servidor.
6. `Product.create` valida preços, tags e variantes e define a principal.
7. O agregado é salvo e um `Stock` zerado é criado para cada variante.
8. `ProductCreatedEvent` é publicado.
9. A transação confirma produto e estoques como unidade atômica.

### 8.2 Consulta da vitrine

1. `PublicCatalogController` recebe filtros e paginação.
2. A busca limita o resultado a produtos ativos em categorias publicamente visíveis.
3. Variantes inativas e informações internas, como custo, não entram na resposta.
4. O resultado é convertido em `PublicProductResponse` e `PageResponse`.
5. Para lançamentos, a consulta tenta 7, 30 e 90 dias e, se uma janela estiver vazia,
   usa os produtos vendáveis mais recentes.

Um item só é vendável quando produto, categoria e variante estão ativos e
`availableQuantity > 0`.

### 8.3 Reserva para pedido online

```mermaid
sequenceDiagram
    participant O as Order
    participant A as CatalogInventoryApi
    participant S as StockReservationApplicationService
    participant R as Repositories
    participant E as CatalogEventPublisher
    O->>A: reserve(ref, itens, actorId, correlationId)
    A->>S: reserve(ReservationCommand)
    S->>R: procura reserva pela referência
    alt reserva já existe
        S->>S: requireCompatible(itens)
    else nova reserva
        S->>R: bloqueia estoques em ordem de UUID
        S->>S: valida disponibilidade e reserva todos
        S->>R: salva saldos, movements e reserva
        S->>E: publica StockReserved/StockChanged
    end
    S-->>O: resultado idempotente
```

A validação de todos os itens ocorre antes da gravação. Se uma variante não tiver saldo,
nada é reservado. O consumo reduz físico e reservado; a liberação reduz somente reservado.

### 8.4 Movimento administrativo

1. O endpoint escolhe permissão conforme o tipo (`STOCK_ENTRY` ou `STOCK_EXIT`).
2. `requestId` fornece idempotência e `expectedUpdatedAt` detecta tela desatualizada.
3. O saldo é bloqueado para escrita.
4. O domínio calcula o novo estado e o snapshot do movimento.
5. Saldo e movement são persistidos na mesma transação.
6. O evento `StockChanged` carrega o mesmo snapshot persistido.
7. Ajustes também geram auditoria com ator autenticado.

### 8.5 Upload de imagem

1. O controller recebe multipart.
2. O validator compara MIME, assinatura JPEG/PNG e tamanho máximo.
3. O adapter grava o objeto no bucket e devolve `storageId` e URL pública mediada.
4. O serviço associa a URL ao agregado.
5. Se a associação falhar, o objeto recém-gravado é removido por compensação.
6. A leitura pública passa por `/api/v1/catalog/image-content/{storageId}`.

## 9. APIs entre módulos

- `CatalogQueryApi`: snapshots de produto/variante, cotação sem custo e baixo estoque.
- `CatalogStorefrontApi`: categorias públicas e lançamentos vendáveis.
- `CatalogInventoryApi`: cotação oficial de pedido, reserva, consumo e liberação.
- `CatalogSalesApi`: pesquisa para PDV, cotação com custo e consumo de venda de balcão.

Os contratos retornam records imutáveis. Nunca retornam entidades JPA ou repositórios.
Operações mutáveis recebem `actorId` e `correlationId`; `CatalogCorrelationScope` propaga
esses valores para auditoria e eventos.

## 10. API REST

### Pública

- `GET /api/v1/categories`, `/tree` e `/{categoryId}`;
- `GET /api/v1/products` e `/{productId}`;
- `GET /api/v1/products/new-arrivals?limit=8`;
- `GET /api/v1/catalog/image-content/{storageId}`.

### Administrativa

- categorias: listar, árvore, criar, editar, mover, ordenar, status, imagem e excluir;
- produtos: listar, resumo, criar, duplicar, editar, status, destaque e excluir;
- variantes: criar, editar, status, buscar por SKU e excluir;
- imagens: listar, criar por URL, upload, editar, ordenar, tornar principal e excluir;
- estoque: pesquisar, resumir, consultar baixo estoque, movimentos, ajuste e mínimo;
- etiquetas: gerar, buscar por ID/código/barcode, status e dados de impressão.

As rotas e permissões completas permanecem enumeradas em
[`technical.md`](./technical.md#16-rest-api).

## 11. Persistência e banco de dados

O Flyway cria o schema `catalog` e as tabelas `category`, `product`, `product_tag`,
`product_variant`, `product_image`, `stock`, `stock_reservation`,
`stock_reservation_item`, `stock_movement` e `label`, além de `label_code_seq`.

`CatalogPersistenceMapper` reconstrói objetos de domínio. As classes `*Entity` são detalhes
de JPA e não devem escapar da infraestrutura. Os adapters implementam as portas. Constraints
de unicidade são traduzidas por `CatalogConstraintTranslator` para exceções compreensíveis.

Proteções importantes no banco:

- foreign keys e índices para a hierarquia de categorias;
- trigger que rejeita ciclos de categoria;
- checks de preço, custo e quantidades;
- unicidade de SKU, barcodes e etiqueta por variante;
- uma imagem e uma variante principal por produto;
- par de referência único para reserva;
- movement append-only;
- índice parcial para produtos ativos recentes;
- cascade controlado ao excluir produto/variante.

## 12. Transações e concorrência

- comandos de aplicação usam `@Transactional`;
- consultas usam `readOnly = true` quando apropriado;
- produto usa versão otimista;
- estoque e reservas usam bloqueio pessimista;
- estoques de operações em lote são bloqueados por UUID para reduzir deadlock;
- `expectedUpdatedAt` impede sobrescrever um saldo que mudou desde a leitura;
- request/reference IDs garantem reexecução idempotente;
- evento, movement e saldo usam o mesmo contexto transacional;
- chamadas de rede não devem ocorrer enquanto locks de estoque estão mantidos.

## 13. Segurança, auditoria e privacidade

`@PreAuthorize` protege casos de uso e endpoints. Entre as permissões estão
`CATALOG_READ`, `CATEGORY_CREATE/UPDATE/ACTIVATE/DEACTIVATE/DELETE`,
`PRODUCT_CREATE/UPDATE/ACTIVATE/DEACTIVATE/DELETE`, `VARIANT_MANAGE`, `IMAGE_MANAGE`,
`STOCK_READ`, `STOCK_ENTRY`, `STOCK_EXIT`, `STOCK_ADJUST`, `STOCK_MOVEMENT_READ` e
`LABEL_MANAGE`.

O ator vem do contexto autenticado ou do contrato interno, nunca de um campo HTTP livre.
Mudanças sensíveis, como preço, desativação, exclusão e ajuste, geram auditoria. A API
pública omite custo, inativos, saldo reservado, dados de auditoria e detalhes de persistência.

## 14. Eventos e integrações

O módulo publica eventos de produto criado/ativado/desativado/excluído, categorias alteradas
ou excluídas, estoque alterado/reservado/liberado. `ReliableCatalogEventPublisher` separa:

- evento interno Spring, publicado depois do commit quando existe transação;
- evento externo entregue ao mecanismo confiável de mensagens/outbox.

Cada evento possui `eventId`, `eventType`, versão de schema, instante, correlation ID,
aggregate ID e payload. Consumidores devem ser idempotentes porque entrega duplicada é
possível em sistemas confiáveis com retry.

## 15. Imagens

`CatalogImageStorage` abstrai bytes. `S3CatalogImageStorage` implementa a porta usando API S3.
As configurações ficam sob `spacefit.catalog.images`: URL pública, tamanho máximo, região,
bucket, endpoint opcional e credenciais opcionais em par. Em ambiente AWS, prefira a cadeia
padrão de credenciais e nunca grave segredo em código ou documentação.

## 16. Erros

`CatalogExceptionHandler` converte falhas para `ApiErrorResponse`, incluindo timestamp,
status, código, mensagem, path, correlation ID e erros de campo. Convenção:

- `400`: request ou regra de validação inválida;
- `403`: falta de permissão;
- `404`: recurso inexistente ou indisponível;
- `409`: duplicidade, concorrência, reserva incompatível ou conflito de estado;
- `503`: armazenamento de imagem temporariamente indisponível.

Não exponha SQL, nome de constraint, stack trace ou credencial ao cliente.

## 17. Guia de manutenção

### 17.1 Ordem de leitura recomendada

1. leia `package-info.java` e os quatro `Catalog*Api`;
2. estude `Category`, `Product`, `Stock` e `StockReservation`;
3. siga o `ApplicationService` do caso de uso desejado;
4. localize a porta usada pelo serviço;
5. leia o adapter e a entity correspondentes;
6. confira controller/DTO, migration e testes do mesmo fluxo.

### 17.2 Para adicionar um campo de produto

1. defina semântica, obrigatoriedade, limite e exposição pública;
2. altere o agregado e suas factories/restauração;
3. atualize command/view e DTOs autorizados;
4. atualize entity, mapper e uma nova migration Flyway;
5. revise busca, duplicação, eventos e contratos entre módulos;
6. acrescente testes de regra, persistência, HTTP e privacidade.

### 17.3 Para adicionar uma operação de estoque

1. modele primeiro a transição e os snapshots em `Stock`/`StockMovement`;
2. decida exigência de referência, motivo e ator;
3. mantenha saldo e ledger na mesma transação;
4. defina idempotência e comportamento concorrente;
5. publique evento somente com dados coerentes com o estado persistido;
6. proteja com permissão e auditoria apropriadas.

### 17.4 Checklist antes de concluir uma alteração

- a regra está no domínio ou caso de uso correto;
- nenhum outro módulo importa pacote interno do Catalog;
- DTO público não vazou custo ou estado interno;
- migration é incremental e compatível com dados existentes;
- operação multi-item é all-or-nothing;
- concorrência e idempotência foram consideradas;
- evento acontece no momento correto em relação ao commit;
- exceção tem status/código HTTP adequados;
- Javadocs, esta especificação e testes foram atualizados;
- após mudança de código, execute `graphify update .` quando o ambiente permitir.

## 18. Glossário

| Termo | Explicação |
|---|---|
| Adapter | Implementação tecnológica de uma porta, como JPA ou S3. |
| Aggregate root | Objeto que controla alterações consistentes de um conjunto de objetos; aqui, `Product`. |
| All-or-nothing | Ou toda a operação termina, ou nenhuma parte é gravada. |
| Append-only | Registro que pode ser inserido, mas não alterado ou apagado normalmente. |
| Barcode | Código de barras usado para identificar uma variante ou etiqueta. |
| Bean | Objeto criado e gerenciado pelo contêiner Spring. |
| Bloqueio otimista | Detecta conflito comparando versão sem bloquear antecipadamente. |
| Bloqueio pessimista | Bloqueia a linha no banco enquanto a transação decide a alteração. |
| Bucket | Contêiner de objetos em armazenamento compatível com S3. |
| CTE recursiva | Consulta SQL que percorre estruturas hierárquicas, como categorias e ancestrais. |
| Command | DTO que representa a intenção de executar um caso de uso. |
| Constraint | Regra garantida pelo banco, como unicidade ou valor não negativo. |
| Correlation ID | Identificador que liga logs e eventos da mesma operação distribuída. |
| Deadlock | Espera circular entre transações que bloquearam recursos em ordens diferentes. |
| DTO | Objeto feito para transportar dados entre camadas sem expor o domínio/persistência. |
| Entity JPA | Representação de uma tabela usada pelo ORM; não é contrato público. |
| Evento de domínio | Fato relevante ocorrido, como estoque reservado ou produto desativado. |
| Flyway | Ferramenta que aplica migrations versionadas ao banco. |
| Idempotência | Repetir a mesma solicitação produz o mesmo efeito, sem duplicar a operação. |
| Invariante | Condição que deve ser sempre verdadeira para o estado ser válido. |
| Javadoc | Comentário Java estruturado com `/** ... */`, `@param`, `@return` e `@throws`. |
| Ledger | Livro razão imutável; aqui, o histórico de movements do estoque. |
| Lock | Mecanismo que coordena acessos concorrentes a um recurso. |
| Migration | Script incremental que evolui a estrutura ou os dados do banco. |
| Monólito modular | Um deploy com módulos internos e dependências controladas. |
| N+1 | Problema em que uma consulta inicial dispara uma consulta adicional por item. |
| ORM | Mapeamento entre objetos Java e tabelas relacionais, realizado pelo Hibernate/JPA. |
| Outbox | Padrão que grava a intenção de publicar uma mensagem junto da transação. |
| Port | Interface definida pela aplicação para uma dependência externa. |
| Projection | Recorte de leitura que busca somente os campos necessários. |
| SKU | Código interno e único de uma variante comercial. |
| Snapshot | Fotografia de valores em um instante, como quantidade antes/depois. |
| Spring Modulith | Biblioteca que documenta e verifica fronteiras de módulos Spring. |
| Transação | Unidade de trabalho do banco confirmada integralmente por commit ou desfeita por rollback. |
| Value object | Objeto definido por seu valor e invariantes, como `LabelCode` ou `StockReference`. |
| View | DTO de saída da aplicação, independente da entidade JPA. |
