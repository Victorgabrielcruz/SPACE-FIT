# Catalog Module — Technical Documentation

> **Classificação documental:** SUPPORT / REFERENCE / NEEDS REVIEW. Este arquivo é útil para compreender o desenho anterior, mas não substitui código/migrations/testes como evidência do implementado nem requisitos/ADRs como baseline-alvo.

## 1. Objetivo

O módulo `catalog` é a fonte de verdade para catálogo comercial, identificação de variantes e estoque auditável. Ele atende storefront, checkout, venda balcão e operação administrativa através de APIs distintas, sem permitir que outros módulos acessem seus repositories.

## 1.1 Guia de leitura para quem está começando agora

> Esta seção existe para que **qualquer pessoa nova no time (estagiário, novo desenvolvedor, QA)** entenda o módulo do zero, sem depender de conhecimento prévio do projeto. Se você nunca viu este código, comece por aqui e depois siga as demais seções em ordem.

### O que é o módulo Catalog, em uma frase

É o "departamento" do sistema SpaceFit responsável por saber **o que existe para vender** (produtos, cores, tamanhos, preços), **quanto existe em estoque**, e por **gerar e proteger** a etiqueta física de cada produto. Nenhum outro módulo (Cart, Order, Sales, Reporting) guarda essa informação duplicada: eles sempre perguntam ao Catalog.

### Como o projeto está organizado (monólito modular)

O backend inteiro roda em **um único processo Java/Spring Boot** (não são microsserviços separados), mas o código é dividido em "módulos" isolados por pacote Java (`com.spacefit.catalog`, `com.spacefit.cart`, `com.spacefit.order`, etc.), usando **Spring Modulith** para impor essas fronteiras em tempo de teste. Isso significa:

- Um módulo **não pode** importar classes internas de outro módulo (ex: `order` não pode usar `ProductEntity` do `catalog` diretamente).
- A comunicação entre módulos acontece de duas formas: (1) **chamada direta a uma interface pública** exposta pelo módulo (ex: `CatalogQueryApi`, `CatalogInventoryApi`), ou (2) **eventos de domínio** publicados de forma assíncrona (ex: `ProductCreatedEvent`).
- Isso é o que a seção 2 chama de "não permitir que outros módulos acessem seus repositories": o `catalog` nunca entrega uma entidade JPA (`ProductEntity`, `StockEntity`) para fora — sempre entrega um **snapshot/record imutável e simplificado** (ex: `CatalogProductSnapshot`).

### Como o código está dividido por dentro do módulo (camadas)

O módulo segue **Arquitetura Hexagonal (Ports & Adapters)** combinada com ideias de **DDD (Domain-Driven Design)**. Da "parte de dentro" (regras de negócio puras) para a "parte de fora" (frameworks/banco/HTTP):

1. **`domain/`** — o coração do módulo. Classes Java puras (sem anotação do Spring/JPA) que representam conceitos do negócio: `Category`, `Product`, `ProductVariant`, `ProductImage`, `Stock`, `StockMovement`, `StockReservation`, `Label`. Elas **não sabem que existe banco de dados ou HTTP**; só conhecem regras (ex: "não posso reservar mais estoque do que existe disponível").
2. **`application/`** — os casos de uso (o que o sistema **faz**). Classes como `ProductApplicationService`, `InventoryApplicationService`, `StockReservationApplicationService` orquestram: buscam objetos de domínio via `port`, chamam métodos de regra neles, e salvam o resultado. Dentro de `application/model/` ficam os DTOs internos (comandos de entrada e views de saída) e dentro de `application/port/` ficam as **interfaces** que a camada de aplicação usa para falar com o "mundo de fora" (banco, eventos, storage de imagem) sem conhecer os detalhes.
3. **`infrastructure/`** — as implementações concretas dos `port`. Ex: `ProductRepositoryAdapter` implementa `ProductRepository` usando Spring Data JPA/PostgreSQL; `S3CatalogImageStorage` implementa `CatalogImageStorage` usando um bucket S3 (ou LocalStack localmente). Também vive aqui a configuração Spring (`infrastructure/config`).
4. **`api/`** — a porta de entrada HTTP (REST Controllers). `api/admin/` são endpoints protegidos usados pelo painel administrativo; `api/publiccatalog/` são endpoints públicos usados pela vitrine (storefront); `api/common/` tem utilitários compartilhados (tratamento de erro, paginação).
5. **Raiz do pacote `com.spacefit.catalog`** — as **APIs internas** (`CatalogQueryApi`, `CatalogStorefrontApi`, `CatalogInventoryApi`, `CatalogSalesApi`) que outros módulos do monólito usam para conversar com o Catalog, e os **snapshots/records** que essas APIs retornam.
6. **`event/`** — os eventos de domínio (`ProductCreatedEvent`, `StockReservedEvent`, etc.) publicados para outros módulos reagirem de forma assíncrona.

Regra prática para saber "em qual pasta eu mexo": se você está mudando **uma regra de negócio pura** (ex: "estoque não pode ficar negativo"), mexe em `domain/`. Se está mudando **um fluxo/orquestração** (ex: "ao criar produto, também cria o stock zerado"), mexe em `application/`. Se está mudando **como algo é salvo/lido do banco ou de outro serviço externo**, mexe em `infrastructure/`. Se está mudando **um endpoint HTTP** (URL, request/response JSON, permissão), mexe em `api/`.

### Fluxo de exemplo, ponta a ponta

Para fixar a arquitetura, veja o caminho completo de uma requisição real: **"Admin cria um novo produto com uma variante"**.

