# Catalog Module — Technical Documentation

## 1. Objetivo

O módulo `catalog` é a fonte de verdade para catálogo comercial, identificação de variantes e estoque auditável. Ele atende storefront, checkout, venda balcão e operação administrativa através de APIs distintas, sem permitir que outros módulos acessem seus repositories.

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
