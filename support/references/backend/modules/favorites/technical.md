# Favorites Module — Technical Documentation

> **Classificação documental:** SUPPORT / REFERENCE / NEEDS REVIEW. Este arquivo é útil para compreender o desenho anterior, mas não substitui código/migrations/testes como evidência do implementado nem requisitos/ADRs como baseline-alvo.

## 1. Objetivo

O módulo `favorites` mantém a lista pessoal de produtos favoritos do CUSTOMER autenticado. Ele registra somente a relação entre cliente e produto, consulta o estado comercial atual no módulo `catalog` e fornece contratos próprios para a página “Seus favoritos” e para o coração exibido nos Product Cards.

O nome apresentado em toda interface e comunicação é **Favoritos**. `wishlist` não deve aparecer no texto destinado à cliente.

## 2. Escopo e não escopo

### Incluído

- adicionar produto aos favoritos de forma idempotente;
- remover produto dos favoritos de forma idempotente;
- listar favoritos do cliente autenticado com paginação;
- consultar em lote quais produtos de uma vitrine estão favoritados;
- preservar a preferência quando o produto fica sem estoque ou é desativado;
- hidratar os produtos em lote com dados públicos atuais do Catálogo;
- ownership obrigatório por `customerId` derivado da sessão;
- concorrência e unicidade de um produto por cliente;
- estados de apresentação AVAILABLE, OUT_OF_STOCK e UNAVAILABLE.

### Não incluído

- produtos, variantes, preço, imagem ou estoque canônicos;
- reserva de estoque ou garantia de disponibilidade futura;
- favoritos anônimos no backend;
- sincronização/merge de armazenamento local antes do login no MVP;
- favorito por variante, cor ou tamanho no MVP;
- pastas, múltiplas listas ou compartilhamento público;
- alertas de reposição ou redução de preço;
- recomendação personalizada;
- ranking/analytics administrativo de produtos favoritados;
- consulta administrativa dos favoritos individuais de clientes;
- dependência direta de repositories, entities ou tabelas de Customer/Catalog.

## 3. Arquitetura

```text
com.spacefit.favorites
├── domain
│   └── favorite
├── application
│   ├── command
│   ├── query
│   └── port
├── infrastructure
│   └── persistence
└── api
    └── selfservice
```

Dependências síncronas permitidas:

- `catalog`: validar Product e obter projeções públicas atuais em lote;
- `shared`: Clock, CurrentActor/correlation e erros técnicos;
- nenhuma dependência síncrona de `customer` ou `identity`.

O `customerId` confiável já vem do principal autenticado. `favorites` não consulta User, CustomerRepository ou dados de perfil.

O módulo `catalog` nunca depende de `favorites`. Product Cards consultam os dois contratos separadamente no frontend, evitando ciclo Catalog ↔ Favorites.

## 4. Favorite

`Favorite` é o aggregate simples que representa a preferência persistida.

| Atributo | Tipo | Obrigatório | Regra |
|---|---|:---:|---|
| `id` | UUID | sim | PK opaca |
| `customerId` | UUID | sim | referência externa derivada da sessão |
| `productId` | UUID | sim | referência externa do Catalog |
| `createdAt` | Instant | sim | UTC, instante em que foi favoritado |

Constraints:

```text
UNIQUE(customer_id, product_id)
```

Não há `active`, `updatedAt` ou version no MVP. A existência da linha representa o favorito; remover apaga somente essa preferência. Como a operação não altera verdade financeira nem histórico comercial, não é necessário manter registros inativos.

## 5. Regras de negócio

1. Um Customer pode favoritar cada Product no máximo uma vez.
2. Favorito é criado no nível de Product, não de ProductVariant.
3. Adicionar novamente o mesmo Product retorna o favorito atual sem duplicar linha.
4. Remover um favorito inexistente retorna sucesso idempotente.
5. Para adicionar, o Product precisa existir e estar publicamente ativo.
6. Produto ativo sem estoque pode ser favoritado.
7. Favoritar nunca reserva, reduz ou promete estoque.
8. Preço, promoção, imagem e disponibilidade não são persistidos em Favorite.
9. A listagem sempre usa dados atuais do Catálogo.
10. Produto ativo com nenhuma variante vendável recebe `OUT_OF_STOCK`.
11. Produto removido logicamente/inativo recebe `UNAVAILABLE`.
12. A relação indisponível não é apagada automaticamente; se o produto for reativado, volta a aparecer com seus dados atuais.
13. A cliente pode remover um favorito indisponível usando seu `productId`.
14. `customerId` nunca é aceito em path, query ou body público.
15. Listagem é ordenada por `createdAt DESC`, depois `id ASC`.
16. Falha técnica ao consultar Catalog não transforma produtos em UNAVAILABLE nem retorna lista vazia enganosa; retorna erro temporário padronizado.