1. O front-end administrativo envia `POST /api/v1/admin/products` com um JSON. Isso cai em `AdminProductController` (pasta `api/admin/`), que desserializa o corpo em um `CreateProductRequest` (DTO de request).
2. O controller verifica a permissão (`PRODUCT_CREATE`) via Spring Security e chama `ProductApplicationService.createProduct(...)` (pasta `application/`), passando um `CreateProductCommand` (DTO interno, pasta `application/model/`).
3. O `ProductApplicationService` cria os objetos de domínio: um `Product` (pasta `domain/product/`) com ao menos uma `ProductVariant`, e um `Stock` zerado para essa variante (pasta `domain/stock/`). Essas classes de domínio validam as regras (ex: preço `>= 0`, SKU normalizado).
4. O serviço então chama `ProductRepository.save(product)` — mas `ProductRepository` é apenas uma **interface** (`application/port/`). Quem realmente executa o `INSERT` no PostgreSQL é o `ProductRepositoryAdapter` (`infrastructure/persistence/`), que converte o objeto de domínio em uma entidade JPA (`ProductEntity`) via `CatalogPersistenceMapper`.
5. Tudo roda dentro de uma transação (`@Transactional`). Se qualquer validação falhar, nada é gravado.
6. Após o commit, um `ProductCreatedEvent` é publicado (pasta `event/`) através do `CatalogEventPublisher` (implementado por `ReliableCatalogEventPublisher` em `infrastructure/event/`). Outros módulos (ex: `reporting`) podem escutar esse evento sem o `catalog` saber quem são eles.
7. O controller devolve uma `AdminProductResponse` (DTO de resposta, pasta `api/admin/`) com status HTTP `201 Created`.

Esse mesmo padrão (Controller → Application Service → Domain → Port → Adapter → Evento) se repete para praticamente todos os casos de uso do módulo (criar categoria, dar entrada em estoque, reservar estoque para um pedido, gerar uma label etc.). Entendendo esse fluxo, qualquer nova funcionalidade fica muito mais fácil de localizar e implementar.

### Por onde continuar lendo

- Seções 4 a 11: o que cada entidade de domínio representa e quais regras ela protege.
- Seções 12 e 25: como as entidades se relacionam (diagrama de classes).
- Seções 14 a 16: quais casos de uso e endpoints REST existem.
- Seção 15: como outros módulos conversam com o Catalog (APIs internas).
- Seção 26: glossário com todos os termos técnicos usados neste documento.

## 2. Escopo e não escopo

### Incluído

- Category hierárquica;
- Product, ProductVariant e ProductImage;
- Label por variante;
- Stock por variante;
- StockReservation por referência de Order;
- StockMovement imutável para toda alteração relevante;
- busca, preço oficial e disponibilidade;
- regras concorrentes de reserva/consumo/liberação.

### Não incluído

- carrinho, Order, Payment ou CounterSale;
- armazenamento de objetos de imagem fora do banco (S3 em AWS; API S3 compatível no ambiente local);
- impressão física da label;
- múltiplos depósitos;
- fornecedor/compra;
- atributos configuráveis além de color/size no MVP;
- Elasticsearch/OpenSearch.

## 3. Arquitetura

```text
com.spacefit.catalog
├── CatalogQueryApi
├── CatalogStorefrontApi
├── CatalogInventoryApi
├── CatalogSalesApi
├── events
├── domain
│   ├── category
│   ├── product
│   ├── stock
│   └── label
├── application
├── infrastructure
│   ├── persistence
│   └── numbering
└── api
    ├── publiccatalog
    └── admin
```

Catalog não conhece Order/Sales. `referenceType/referenceId` são valores recebidos das APIs públicas e preservados na auditoria.

## 4. Category

### Atributos

| Atributo | Tipo | Obrigatório | Regra |
|---|---|:---:|---|
| `id` | UUID | sim | PK |
| `name` | String | sim | até 120, único entre irmãs case-insensitive |
| `description` | String | não | até 500 |
| `parentCategory` | Category | não | raiz quando null |
| `active` | boolean | sim | categoria pública somente se ativa e ancestrais ativos |
| `createdAt` | Instant | sim | UTC |
| `updatedAt` | Instant | sim | UTC |

### Regras

- profundidade não é limitada artificialmente;
- categoria não pode ser pai de si ou descendente;
- movimentação bloqueia/revalida cadeia para evitar ciclo concorrente;
- nomes de irmãs/raízes não se repetem ignorando caixa/trim;
- desativar categoria com produtos ativos/filhas ativas exige bloquear ou cascata lógica explícita; decisão MVP: **bloquear** e pedir que dependentes sejam tratados primeiro;
- não há delete físico REST.

## 5. Product

| Atributo | Tipo | Obrigatório | Regra |
|---|---|:---:|---|
| `id` | UUID | sim | PK |
| `category` | Category | sim | ativa para ativar Product |
| `name` | String | sim | até 180 |
| `description` | String/Text | não | comercial |
| `brand` | String | não | até 120 |
| `price` | BigDecimal | sim | `>=0`, NUMERIC(19,2) |
| `promotionalPrice` | BigDecimal | não | `>=0` e `<=price` |
| `active` | boolean | sim | storefront filtra |
| `featured` | boolean | sim | editorial |
| `createdAt` | Instant | sim | UTC |
| `updatedAt` | Instant | sim | UTC |
| `version` | long | sim | optimistic lock |

Produto é criado com ao menos uma variante para evitar registro comercial incompleto. Desativação é lógica e auditada. Alterar preço não modifica Order/Sale antigos, que possuem snapshot.

## 6. ProductVariant

| Atributo | Tipo | Obrigatório | Regra |
|---|---|:---:|---|
| `id` | UUID | sim | PK |
| `product` | Product | sim | não transferível |
| `sku` | String | sim | normalizado uppercase, globalmente único |
| `color` | String | sim no MVP | texto até 80 |
| `size` | String | sim no MVP | texto até 40 |
| `barcode` | String | não | comercial/fabricante, unique quando presente |
| `cost` | BigDecimal | sim | `>=0`, nunca público |
| `price` | BigDecimal | não | preço específico override, `>=0` |
| `active` | boolean | sim | vendável junto com Product |
| `version` | long | sim | optimistic lock |

