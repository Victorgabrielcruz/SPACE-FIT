# Módulo Cart — Especificação Técnica Detalhada

> **Classificação documental:** SUPPORT / REFERENCE / DUPLICATED. Material didático complementar; não é fonte canônica independente.

Este documento explica o módulo `cart` do backend Space Fit desde a entrada HTTP até o banco de dados. O público principal é quem ainda não conhece o projeto e precisa entender, diagnosticar e alterar o módulo com segurança.

> Documento curto de referência: [`technical.md`](./technical.md). Em caso de divergência, confirme o comportamento no código e nos testes.

## Sumário

1. [Visão geral](#1-visão-geral)
2. [Limites e responsabilidades](#2-limites-e-responsabilidades)
3. [Onde o código vive](#3-onde-o-código-vive)
4. [Arquitetura em camadas](#4-arquitetura-em-camadas)
5. [Modelo de domínio](#5-modelo-de-domínio)
6. [Diagrama de classes](#6-diagrama-de-classes)
7. [Passeio pelos pacotes](#7-passeio-pelos-pacotes)
8. [Fluxos passo a passo](#8-fluxos-passo-a-passo)
9. [Integração de checkout](#9-integração-de-checkout)
10. [API REST](#10-api-rest)
11. [Persistência e banco](#11-persistência-e-banco)
12. [Transações e concorrência](#12-transações-e-concorrência)
13. [Segurança](#13-segurança)
14. [Erros](#14-erros)
15. [Testes e manutenção](#15-testes-e-manutenção)
16. [Glossário](#16-glossário)

## 1. Visão geral

O Cart registra a intenção de compra do cliente autenticado. Ele mantém quais variantes foram escolhidas e em qual quantidade, mas consulta o Catalog para apresentar nome, imagem, preço e disponibilidade atuais.

As funcionalidades são:

- obter ou criar o carrinho ativo do cliente;
- adicionar uma variante e incrementar uma linha já existente;
- substituir a quantidade de um item;
- remover um item ou esvaziar o carrinho;
- calcular subtotal informativo com preço oficial atual;
- fornecer uma seleção versionada ao checkout;
- converter uma seleção em pedido;
- preservar itens não selecionados em um novo carrinho ativo.

Adicionar um produto **não reserva estoque** e não fixa preço. O checkout deve revalidar condições comerciais antes de criar o pedido.

## 2. Limites e responsabilidades

### 2.1 O que pertence ao Cart

- identidade e proprietário do carrinho;
- estado `ACTIVE` ou `CONVERTED`;
- variantes e quantidades;
- regras de alteração e seleção;
- vínculo do carrinho convertido com o pedido;
- controle de concorrência e persistência atômica da conversão;
- endpoints do próprio carrinho;
- contrato Java síncrono consumido pelo checkout.

### 2.2 O que não pertence ao Cart

- autenticar usuários: isso pertence ao Identity;
- dados cadastrais do cliente: pertencem ao Customer;
- nome, SKU, imagem, preço e estoque: pertencem ao Catalog;
- reserva ou baixa de estoque;
- cupom, frete, pagamento ou criação de pedido;
- carrinho anônimo e união de carrinhos de sessões diferentes;
- seleção persistida por checkbox.

`customerId`, `productVariantId` e `convertedOrderId` são referências externas por identificador. O Cart não cria chaves estrangeiras para tabelas de outros módulos, preservando o isolamento do monólito modular.

## 3. Onde o código vive

```text
code/back/spacefit/src/main/java/com/spacefit/cart
├── CartCheckoutApi.java             fronteira pública para Order
├── CartSnapshot.java                fotografia versionada da seleção
├── CartSnapshotItem.java            linha dessa fotografia
├── api/                              adaptador HTTP e tratamento de erros
├── application/                      casos de uso e modelos de leitura
│   ├── model/                        CartView e CartItemView
│   └── port/                         portas de persistência e geração de IDs
├── domain/
│   └── cart/                         agregado, entidade, value object e exceções
├── infrastructure/
│   ├── config/                       composição de dependências
│   └── persistence/                  JPA, mapeamento, locks e constraints
└── event/                            política: nenhum evento público no MVP
```

Outros pontos importantes:

```text
src/main/resources/db/migration/cart/  migrations Flyway
src/test/java/com/spacefit/cart/       testes unitários, integração e arquitetura
docs/cart/TECHNICAL.md                 referência resumida
```

## 4. Arquitetura em camadas

O módulo aplica uma arquitetura hexagonal: as regras centrais não conhecem HTTP nem JPA; a aplicação depende de portas; a infraestrutura implementa essas portas.

```mermaid
flowchart LR
    Client[Storefront] --> HTTP[CartController]
    HTTP --> App[CartApplicationService]
    App --> Domain[Cart / CartItem / CartQuantity]
    App --> RepoPort[CartRepository]
    RepoPort --> Adapter[CartRepositoryAdapter]
    Adapter --> JPA[SpringDataCartRepository]
    JPA --> DB[(schema cart)]
    App --> Catalog[CatalogQueryApi]
    Identity[CurrentCustomer] --> HTTP
    Order[Order / checkout] --> Checkout[CartCheckoutApi]
    Checkout --> App
```

Direção permitida das dependências:

1. `api` chama `application`;
2. `application` chama `domain` e interfaces públicas autorizadas;
3. `infrastructure` implementa portas da aplicação;
4. `domain` não conhece Spring, banco, HTTP ou outros módulos.

## 5. Modelo de domínio

### 5.1 `Cart`: raiz do agregado

Somente o `Cart` deve coordenar mudanças na coleção de itens. Isso impede que uma camada externa quebre invariantes.

| Campo | Significado | Invariante |
|---|---|---|
| `id` | identidade do carrinho | obrigatório e imutável |
| `customerId` | proprietário | obrigatório e imutável |
| `status` | fase do ciclo de vida | `ACTIVE` ou `CONVERTED` |
| `convertedOrderId` | pedido originado | nulo em ativo; obrigatório em convertido |
| `createdAt` | criação em UTC | obrigatório |
| `updatedAt` | última mutação | nunca anterior a `createdAt` |
| `version` | versão de concorrência | nunca negativa |
| `items` | itens do agregado | IDs e variantes únicos; mesmo `cartId` |

Principais operações:

- `create`: abre carrinho ativo vazio;
- `restore`: reconstitui o estado do banco e revalida invariantes;
- `addItem`: cria linha ou incrementa a variante existente;
- `changeQuantity`: altera a quantidade absoluta;
- `removeItem` e `clear`: removem conteúdo;
- `checkoutSelection`: valida e ordena uma seleção;
- `splitAndConvert`: converte a seleção e cria o sucessor quando necessário;
- `convert`: fecha o carrinho de forma idempotente para o mesmo pedido.

### 5.2 `CartItem`: entidade filha

O item possui identidade própria, mas só faz sentido dentro do agregado. Armazena `productVariantId` e `CartQuantity`; preço e apresentação são deliberadamente externos.

Uma alteração só atualiza `updatedAt` quando o valor realmente muda. O relógio não pode retroceder.

### 5.3 `CartQuantity`: objeto de valor

Garante quantidade positiva e menor ou igual ao limite configurado por `spacefit.cart.maximum-item-quantity`, cujo padrão é `99`. `plus` usa `Math.addExact`, impedindo overflow silencioso.

Quantidade zero não significa remoção. O consumidor deve usar `DELETE`, deixando o contrato explícito.

### 5.4 Ciclo de vida

```mermaid
stateDiagram-v2
    [*] --> ACTIVE: criação preguiçosa
    ACTIVE --> ACTIVE: adicionar / alterar / remover / limpar
    ACTIVE --> CONVERTED: converter seleção
    CONVERTED --> CONVERTED: repetição com mesmo pedido e seleção
    CONVERTED --> [*]
```

Não existe transição de `CONVERTED` para `ACTIVE`. Em checkout parcial, outro agregado `ACTIVE` é criado.

## 6. Diagrama de classes

```mermaid
classDiagram
    class CartCheckoutApi {
      <<interface pública>>
      +getCheckoutSnapshot(customerId, selectedIds) CartSnapshot
      +convertSelection(customerId, cartId, version, orderId, selectedIds)
    }
    class CartApplicationService {
      +getCart(customerId) CartView
      +addItem(customerId, variantId, quantity) CartView
      +changeItemQuantity(customerId, itemId, quantity) CartView
      +removeItem(customerId, itemId)
      +clear(customerId)
    }
    class Cart {
      <<aggregate root>>
      -UUID id
      -UUID customerId
      -CartStatus status
      -UUID convertedOrderId
      -long version
      -List~CartItem~ items
      +addItem(... ) CartItem
      +changeQuantity(... ) CartItem
      +checkoutSelection(... ) List~CartItem~
      +splitAndConvert(... ) Optional~Cart~
    }
    class CartItem {
      <<entity>>
      -UUID id
      -UUID cartId
      -UUID productVariantId
      -CartQuantity quantity
    }
    class CartQuantity {
      <<value object>>
      +int value
      +int limit
      +plus(increment) CartQuantity
    }
    class CartStatus {
      <<enumeration>>
      ACTIVE
      CONVERTED
    }
    class CartRepository {
      <<port>>
      +findActiveByCustomerId(...)
      +findActiveByCustomerIdForUpdate(...)
      +save(cart) Cart
      +saveConversion(converted, successor)
    }
    class CartRepositoryAdapter { <<adapter JPA>> }
    class CartEntity { <<JPA entity>> }
    class CartItemEntity { <<JPA entity>> }
    class CatalogQueryApi { <<módulo Catalog>> }
    class CartView
    class CartSnapshot
    class CartSnapshotItem

    CartCheckoutApi <|.. CartApplicationService
    CartApplicationService --> CartRepository
    CartApplicationService --> CatalogQueryApi
    CartApplicationService --> Cart
    CartApplicationService --> CartView
    CartApplicationService --> CartSnapshot
    Cart "1" *-- "0..*" CartItem
    Cart --> CartStatus
    CartItem --> CartQuantity
    CartSnapshot "1" *-- "1..*" CartSnapshotItem
    CartRepository <|.. CartRepositoryAdapter
    CartRepositoryAdapter --> CartEntity
    CartEntity "1" *-- "0..*" CartItemEntity
```

## 7. Passeio pelos pacotes

### 7.1 API

`CartController` extrai o cliente de `CurrentCustomer`, nunca do corpo ou da URL. Valida DTOs, chama o serviço e marca respostas com `Cache-Control: no-store`.

`CartExceptionHandler` transforma exceções em `ApiErrorResponse`, adiciona `X-Correlation-ID` e impede que detalhes internos ou dados de outro cliente vazem.

Os DTOs rejeitam campos desconhecidos. Portanto, o cliente não consegue enviar preço, subtotal, proprietário, status ou versão arbitrária por mass assignment.

### 7.2 Aplicação

`CartApplicationService` define a fronteira transacional. Ele valida IDs, obtém locks, consulta o Catalog em lote, chama o domínio e persiste.

`CartViewMapper` calcula `lineTotal = unitPrice × quantity` e soma o subtotal em `BRL`, sempre com duas casas decimais e sem arredondamento implícito.

`CartRepository` e `CartIdGenerator` são portas. Elas permitem testar aplicação e domínio sem acoplar regras ao JPA ou a UUID aleatório.

### 7.3 Domínio

Contém as regras que devem continuar válidas independentemente do protocolo de entrada. Exceções de validação representam dados inválidos; exceções de conflito representam uma operação incompatível com o estado atual.

### 7.4 Infraestrutura

`CartInfrastructureConfiguration` cria relógio UTC, gerador UUID e serviço. `CartRepositoryAdapter` coordena entidades JPA, flush e tradução de conflitos. `CartPersistenceMapper` restaura o agregado, reaplicando as regras.

## 8. Fluxos passo a passo

### 8.1 Obter ou criar (`GET /api/v1/cart`)

1. Spring Security verifica `CART_MANAGE_OWN`.
2. O controller resolve `customerId` da sessão.
3. O serviço procura um carrinho `ACTIVE`.
4. Se não existir, cria e salva um carrinho vazio.
5. Para carrinho com itens, envia todas as variantes ao Catalog em uma única chamada.
6. Valida se a resposta contém exatamente as variantes solicitadas.
7. O mapper calcula linhas e subtotal.
8. A API devolve `200`, versão e `no-store`.

A criação é preguiçosa: não é necessário criar carrinho no cadastro do cliente.

### 8.2 Adicionar item

1. Valida cliente, variante e quantidade.
2. Busca o ativo com bloqueio pessimista; se ausente, cria em memória.
3. Calcula a quantidade proposta, considerando uma linha existente.
4. Cota todas as variantes e exige que a adicionada esteja `sellable`.
5. O agregado incrementa a linha existente ou cria uma nova.
6. O adaptador salva e força `flush` para descobrir constraints ainda na operação.
7. A resposta usa a mesma cotação validada.

### 8.3 Alterar quantidade

O repositório procura, numa única consulta protegida, um carrinho do cliente que contenha `itemId`. Depois, o serviço recota o carrinho com a nova quantidade, exige vendabilidade da variante alterada e persiste a mudança.

### 8.4 Remover e limpar

Remover exige item pertencente ao carrinho do cliente. Limpar exige um carrinho ativo. Ambos são transacionais; limpar carrinho já vazio não cria uma mutação artificial.

### 8.5 Falha ou inconsistência do Catalog

O Cart rejeita resposta nula, variante inesperada ou ausente, duplicidade, dados obrigatórios vazios, quantidade divergente, preço negativo, preço com mais de duas casas, estoque negativo ou `sellable=true` sem disponibilidade suficiente.

Falha técnica vira `503 CATALOG_UNAVAILABLE`; quebra do contrato vira `502 CATALOG_QUOTE_INVALID`. O sistema nunca inventa preço para continuar.

## 9. Integração de checkout

### 9.1 Fotografia

`getCheckoutSnapshot(customerId, selectedIds)` carrega o ativo, valida que a seleção é não vazia, única e integralmente pertencente ao carrinho e devolve:

- `cartId`;
- `version`;
- `customerId`;
- somente `cartItemId`, `productVariantId` e `quantity` dos selecionados.

A fotografia não contém preço e não reserva estoque.

### 9.2 Conversão integral

Se todos os itens foram selecionados, o carrinho original fica `CONVERTED`, retém exatamente os itens do pedido e recebe `convertedOrderId`. Nenhum sucessor vazio é criado; o próximo GET criará um ativo sob demanda.

### 9.3 Conversão parcial

```mermaid
sequenceDiagram
    participant O as Order
    participant A as CartCheckoutApi
    participant C as Cart
    participant R as CartRepository
    O->>A: convertSelection(customer, cart, version, order, selected)
    A->>R: lock por cartId + customerId
    R-->>A: agregado atual
    A->>C: validar seleção e versão
    C->>C: separar selecionados e restantes
    C->>C: converter original com selecionados
    C->>C: criar sucessor ACTIVE com novos IDs
    A->>R: saveConversion(original, successor)
    R-->>A: commit atômico
```

Os itens restantes preservam variante e quantidade, mas recebem novos `CartItem` IDs. Isso evita que a identidade de uma linha pertença simultaneamente a dois agregados.

### 9.4 Idempotência

Uma repetição é aceita somente quando `orderId` e o conjunto de itens são os mesmos. Mesmo pedido com seleção diferente gera `CartSelectionMismatchException`; outro pedido gera `CartAlreadyConvertedException`.

## 10. API REST

Todos os endpoints exigem cliente autenticado e autoridade `CART_MANAGE_OWN`.

| Método e rota | Entrada | Saída normal | Efeito |
|---|---|---|---|
| `GET /api/v1/cart` | nenhuma | `200 CartResponse` | obtém/cria ativo |
| `POST /api/v1/cart/items` | variante, quantidade | `200 CartResponse` | cria ou incrementa |
| `PATCH /api/v1/cart/items/{itemId}` | quantidade | `200 CartResponse` | substitui quantidade |
| `DELETE /api/v1/cart/items/{itemId}` | item na rota | `204` | remove linha |
| `DELETE /api/v1/cart` | nenhuma | `204` | esvazia ativo |

`CartResponse` contém ID, itens, subtotal, moeda, atualização e versão. Cada item inclui dados atuais do produto, quantidade, preço unitário, total da linha, disponibilidade e vendabilidade.

## 11. Persistência e banco

O Flyway cria o schema `cart`, as tabelas `cart` e `cart_item` e suas constraints.

Relações e garantias:

- chave primária UUID nas duas tabelas;
- `cart_item.cart_id` referencia `cart.cart` com `ON DELETE CASCADE`;
- índice parcial `uk_cart_active_customer` garante no máximo um ativo por cliente;
- unique `(cart_id, product_variant_id)` impede variante duplicada;
- checks validam status, conversão, versão, quantidade e datas;
- índices apoiam busca por cliente/status, pedido convertido e variante.

`CartEntity.version` usa `@Version`. A coleção usa cascade e `orphanRemoval`: itens retirados do agregado são removidos do banco. `syncItems` compara identidades para criar, atualizar ou apagar filhos.

## 12. Transações e concorrência

Mutações usam transação e bloqueio `PESSIMISTIC_WRITE`. Além disso, `@Version` detecta estado obsoleto e constraints encerram corridas que escapem do lock, como duas primeiras criações simultâneas.

No checkout, `expectedVersion` deve ser igual à versão da fotografia. Se outra aba mudou o carrinho, a conversão falha com `409`; o consumidor deve refazer GET e pedir confirmação da seleção atual.

Na conversão parcial, o adaptador faz flush do original convertido antes de inserir o sucessor. Assim, o índice de “um ativo por cliente” já foi liberado. Qualquer falha reverte ambos na mesma transação.

## 13. Segurança

- `customerId` vem de `CurrentCustomer`, nunca do cliente HTTP;
- consultas mutáveis incluem proprietário;
- item/carrinho alheio recebe resposta equivalente a não encontrado;
- DTOs não aceitam campos de domínio sensíveis;
- respostas do carrinho e de erro usam `no-store`;
- falhas inesperadas são registradas com correlação, mas a resposta é genérica;
- o contrato interno também revalida proprietário, carrinho e versão.

## 14. Erros

| Situação | HTTP | Código público |
|---|---:|---|
| Bean Validation ou regra de entrada | 400 | `VALIDATION_ERROR` / `INVALID_REQUEST` |
| sessão ausente | 401 | `UNAUTHENTICATED` |
| autoridade ausente | 403 | `ACCESS_DENIED` |
| item, carrinho, ownership ou variante ausente | 404 | `CART_RESOURCE_NOT_FOUND` |
| versão/constraint concorrente | 409 | `CART_CONCURRENTLY_UPDATED` |
| estado inválido ou variante indisponível | 409 | `CART_CONFLICT` |
| contrato inválido do Catalog | 502 | `CATALOG_QUOTE_INVALID` |
| Catalog indisponível | 503 | `CATALOG_UNAVAILABLE` |
| falha imprevista | 500 | `INTERNAL_ERROR` |

Todo envelope informa timestamp, status, código, mensagem, path, `correlationId` e possíveis erros de campo.

## 15. Testes e manutenção

### 15.1 Mapa de testes existente

- `CartTest`, `CartSelectionTest` e `CartQuantityTest`: regras puras;
- `CartApplicationServiceTest`: orquestração e contratos do Catalog;
- `CartPersistenceMapperTest` e `CartPersistenceAdaptersTest`: mapeamento, locks e conflitos;
- `CartControllerTest` e `CartEndpointSecurityTest`: HTTP e segurança;
- `CartModuleIntegrationTest`: fronteira pública com PostgreSQL;
- `CartCatalogIntegrationTest`: integração real em lote e ausência de reserva;
- `CartDatabaseMigrationTest`: estrutura do banco;
- `CartEventPolicyTest`: garante ausência consciente de eventos.

### 15.2 Como alterar uma regra

1. Identifique se ela é invariante (`domain`), orquestração (`application`) ou detalhe técnico (`api`/`infrastructure`).
2. Comece pelo teste mais interno possível.
3. Altere o agregado sem introduzir dependências de framework.
4. Ajuste serviço, DTO ou adapter apenas se o contrato exigir.
5. Revise migração quando houver mudança persistente; não edite migração já aplicada em produção.
6. Atualize este documento e `TECHNICAL.md` quando o comportamento público mudar.
7. Execute depois, em ambiente Java compatível, testes unitários, integração, arquitetura e migração.

### 15.3 Checklist para uma nova operação

- O proprietário vem da sessão?
- A operação exige lock?
- O agregado valida a regra?
- É preciso recotar no Catalog?
- O preço usa `BigDecimal` e escala correta?
- Há risco de duas abas ou retry?
- O erro público não revela dados alheios?
- DTO, handler, banco, teste e documentação foram atualizados?

### 15.4 Armadilhas comuns

- persistir preço no Cart e tratá-lo como histórico;
- confundir disponibilidade com reserva;
- adicionar `selected` ao `CartItem` por causa de checkbox da tela;
- aceitar `customerId` no request;
- fazer uma consulta ao Catalog por item, criando N+1;
- ignorar IDs inválidos numa seleção;
- remover o controle de versão do checkout;
- mover itens restantes sem gerar novas identidades;
- criar dependência direta em repositório de outro módulo.

## 16. Glossário

**Adapter (adaptador):** implementação que liga uma porta abstrata a uma tecnologia, como JPA ou HTTP.

**Agregado:** conjunto de objetos de domínio alterado como uma unidade consistente.

**Aggregate root (raiz do agregado):** objeto de entrada do agregado; aqui, `Cart`.

**API interna:** contrato Java usado entre módulos do mesmo processo, sem HTTP.

**Bean Validation:** validação declarativa por anotações como `@NotNull` e `@Min`.

**BigDecimal:** tipo decimal apropriado para dinheiro, evitando imprecisão de ponto flutuante.

**Checkout:** processo que valida a intenção de compra e inicia a criação do pedido.

**Constraint:** regra garantida pelo banco, como `UNIQUE`, `CHECK` ou chave estrangeira.

**Correlation ID:** identificador usado para relacionar resposta, logs e diagnóstico da mesma requisição.

**DTO:** objeto específico para transportar dados entre camadas ou pela API.

**Entidade:** objeto de domínio definido por identidade, mesmo quando seus dados mudam.

**Flyway:** ferramenta que aplica migrations versionadas no banco.

**Flush:** envio antecipado das mudanças JPA ao banco, ainda dentro da transação.

**Idempotência:** propriedade de repetir uma operação válida sem criar um segundo efeito.

**Invariante:** condição que deve permanecer verdadeira em todo estado válido do domínio.

**JPA:** especificação Java de mapeamento objeto-relacional.

**Lazy creation:** criação somente no primeiro momento em que o recurso é necessário.

**Lock pessimista:** bloqueio no banco que impede outra transação de alterar a mesma linha simultaneamente.

**Mass assignment:** risco de preencher campos sensíveis automaticamente a partir da entrada do usuário.

**Migration:** alteração versionada e reproduzível na estrutura do banco.

**Monólito modular:** aplicação implantada como unidade, mas dividida em módulos com fronteiras explícitas.

**N+1:** problema de executar uma consulta inicial e outra para cada item; o Cart evita isso com cotação em lote.

**Objeto de valor:** objeto definido por seus valores e invariantes, não por identidade; exemplo: `CartQuantity`.

**Optimistic locking:** detecção de atualização concorrente comparando versões, sem manter bloqueio durante toda a leitura do usuário.

**Orphan removal:** remoção automática de registros filhos que deixaram a coleção da entidade pai.

**Ownership:** comprovação de que o recurso pertence ao usuário autenticado.

**Porta:** interface definida pelo núcleo para uma capacidade externa, como persistência.

**Principal:** identidade autenticada associada à requisição.

**Snapshot (fotografia):** cópia imutável de um estado num instante, acompanhada aqui de versão.

**Subtotal:** soma informativa dos totais das linhas, sem frete, desconto ou garantia futura de preço.

**Transação:** conjunto de alterações confirmado integralmente ou revertido integralmente.

**UUID:** identificador de 128 bits usado para carrinhos, itens, clientes, variantes e pedidos.

**Value object:** termo em inglês para objeto de valor.

**Vendabilidade (`sellable`):** avaliação atual do Catalog de que uma variante pode atender a quantidade solicitada; não é reserva.