## 6. Estado comercial do favorito

`FavoriteAvailabilityStatus` é uma projeção de leitura, não estado persistido:

| Status | Regra |
|---|---|
| `AVAILABLE` | Product publicamente ativo e com ao menos uma variante ativa vendável |
| `OUT_OF_STOCK` | Product publicamente ativo, mas sem variante ativa com `availableQuantity > 0` |
| `UNAVAILABLE` | Product inexistente para consulta pública, inativo ou com categoria/ancestral inativo |

Disponibilidade vendável continua definida pelo Catálogo:

```text
availableQuantity = quantity - reservedQuantity
```

Favorites recebe somente o status/projeção pública necessário. Não recebe custo, estoque físico ou quantidade reservada.

## 7. Relacionamentos

```text
Customer 1 ---- 0..* Favorite [customerId externo]
Product  1 ---- 0..* Favorite [productId externo]
```

Não existem relacionamentos JPA ou FKs cross-schema. A integridade externa é validada por API pública na criação e reconciliada na leitura.

## 8. UML

```plantuml
@startuml
title Favorites Module

class Favorite <<Aggregate>> {
  id: UUID
  customerId: UUID
  productId: UUID
  createdAt: Instant
}

enum FavoriteAvailabilityStatus {
  AVAILABLE
  OUT_OF_STOCK
  UNAVAILABLE
}

class Customer <<External>>
class Product <<External>>

Customer "1" ..> "0..*" Favorite : customerId
Product "1" ..> "0..*" Favorite : productId
Favorite ..> FavoriteAvailabilityStatus : projected
@enduml
```

## 9. Casos de uso

- `AddFavorite`;
- `RemoveFavorite`;
- `ListOwnFavorites`;
- `LookupOwnFavoriteStatus`;
- `CountOwnFavorites` opcional quando houver badge real na navegação.

Não criar serviço genérico CRUD ou operação toggle. Um toggle não é idempotente em retries e duas abas podem produzir o resultado contrário ao pretendido. A API usa comandos explícitos PUT e DELETE.

## 10. API pública interna consumida

Favorites usa `CatalogQueryApi` ou named interface pública equivalente com operações em lote:

```text
getProductsForFavorites(productIds) -> List<FavoriteCatalogProductView>
getProductForFavorite(productId) -> FavoriteCatalogProductView
```

`FavoriteCatalogProductView` deve conter apenas:

- productId;
- active/publiclyVisible;
- nome, preço efetivo, imagem principal e informações públicas necessárias ao Product Card;
- disponibilidade pública agregada ou `sellable`;
- nenhuma entity, repository, cost, quantity física ou reservedQuantity.

Regras:

- validação de add pode usar consulta individual;
- listagem pagina primeiro as relações Favorites e hidrata os productIds da página em uma única chamada batch;
- resposta do Catálogo é indexada por productId;
- ausência de projeção para um ID persistido gera status UNAVAILABLE;
- nenhum consumidor acessa repository/entity do outro módulo.

Favorites não precisa expor API Java pública no MVP. Sua saída é REST autenticada. Uma interface interna só deve surgir quando houver consumidor real.

## 11. REST API

Todos os endpoints exigem CUSTOMER autenticado, `FAVORITE_MANAGE_OWN` e ownership derivado da sessão.

| Método/URL | Objetivo | Códigos |
|---|---|---|
| `GET /api/v1/customers/me/favorites?page=0&size=20` | listar favoritos próprios | `200`, `400`, `401`, `403`, `503` |
| `PUT /api/v1/customers/me/favorites/{productId}` | garantir produto favoritado | `200`, `400`, `401`, `403`, `404` |
| `DELETE /api/v1/customers/me/favorites/{productId}` | garantir produto removido | `204`, `400`, `401`, `403` |
| `GET /api/v1/customers/me/favorites/status?productIds=...` | lookup em lote para Product Cards | `200`, `400`, `401`, `403` |

### Paginação