Preço efetivo:

```text
variant.price
  ?? product.promotionalPrice
  ?? product.price
```

SKU não é reutilizado após desativação. `color`/`size` são strings temporárias; não criar enums rígidos. Evolução futura pode usar AttributeDefinition/Value, sem implementá-la agora.

## 7. ProductImage

| Atributo | Tipo | Regra |
|---|---|---|
| `id` | UUID | PK |
| `product` | Product | obrigatório |
| `url` | String/URI | URL HTTP(S), até 2048 |
| `position` | int | `>=0`, única por Product |
| `primary` | boolean | no máximo uma por Product |

- múltiplas imagens ordenadas;
- primeira vira primary;
- trocar primary é transacional;
- remover primary promove menor position restante;
- URL é apenas referência; nenhum arquivo é apagado;
- reordenação usa estratégia de duas fases para não colidir unique intermediária.

## 8. Stock

| Atributo | Tipo | Regra |
|---|---|---|
| `id` | UUID | PK |
| `productVariant` | ProductVariant | unique, exatamente um |
| `quantity` | long | físico total, `>=0` |
| `reservedQuantity` | long | parte comprometida, `>=0`, `<=quantity` |
| `minimumStock` | long | `>=0` |
| `updatedAt` | Instant | muda em toda operação |

```text
availableQuantity = quantity - reservedQuantity
lowStock = availableQuantity <= minimumStock
```

Stock nasce zerado com a Variant. Não há setter/endpoint genérico de quantity/reserved.

## 9. StockReservation

Reserva rastreia ownership lógico e torna consume/release idempotentes.

### Header

- id;
- referenceType (`ORDER` no MVP);
- referenceId;
- status `RESERVED`, `CONSUMED`, `RELEASED`;
- createdAt, consumedAt?, releasedAt?.

### Item

- reservationId;
- productVariantId;
- quantity positiva.

Unique `(referenceType,referenceId)` e `(reservationId,variantId)`.

### Operações

#### Reserve

- agrupa variante duplicada;
- ordena UUIDs;
- adquire lock pessimista de todos Stocks;
- valida disponibilidade depois do lock;
- incrementa reservedQuantity;
- cria header/items/movimentos RESERVATION;
- qualquer falta reverte tudo;
- repetição da mesma referência/mesmos itens retorna reserva existente; itens diferentes geram conflito.

#### Consume

- somente RESERVED;
- para cada item: `quantity -= amount` e `reservedQuantity -= amount`;
- cria ONLINE_SALE;
- marca CONSUMED;
- repetição retorna sucesso sem novo movimento.

#### Release

- somente RESERVED;
- `reservedQuantity -= amount`, físico igual;
- cria RESERVATION_RELEASE;
- marca RELEASED;
- repetição é no-op idempotente.

## 10. StockMovement

Entidade imutável/append-only.

| Atributo | Tipo | Regra |
|---|---|---|
| `id` | UUID | PK/event reference |
| `productVariantId` | UUID | variante afetada |
| `type` | StockMovementType | obrigatório |
| `quantity` | long | magnitude positiva |
| `previousQuantity` | long | físico antes |
| `newQuantity` | long | físico depois |
| `previousReservedQuantity` | long | reservado antes |
| `newReservedQuantity` | long | reservado depois |
| `referenceType` | String | ORDER/COUNTER_SALE/etc. opcional conforme tipo |
| `referenceId` | UUID | obrigatório em fluxo externo |
| `reason` | String | obrigatório em ajuste/dano, limitado |
| `createdBy` | UUID | actor ou null/SYSTEM controlado |
| `createdAt` | Instant | UTC, imutável |

### Semântica por tipo

| Tipo | Físico | Reservado | Regra |
|---|---|---|---|
| ENTRY | `+q` | igual | entrada administrativa |
| ONLINE_SALE | `-q` | `-q` | consome reservation ORDER |
| COUNTER_SALE | `-q` | igual | exige q<=available |
| RETURN | `+q` | igual | referência/razão |
| DAMAGE | `-q` | igual | q<=available, razão obrigatória |
| ADJUSTMENT | target definido | preserva, e target>=reserved | OWNER + razão/audit |
| RESERVATION | igual | `+q` | q<=available |
| RESERVATION_RELEASE | igual | `-q` | q<=reserved da reservation |

Em ADJUSTMENT, request recebe `targetQuantity`; o movement registra `quantity=abs(new-previous)` e os snapshots deixam direção inequívoca.

Toda mutação cria Movement na mesma transação. Movement não é editado/apagado.

## 11. Label

| Atributo | Tipo | Regra |
|---|---|---|
| `id` | UUID | PK |
| `code` | String | único, `SF-00001234` |
| `barcode` | String | payload interno único |
| `productVariant` | ProductVariant | unique, uma label por variant |
| `active` | boolean | desativação lógica |
| `createdAt` | Instant | UTC |

- code gerado por `catalog.label_code_seq`, nunca `MAX()`;
- barcode no MVP pode usar code normalizado como payload;
- inativa é reativada, não substituída;
- busca operacional ativa por code/barcode;
- `print-data` retorna dados, não PDF/ZPL/impressão.

## 12. Relacionamentos

```text
Category 0..1 ---- 0..* Category
Category 1 ---- 0..* Product
Product 1 ---- 1..* ProductVariant
Product 1 ---- 0..* ProductImage
ProductVariant 1 ---- 1 Stock
ProductVariant 1 ---- 0..1 Label
StockReservation 1 ---- 1..* StockReservationItem
ProductVariant 1 ---- 0..* StockReservationItem
ProductVariant 1 ---- 0..* StockMovement
```

## 13. UML

```plantuml
@startuml
title Catalog Module

class Category { id: UUID; name: String; description: String?; active: boolean; createdAt: Instant; updatedAt: Instant }
class Product { id: UUID; name: String; brand: String?; price: BigDecimal; promotionalPrice: BigDecimal?; active: boolean; featured: boolean; createdAt: Instant; updatedAt: Instant; version: long }
class ProductVariant { id: UUID; sku: String; color: String; size: String; barcode: String?; cost: BigDecimal; price: BigDecimal?; active: boolean; version: long }
class ProductImage { id: UUID; url: String; position: int; primary: boolean }
class Stock { id: UUID; quantity: long; reservedQuantity: long; minimumStock: long; updatedAt: Instant; +availableQuantity(): long }
class StockReservation { id: UUID; referenceType: String; referenceId: UUID; status: String; createdAt: Instant; consumedAt: Instant?; releasedAt: Instant? }
class StockReservationItem { id: UUID; productVariantId: UUID; quantity: long }
class StockMovement { id: UUID; productVariantId: UUID; type: String; quantity: long; previousQuantity: long; newQuantity: long; previousReservedQuantity: long; newReservedQuantity: long; referenceType: String?; referenceId: UUID?; reason: String?; createdBy: UUID?; createdAt: Instant }
class Label { id: UUID; code: String; barcode: String; active: boolean; createdAt: Instant }

Category "0..1" <-- "0..*" Category : parent
Category "1" <-- "0..*" Product
Product "1" *-- "1..*" ProductVariant
Product "1" *-- "0..*" ProductImage
ProductVariant "1" *-- "1" Stock
ProductVariant "1" -- "0..1" Label
StockReservation "1" *-- "1..*" StockReservationItem
ProductVariant "1" -- "0..*" StockReservationItem
ProductVariant "1" -- "0..*" StockMovement
@enduml
```

## 14. Casos de uso

### Category/Product

Create/Update/Activate/Deactivate Category; MoveCategory; GetTree; Create/Update/Activate/Deactivate/Feature Product; create/update/status Variant; public/admin search.

### Image/Label

Add/Update/Reorder/SetPrimary/Remove Image; Generate/Get/Find/Activate/Deactivate Label; GetPrintData.

### Inventory

AddStock, ReturnStock, ManualExit, RecordDamage, AdjustStock, UpdateMinimumStock, GetStock,
SearchInventory, GetInventorySummary, ListMovements; Reserve/Consume/Release por referência;
ConsumeCounterSale. A busca administrativa aplica pesquisa, status, ordenação, paginação e árvore de categorias no servidor.

## 15. APIs públicas internas

### `CatalogQueryApi`

- `quoteVariants(Collection<CatalogItemRequest>)`: batch para Cart/Order com preço efetivo e disponibilidade, sem custo;
- `getProduct/findVariant`: projeções imutáveis sem entities ou estado de persistência;
- `lowStock`: projeção pública de leitura usada por Reporting, sem acesso a repository.

### `CatalogStorefrontApi`

- `getNewArrivals(int limit, Instant referenceTime)`: seleciona produtos publicáveis e vendáveis por janela
  móvel de 7, 30 ou 90 dias, com fallback final para os mais recentes;
- retorna `NewArrivalsView`, `NewArrivalsSelectionWindow` e projeções imutáveis de produto, variante e imagem;
- o contrato não expõe entities, repositories, custo, estoque físico, reservado ou disponibilidade numérica;
- a janela só é ampliada quando a consulta corrente está vazia, nunca para completar o limite;
- ordenação determinística: `createdAt DESC`, `id ASC`.

### `CatalogInventoryApi`

- `quoteForOrder(...)`: cotação oficial com `unitCost` para o snapshot histórico de Order;
- `reserve(referenceType,referenceId,items,actor/correlation)`;
- `consumeReservation(...)`;
- `releaseReservation(...)`;
- idempotência conforme reservation.

### `CatalogSalesApi`

- busca por name/SKU/label/barcode;
- `quoteForSale(...)` com preço/custo oficial;
- `consumeCounterSale(saleId,items,actor)` atômico.

Todas retornam records, não entities/repositories. Custo existe somente nos contratos específicos de Order e Sales,
nunca em `CatalogQueryApi` ou REST. Chamadas mutáveis exigem `actorId` e `correlationId`; a correlação é propagada aos
eventos/outbox produzidos dentro da transação do catálogo.

## 16. REST API

### Público

| Método/URL | Objetivo |
|---|---|
| `GET /api/v1/categories` | categorias ativas/lista |
| `GET /api/v1/categories/tree` | árvore ativa |
| `GET /api/v1/categories/{categoryId}` | detalhe ativo |
| `GET /api/v1/products` | produtos ativos paginados/filtros |
| `GET /api/v1/products/new-arrivals?limit=8` | lançamentos vendáveis com fallback 7/30/90/latest |
| `GET /api/v1/products/{productId}` | produto ativo, variants/images |

O limite de lançamentos é opcional, padrão 8, mínimo 1 e máximo 24. Valor inválido retorna `400`;
catálogo vazio retorna `200` com `products: []`. O controller obtém o instante atual do `Clock` UTC injetado,
sem permitir que o cliente controle `referenceTime`, título ou janela selecionada.

### Admin Category/Product/Variant