- `page` inicia em zero;
- `size` padrão 20;
- `size` mínimo 1 e máximo 50;
- ordenação fixa `createdAt DESC`, `id ASC` no MVP;
- `totalElements` inclui relações cujo produto esteja UNAVAILABLE.

### Lookup em lote

- aceita no máximo 50 UUIDs distintos;
- lista vazia retorna conjunto vazio;
- duplicatas são normalizadas sem alterar o resultado;
- retorna somente IDs recebidos que pertencem aos favoritos do cliente;
- não consulta o Catálogo, porque responde apenas se a relação existe;
- não retorna customerId.

Exemplo:

```json
{
  "favoriteProductIds": [
    "78296e4f-9800-4c34-b61a-94c5ffb47635"
  ]
}
```

PUT retorna o estado atual tanto na criação quanto no retry:

```json
{
  "id": "5afec02a-c680-4ad8-9ee9-b89f63dd1131",
  "productId": "78296e4f-9800-4c34-b61a-94c5ffb47635",
  "favoritedAt": "2026-09-08T15:30:00Z"
}
```

Não criar endpoint administrativo para listar preferências individuais.

## 12. DTOs

### `FavoriteResponse`

- id;
- productId;
- favoritedAt.

### `FavoriteItemResponse`

- id;
- productId;
- favoritedAt;
- availabilityStatus;
- product?, presente para AVAILABLE/OUT_OF_STOCK;
- product null para UNAVAILABLE.

### `FavoriteListResponse`

- content[];
- page;
- size;
- totalElements;
- totalPages.

Pode reutilizar o `PageResponse` compartilhado se o contrato atual comportar `FavoriteItemResponse` sem perder tipagem.

### `FavoriteStatusResponse`

- favoriteProductIds[].

Requests não aceitam customerId, price, stock, availability, active, createdAt ou campos de Product.

## 13. Repositories, transações e concorrência

`FavoriteRepository` é interno e oferece no mínimo:

- find by customerId/productId;
- exists by customerId/productId;
- save;
- delete by customerId/productId;
- page by customerId ordered by createdAt/id;
- find favorited product IDs by customerId and requested IDs.

Regras transacionais:

- PUT consulta Product ativo antes de persistir;
- corrida de dois PUTs é resolvida pela unique `(customer_id,product_id)`;
- violação unique compatível retorna o registro existente, não 500/409;
- DELETE é idempotente e não exige consulta ao Catalog;
- GET pagina relações antes de hidratar produtos em batch;
- repository sempre inclui `customerId` nos predicados públicos;
- não manter lock enquanto realiza chamada externa. No monólito modular, a consulta Java ao Catálogo ocorre antes da tentativa final de insert;
- nenhuma transação distribuída é necessária: desativação posterior do Product é tratada na leitura.

## 14. Segurança, privacidade e cache

- `customerId` deriva de AuthenticatedIdentity/CurrentCustomer, nunca do request;
- sessão autenticada precisa possuir customerId ativo;
- outro cliente não consegue consultar, inserir ou remover favoritos alheios;
- lookup sempre restringe por customerId antes de retornar IDs;
- endpoints usam `Cache-Control: private, no-store`;
- mutações por cookie exigem CSRF;
- permission `FAVORITE_MANAGE_OWN` é concedida a CUSTOMER;
- OWNER sem perfil Customer não recebe acesso administrativo aos favoritos;
- IDs são opacos e validação não confirma preferências de outra pessoa;
- logs não registram listas completas de productIds associadas a customerId;
- adicionar/remover favorito não gera AuditLog administrativo de Identity no MVP;
- métricas podem contar sucesso/falha agregados sem customerId/productId como tags;
- não criar API de exportação de preferências sem revisão LGPD/privacidade.

## 15. Falhas e comportamento degradado

- falha ao adicionar por Product inexistente/inativo retorna 404 público;
- indisponibilidade técnica do Catalog na criação/listagem retorna `503 CATALOG_UNAVAILABLE` ou erro padronizado equivalente;
- não classificar falha técnica como UNAVAILABLE;
- listagem não retorna cache compartilhado nem dados de outro cliente;
- uma relação órfã/inativa válida para o cliente aparece como UNAVAILABLE e continua removível;
- frontend pode manter catálogo navegável quando Favoritos falhar, conforme o design system, mas deve informar que o estado do coração não pôde ser carregado.

## 16. Eventos

Nenhum evento externo é necessário no MVP.