| Método/URL | Permission |
|---|---|
| `POST /api/v1/admin/categories` | CATEGORY_CREATE |
| `PUT /api/v1/admin/categories/{id}` | CATEGORY_UPDATE |
| `PATCH /api/v1/admin/categories/{id}/status` | CATEGORY_ACTIVATE/DEACTIVATE |
| `POST /api/v1/admin/products` | PRODUCT_CREATE |
| `GET /api/v1/admin/products` e `/{id}` | CATALOG_READ |
| `PUT /api/v1/admin/products/{id}` | PRODUCT_UPDATE |
| `PATCH /api/v1/admin/products/{id}/status` | PRODUCT_ACTIVATE/DEACTIVATE |
| `PATCH /api/v1/admin/products/{id}/featured` | PRODUCT_UPDATE |
| `POST /api/v1/admin/products/{id}/variants` | VARIANT_MANAGE |
| `PUT /api/v1/admin/variants/{id}` | VARIANT_MANAGE |
| `PATCH /api/v1/admin/variants/{id}/status` | VARIANT_MANAGE |
| `GET /api/v1/admin/variants/by-sku/{sku}` | CATALOG_READ |

### Images

- `POST /api/v1/admin/products/{id}/images`;
- `POST /api/v1/admin/products/{id}/images/upload` (`multipart/form-data`, JPEG/PNG);
- `GET /api/v1/admin/products/{id}/images`;
- `PUT /api/v1/admin/products/{id}/images/{imageId}`;
- `PUT /api/v1/admin/products/{id}/images/order`;
- `PATCH /api/v1/admin/products/{id}/images/{imageId}/primary`;
- `DELETE /api/v1/admin/products/{id}/images/{imageId}`;

Todos mutáveis exigem IMAGE_MANAGE.

### Stock/movements

| Método/URL | Permission | Objetivo |
|---|---|---|
| `GET /api/v1/admin/stock` | STOCK_READ | visão consolidada, filtros e paginação server-side |
| `GET /api/v1/admin/stock/summary` | STOCK_READ | indicadores globais |
| `GET /api/v1/admin/stock/items/{variantId}` | STOCK_READ | detalhe consolidado da variante |
| `GET /api/v1/admin/stock/variants/{variantId}` | STOCK_READ | estado |
| `GET /api/v1/admin/stock/low` | STOCK_READ | baixo estoque |
| `GET /api/v1/admin/stock/movements` | STOCK_MOVEMENT_READ | histórico filtrável |
| `POST /api/v1/admin/stock/movements` | STOCK_ENTRY/STOCK_EXIT conforme tipo | ENTRY/RETURN/MANUAL_EXIT/DAMAGE |
| `POST /api/v1/admin/stock/adjustments` | STOCK_ADJUST | target + reason |
| `PATCH /api/v1/admin/stock/variants/{variantId}/minimum` | STOCK_ADJUST | mínimo com verificação de concorrência |

Movimentações administrativas recebem `requestId` idempotente e `expectedUpdatedAt`. Quantidades são sempre
positivas; o tipo define o sinal. Conflito de versão ou reutilização divergente da chave retorna `409`.

Reservar/consumir/liberar ONLINE e COUNTER_SALE não têm endpoint público genérico; são APIs internas.

### Labels

- `POST /api/v1/admin/variants/{variantId}/label` (LABEL_MANAGE);
- `GET /api/v1/admin/variants/{variantId}/label`;
- `GET /api/v1/admin/labels/{id}`;
- `GET /api/v1/admin/labels/by-code/{code}`;
- `GET /api/v1/admin/labels/by-barcode/{barcode}`;
- `PATCH /api/v1/admin/labels/{id}/status`;
- `GET /api/v1/admin/labels/{id}/print-data`.
- `GET /api/v1/admin/labels/print-data?labelId=...` (lote de até 100).

O barcode da etiqueta preserva o código interno `SF-*` e é renderizado em Code 128; o barcode cadastrado da variante
é retornado separadamente e nunca é substituído ou recalculado.

## 17. DTOs

Requests específicos: Create/UpdateCategory, Status; CreateProduct com variants, UpdateProduct, ProductStatus/Featured; Create/UpdateVariant; Add/Update/ReorderImage; StockMovementRequest, StockAdjustmentRequest, UpdateMinimumStockRequest; LabelStatus.

Responses públicos omitem cost, stock interno, inactive e audit. Admin responses podem incluir cost/stock conforme permission. Nunca entity JPA.

## 18. Repositories/transações/concorrência

Repositories internos por aggregate. Catalog query usa specifications/projections batch e evita N+1.

A consulta de lançamentos usa CTE recursiva para validar toda a hierarquia de Category, `EXISTS` sobre Variant/Stock
com `quantity - reserved_quantity > 0`, `LIMIT` e ordenação no PostgreSQL. A mesma instrução retorna a projeção
pública com variantes ativas, imagens e tags, agrupada pelo adapter sem consultas adicionais. Cada fallback executa
no máximo uma consulta e a próxima janela somente é tentada quando a anterior não retorna produto.

- Product edit usa optimistic version;
- category move bloqueia nós/cadeia ou advisory lock transacional e revalida;
- image primary/reorder bloqueia Product/conjunto;
- Stock mutável usa `PESSIMISTIC_WRITE`;
- multi-item ordena UUID;
- movement/reservation na mesma transação;
- unique constraints traduzidas para exceptions;
- nenhuma rede dentro de stock lock.

## 19. Segurança/auditoria

- público recebe apenas ativos;
- admin permissions conforme SECURITY.md;
- CUSTOMER tentando criar Product/alterar Stock recebe 403;
- cost nunca público;
- `createdBy` deriva de CurrentActor, não request;
- adjustment exige reason e AuditLog STOCK_ADJUSTED;
- price change/deactivation geram AuditLog;
- reservas de Order/Sales só por APIs internas permitidas.

## 20. Eventos

Publica ProductCreated/Activated/Deactivated e StockReserved/Released/Changed conforme EVENTS.md. StockChanged tem movementId e snapshots. Eventos depois do commit/registry; duplicatas suportadas.

## 21. Exceptions

Category/Product/Variant/Image/Stock/Reservation/Movement/Label possuem NotFound específicos. Conflitos: hierarchy cycle/name, inactive dependency, duplicate SKU/barcode/code, invalid price, insufficient stock, reservation mismatch/already terminal, invalid movement/adjustment, last variant, image primary/order. Mapear 400/404/409 sem SQL.

## 22. Banco e migrations

Schema/tabelas completos em DATABASE.md. Pontos obrigatórios:

- self-FK/category sibling indexes;
- price/cost checks;
- unique SKU/barcodes;
- partial unique primary image;
- stock checks;
- reservation uniques/status;
- immutable movement indexes;
- label sequence/uniques;
- `ddl-auto=validate`.
- índice parcial `ix_catalog_product_active_created_at` em `(created_at DESC, id ASC) WHERE active = TRUE`
  sustenta a seleção limitada de lançamentos sem duplicar os índices de busca existentes.

## 23. Testes

- hierarchy/cycles inclusive concorrente;
- price/effective price/BigDecimal;
- SKU/barcode unique concorrente;
- images order/primary;
- todos movimentos e snapshots;
- stock negative/reserved invariants;
- duas compras última unidade;
- reservation all-or-nothing/idempotent/mismatch/consume/release duplicate;
- CounterSale consume;
- Label generation/search/unique;
- CUSTOMER admin 403, OWNER adjustment/audit;
- public nunca retorna inactive/cost;
- repository/controller/integration/Testcontainers/Modulith/registry.
- lançamentos: limites exatos, fallback 7/30/90/latest, ordenação/desempate, filtros de publicação e
  vendabilidade, estoque reservado, deduplicação, limite REST, contrato público e ausência de N+1.

## 24. Decisões/evoluções

- Stock por Variant e reservation por referência.
- Movement é ledger auditável; Stock é estado atual.
- color/size texto agora, atributos configuráveis depois.
- upload JPEG/PNG validado por assinatura e tamanho, persistido em bucket S3 privado;
- leitura pública mediada por `GET /api/v1/catalog/image-content/{storageId}`;
- LocalStack simula a API S3 no Docker local, sem conexão com a AWS.
- Label por variante, sem serialização unitária.
- Futuro: depósitos, fornecedores, inventário, expiração de reserva, impressão, QR, busca avançada/cache, somente com requisito.

## 25. Diagrama de classes (Mermaid)

O diagrama abaixo é equivalente ao PlantUML da seção 13, mas em sintaxe Mermaid (renderiza direto no GitHub/GitLab e na maioria dos visualizadores de Markdown). Ele cobre as entidades de domínio (pasta `domain/`) e como elas se relacionam — é o mapa mental principal do módulo.

```mermaid
classDiagram
    class Category {
        +UUID id
        +String name
        +String description
        +Category parentCategory
        +boolean active
        +Instant createdAt
        +Instant updatedAt
        +boolean publiclyVisible()
        +moveTo(Category newParent)
        +activate()
        +deactivate()
    }

    class Product {
        +UUID id
        +Category category
        +String name
        +String description
        +String brand
        +BigDecimal price
        +BigDecimal promotionalPrice
        +boolean active
        +boolean featured
        +long version
        +Instant createdAt
        +Instant updatedAt
        +BigDecimal effectivePrice(UUID variantId)
        +boolean sellable(UUID variantId, Stock stock)
        +List~ProductVariant~ variants()
        +List~ProductImage~ images()
        +ProductVariant variant(UUID variantId)
    }

    class ProductVariant {
        +UUID id
        +String sku
        +String color
        +String size
        +String barcode
        +BigDecimal cost
        +BigDecimal price
        +boolean active
        +long version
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
        +Instant updatedAt
        +long availableQuantity()
        +boolean lowStock()
        +entry(...) StockMovement
        +reserve(...) StockMovement
        +releaseReservation(...) StockMovement
        +consumeReservation(...) StockMovement
        +consumeCounterSale(...) StockMovement
        +adjust(...) StockMovement
        +recordDamage(...) StockMovement
        +manualExit(...) StockMovement
        +returnStock(...) StockMovement
    }

    class StockMovement {
        +UUID id
        +UUID productVariantId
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
        +Instant createdAt
    }

    class StockMovementType {
        <<enumeration>>
        ENTRY
        ONLINE_SALE
        COUNTER_SALE
        RETURN
        MANUAL_EXIT
        DAMAGE
        ADJUSTMENT
        RESERVATION
        RESERVATION_RELEASE
    }

    class StockReservation {
        +UUID id
        +String referenceType
        +UUID referenceId
        +StockReservationStatus status
        +Instant createdAt
        +Instant consumedAt
        +Instant releasedAt
    }

    class StockReservationItem {
        +UUID id
        +UUID productVariantId
        +long quantity
    }

    class StockReservationStatus {
        <<enumeration>>
        RESERVED
        CONSUMED
        RELEASED
    }

    class Label {
        +UUID id
        +String code
        +String barcode
        +boolean active
        +Instant createdAt
    }

    Category "0..1" <-- "0..*" Category : parentCategory
    Category "1" <-- "0..*" Product : pertence a
    Product "1" *-- "1..*" ProductVariant : possui
    Product "1" *-- "0..*" ProductImage : possui
    ProductVariant "1" *-- "1" Stock : controla
    ProductVariant "1" -- "0..1" Label : identificada por
    Stock "1" ..> "0..*" StockMovement : gera
    StockMovement --> StockMovementType : tipo
    StockReservation "1" *-- "1..*" StockReservationItem : contém
    StockReservation --> StockReservationStatus : status
    ProductVariant "1" -- "0..*" StockReservationItem : reservada em
```

### Como ler este diagrama