- não publicar `FavoriteAdded`/`FavoriteRemoved` sem consumidor real;
- não consumir ProductActivated/ProductDeactivated para duplicar estado do Catálogo;
- reidratação em leitura mantém o estado comercial atual;
- se Reporting/Recommendation precisar de agregados no futuro, criar eventos versionados com eventId/correlationId e sem dados pessoais desnecessários;
- exclusão/anonimização futura de Customer exigirá política LGPD e contrato explícito, não acesso ao CustomerRepository.

## 17. Exceptions

- `FavoriteProductNotFoundException` → 404 quando o Product não pode ser favoritado;
- `FavoriteCustomerContextRequiredException` → 401/403 conforme contexto;
- `InvalidFavoriteProductIdException` → 400;
- `InvalidFavoritePaginationException` → 400;
- `FavoriteLookupLimitExceededException` → 400;
- `FavoriteCatalogUnavailableException` → 503;
- unique concorrente compatível não vira exception pública;
- DELETE ausente não gera NotFound.

Erros nunca expõem SQL, schema, customerId de outra pessoa ou estado interno do Catálogo.

## 18. Banco e migrations

Schema proprietário: `favorites`.

Tabela:

| Tabela | Colunas | Constraints/índices essenciais |
|---|---|---|
| `favorites.favorite` | id, customer_id, product_id, created_at | PK; unique customer/product; índices customer/created/id e product; sem FK cross-module |

Requisitos:

- migration Flyway em `db/migration/favorites`;
- versão global única;
- PK UUID;
- `created_at TIMESTAMPTZ NOT NULL`;
- constraints e índices nomeados;
- nenhuma FK para `customer.customer` ou `catalog.product`;
- nenhuma cópia de nome, preço, imagem, status ou estoque;
- nenhuma seed de favoritos demonstrativos;
- `ddl-auto=validate`;
- atualizar `docs/03-architecture/data-model.md` antes da conclusão.

Índice recomendado para paginação estável:

```text
(customer_id, created_at DESC, id ASC)
```

## 19. Testes

### Domain/application

- criar Favorite válido;
- rejeitar IDs nulos;
- PUT repetido retorna o mesmo favorito;
- dois PUTs concorrentes criam uma linha;
- DELETE existente/inexistente retorna sucesso;
- produto ativo com estoque é AVAILABLE;
- produto ativo sem estoque é OUT_OF_STOCK e pode ser favoritado;
- produto desativado depois do favorito fica UNAVAILABLE sem apagar relação;
- produto reativado volta a ser hidratado;
- preço/imagem atualizados aparecem sem alterar Favorite;
- paginação/ordenação determinística;
- falha Catalog retorna 503, não lista vazia.

### API/security

- endpoint exige autenticação e FAVORITE_MANAGE_OWN;
- customerId sempre vem da sessão;
- Customer A não consulta/remove Favorite B;
- Product inexistente/inativo no PUT retorna 404;
- lookup retorna somente interseção própria;
- lookup limita 50 e normaliza duplicatas;
- size fora de 1..50 retorna 400;
- requests não aceitam mass assignment;
- CSRF exigido em PUT/DELETE;
- response/cache não vaza customerId ou dados internos;
- não existe endpoint admin de favoritos individuais.

### Integration

- migration PostgreSQL/Testcontainers;
- unique concorrente real;
- repository sempre filtra ownership;
- hidratação Catalog em uma chamada batch por página;
- ausência de N+1;
- nenhum repository/entity/FK cross-module;
- testes Spring Modulith;
- contratos TypeScript/API client;
- comportamento dos Product Cards, página e estado vazio desktop/mobile.

## 20. Decisões e evoluções

- módulo técnico `favorites`; nome de interface sempre “Favoritos”;
- relação no nível de Product para coincidir com Product Card e permitir escolher variante depois;
- favorito não implica disponibilidade nem reserva;
- dados comerciais são atuais e vêm do Catálogo;
- item sem estoque permanece visível como OUT_OF_STOCK;
- item desativado permanece removível como UNAVAILABLE;
- PUT/DELETE explícitos substituem toggle não idempotente;
- sem painel administrativo de preferências individuais no MVP;
- futuro: armazenamento local anônimo e merge após login, múltiplas listas, compartilhamento, alertas de reposição/preço e agregados anônimos, somente com requisito, consentimento e revisão de privacidade;
- antes de implementar, atualizar MODULES.md, DATABASE.md e SECURITY.md com ownership, schema, permission e matriz de dependências definitivos.