- **Setas com losango cheio (`*--`)**: relação de "composição" — o filho não existe sem o pai (ex: uma `ProductVariant` não existe sem um `Product`).
- **Setas simples (`--`)**: associação — as classes se referenciam, mas uma pode existir de forma mais independente (ex: `Label` referencia uma `ProductVariant`, mas a ausência de label não invalida a variante).
- **Setas pontilhadas (`..>`)**: dependência de criação — `Stock` **gera** `StockMovement` como resultado de suas operações, mas não "contém" os movements como uma lista viva.
- Os números entre aspas (`"1"`, `"0..*"`, `"1..*"`) são a **cardinalidade** (quantos de um lado se relacionam com quantos do outro lado).

## 26. Glossário

Esta seção explica, em linguagem simples, os termos técnicos e siglas usados neste documento e no código do módulo. Ideal para consulta rápida enquanto você lê o restante do documento ou o código-fonte.

| Termo | Significado |
|---|---|
| **Monólito modular** | Aplicação que roda como um único processo/deploy, mas cujo código é organizado em módulos com fronteiras bem definidas (como se fossem "mini serviços" dentro do mesmo processo), evitando o custo operacional de microsserviços mas mantendo organização e baixo acoplamento. |
| **Spring Modulith** | Biblioteca do ecossistema Spring que verifica (inclusive em testes automatizados) se um módulo está respeitando as fronteiras definidas (ex: impedir que `order` acesse classes internas de `catalog`) e que ajuda a publicar/consumir eventos entre módulos. |
| **DDD (Domain-Driven Design)** | Abordagem de design de software que coloca as regras de negócio ("domínio") no centro do código, isolando-as de detalhes técnicos como banco de dados ou frameworks. |
| **Arquitetura Hexagonal (Ports & Adapters)** | Padrão arquitetural em que o núcleo do sistema (domínio + casos de uso) define **interfaces** (`ports`) para tudo que precisa do "mundo externo" (banco, storage, eventos), e implementações concretas (`adapters`) plugam nessas interfaces. Isso permite trocar, por exemplo, o banco de dados sem alterar as regras de negócio. |
| **Port** | Interface definida pela camada de aplicação (pasta `application/port/`) que descreve uma capacidade necessária (ex: "salvar um produto") sem dizer *como* isso é feito. |
| **Adapter** | Implementação concreta de um `port`, geralmente na camada de infraestrutura (pasta `infrastructure/`), que sabe *como* fazer (ex: `ProductRepositoryAdapter` usa Spring Data JPA/PostgreSQL). |
| **Entidade de domínio** | Classe Java "pura" (sem anotações de framework) que representa um conceito de negócio com identidade própria e regras internas (ex: `Product`, `Stock`). Fica na pasta `domain/`. |
| **Entidade JPA / `*Entity`** | Classe anotada com `@Entity` que representa a mesma informação, mas do ponto de vista do banco de dados relacional (mapeamento objeto-relacional). Fica na pasta `infrastructure/persistence/`. Nunca deve "vazar" para fora do módulo. |
| **DTO (Data Transfer Object)** | Objeto simples usado apenas para transportar dados entre camadas (ex: entre o Controller HTTP e o serviço de aplicação), sem regras de negócio. Neste módulo, geralmente implementado como `record` do Java. |
| **Record (Java)** | Tipo especial de classe do Java (desde o Java 16) que gera automaticamente construtor, getters, `equals`/`hashCode`/`toString` para campos imutáveis — muito usado aqui para DTOs, comandos, views e snapshots. |
| **Snapshot / View** | DTO imutável que representa uma "foto" de um dado em um momento (ex: `CatalogProductSnapshot`, `ProductView`), usado para não expor entidades internas para fora do módulo. |
| **Command** | DTO que representa a intenção de realizar uma ação (ex: `CreateProductCommand`, `ReservationCommand`), geralmente de entrada para um `ApplicationService`. |
| **Application Service (Serviço de Aplicação)** | Classe que orquestra um caso de uso: busca dados via `port`, aplica regras chamando métodos das entidades de domínio, e persiste o resultado. Não deve conter regra de negócio complexa (essa fica na entidade); apenas orquestra o fluxo. |
| **Controller (REST Controller)** | Classe anotada com `@RestController` que expõe endpoints HTTP, traduzindo requisições/JSON em chamadas para os `Application Service` e devolvendo respostas HTTP. |
| **API interna / API pública do módulo** | Interface (ex: `CatalogQueryApi`, `CatalogInventoryApi`) que outros módulos do mesmo monólito usam para conversar com o `catalog` **em memória**, sem passar por HTTP — diferente da API REST, que é usada por clientes externos (browser, app). |
| **Evento de domínio** | Objeto imutável publicado quando algo relevante acontece no domínio (ex: `ProductCreatedEvent`), permitindo que outros módulos reajam de forma assíncrona sem acoplamento direto. |
| **Outbox pattern** | Técnica que garante que um evento só seja realmente publicado se a transação de banco de dados que o originou foi confirmada (commit), evitando publicar eventos "fantasmas" de transações que falharam. |
| **Idempotência / operação idempotente** | Propriedade de uma operação que, se executada mais de uma vez com os mesmos dados, produz o mesmo resultado final sem efeitos colaterais duplicados (ex: repetir "reservar estoque" para o mesmo pedido não reserva duas vezes). |
| **SKU (Stock Keeping Unit)** | Código único que identifica uma variante específica de produto (ex: uma camiseta azul tamanho M tem um SKU diferente da mesma camiseta em tamanho G). |
| **Variante (ProductVariant)** | Uma combinação específica de atributos de um produto (cor + tamanho no MVP) que tem seu próprio SKU, preço opcional, custo e estoque próprio. |
| **Estoque físico (`quantity`)** | Quantidade real de itens existentes fisicamente, sem considerar reservas. |
| **Estoque reservado (`reservedQuantity`)** | Parte do estoque físico que já está comprometida com pedidos em andamento, mas ainda não foi efetivamente vendida/baixada. |
| **Estoque disponível (`availableQuantity`)** | `quantity - reservedQuantity`. É o que realmente pode ser vendido/reservado agora. |
| **Estoque mínimo (`minimumStock`)** | Limite configurado abaixo do qual o sistema considera o item em "baixo estoque" (`lowStock`). |
| **Reserva de estoque (StockReservation)** | Registro que "trava" uma quantidade de estoque em nome de uma referência externa (ex: um pedido/Order), para garantir que o item não seja vendido duas vezes enquanto o pagamento/checkout está em andamento. |
| **Consumir uma reserva** | Transformar uma reserva em uma baixa definitiva de estoque (ex: quando o pagamento é aprovado), reduzindo tanto o físico quanto o reservado. |
| **Liberar uma reserva** | Cancelar uma reserva sem baixar o estoque físico (ex: quando o pedido é cancelado antes do pagamento), devolvendo a quantidade reservada para "disponível". |
| **Movimentação de estoque (StockMovement)** | Registro **imutável** (não pode ser editado nem apagado) de toda alteração de estoque, guardando o "antes" e o "depois" — funciona como um livro-razão (ledger) para auditoria. |
| **Append-only** | Característica de uma estrutura de dados em que só se pode adicionar novos registros, nunca alterar ou remover os existentes (usada em `StockMovement`). |
| **Ledger (livro-razão)** | Termo emprestado da contabilidade: um histórico completo e imutável de todas as transações/alterações, permitindo reconstruir o estado atual a partir do histórico. |
| **Optimistic locking (trava otimista) / `version`** | Estratégia de controle de concorrência em que cada registro tem um número de versão; ao salvar, o sistema verifica se a versão não mudou desde a leitura — se mudou, rejeita a gravação (evita que duas edições simultâneas se sobrescrevam silenciosamente). |
| **Pessimistic locking (`PESSIMISTIC_WRITE`)** | Estratégia de controle de concorrência em que o banco de dados trava a linha (registro) durante a transação, impedindo que outra transação simultânea leia/altere o mesmo dado até a primeira terminar. Usado no `Stock` para evitar vender a "última unidade" duas vezes ao mesmo tempo. |
| **Deadlock** | Situação em que duas transações ficam bloqueadas esperando uma pela outra indefinidamente. Evitado aqui ao sempre travar múltiplos registros de `Stock` em uma ordem consistente (ordenando os UUIDs). |
| **Label** | Etiqueta física/lógica de uma variante, com um código único (ex: `SF-00001234`) e um código de barras, usada para identificação física do produto (ex: na hora de vender no balcão). |
| **Reporting** | Módulo do sistema responsável por relatórios/indicadores; consome dados do Catalog só por eventos ou por consultas públicas de leitura (nunca acessa o banco do Catalog diretamente). |
| **Storefront** | A vitrine pública do e-commerce (o site que o cliente final vê), que consome apenas os endpoints públicos do Catalog. |
| **New Arrivals (Lançamentos)** | Funcionalidade que lista os produtos mais recentes e vendáveis, com uma "janela" de tempo que se expande (7 → 30 → 90 dias → mais recentes) apenas se não houver produtos suficientes na janela menor. |
| **Flyway** | Ferramenta de *migrations* (versionamento de esquema de banco de dados) usada para criar/alterar tabelas de forma controlada e versionada. |
| **`ddl-auto=validate`** | Configuração do Hibernate/JPA que faz o sistema apenas **validar** se o schema do banco bate com as entidades mapeadas, sem gerar/alterar tabelas automaticamente (a criação/alteração real é feita pelo Flyway). |
| **N+1 (problema de consultas N+1)** | Problema de performance em que, ao buscar uma lista de N registros, o sistema dispara mais uma consulta separada para cada item relacionado (gerando N+1 consultas ao banco), em vez de buscar tudo de forma otimizada em poucas consultas. |
| **CTE recursiva** | "Common Table Expression" recursiva — um tipo de consulta SQL usada para percorrer estruturas hierárquicas (como a árvore de categorias) em uma única query. |
| **Correlation ID (correlationId)** | Identificador único que acompanha uma operação/requisição através de várias chamadas e módulos, usado para rastrear/logar toda a jornada de uma ação distribuída para fins de auditoria e depuração. |
| **Actor / actorId** | Identificador do usuário/sistema que realizou uma ação (ex: quem fez o ajuste de estoque), usado para auditoria — nunca é confiável vindo direto do corpo da requisição, é derivado do contexto de segurança autenticado. |
| **AuditLog** | Registro de auditoria de ações sensíveis (ex: ajuste manual de estoque, mudança de preço, desativação de produto), guardado para rastreabilidade. |
| **403 Forbidden** | Código de status HTTP retornado quando o usuário está autenticado, mas não tem permissão para realizar aquela ação (ex: um cliente comum tentando criar um produto). |
| **404 Not Found** | Código de status HTTP retornado quando o recurso solicitado (ex: um produto com aquele ID) não existe. |
| **409 Conflict** | Código de status HTTP retornado quando a operação conflita com o estado atual dos dados (ex: SKU duplicado, tentativa de reservar mais estoque do que o disponível, edição concorrente com versão desatualizada). |
| **S3 / LocalStack** | S3 é o serviço de armazenamento de objetos (arquivos) da AWS, usado aqui para guardar as imagens de produto. LocalStack é uma ferramenta que simula a API do S3 localmente (em Docker), sem precisar de uma conta AWS real, usada em ambiente de desenvolvimento. |
| **Javadoc** | Convenção/ferramenta oficial do Java para documentar código-fonte usando comentários especiais (`/** ... */`) com tags como `@param`, `@return` e `@throws`, que podem gerar documentação HTML navegável a partir do próprio código. |
