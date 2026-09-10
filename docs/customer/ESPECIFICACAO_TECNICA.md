# Módulo Customer — Especificação Técnica Detalhada

> Documento didático e de referência de manutenção. Escrito para que qualquer
> pessoa nova no time (estagiário, novo desenvolvedor, QA) consiga entender
> **o que o módulo faz, como ele é organizado e como cada peça se conecta**,
> sem precisar depender de conhecimento prévio do projeto.
>
> Este documento complementa (e não substitui) o [`TECHNICAL.md`](./TECHNICAL.md),
> que é a especificação de arquitetura "oficial" e mais enxuta. Aqui o foco é
> explicar em profundidade, com exemplos e passo a passo.

---

## Sumário

1. [Visão geral: para que serve o módulo](#1-visão-geral-para-que-serve-o-módulo)
2. [Onde o código vive](#2-onde-o-código-vive)
3. [Arquitetura em camadas (hexagonal)](#3-arquitetura-em-camadas-hexagonal)
4. [Diagrama de classes](#4-diagrama-de-classes)
5. [Passeio guiado pelos pacotes](#5-passeio-guiado-pelos-pacotes)
6. [Fluxos principais passo a passo](#6-fluxos-principais-passo-a-passo)
7. [Regras de negócio importantes](#7-regras-de-negócio-importantes)
8. [Segurança: ownership e IDOR](#8-segurança-ownership-e-idor)
9. [Banco de dados](#9-banco-de-dados)
10. [Como o módulo conversa com os outros módulos](#10-como-o-módulo-conversa-com-os-outros-módulos)
11. [API REST — referência rápida](#11-api-rest--referência-rápida)
12. [Como dar manutenção (guia prático)](#12-como-dar-manutenção-guia-prático)
13. [Glossário](#13-glossário)

---

## 1. Visão geral: para que serve o módulo

O módulo `customer` guarda o **perfil comercial** do cliente do e-commerce
SpaceFit: nome, telefone e os endereços de entrega. Ele responde à pergunta:

> **"Quem é este cliente, para fins de negócio (checkout, entrega, atendimento)?"**

Isso é diferente da pergunta que o módulo `identity` responde ("quem está
autenticado, com qual senha, com quais permissões?"). Os dois módulos são
**propositalmente separados**: `identity.User` cuida de login/senha/roles;
`customer.Customer` cuida de nome, telefone e endereço. Um `Customer` sempre
aponta para um `User` através de um simples campo `userId` (um UUID), **sem
relacionamento de banco de dados (FK) entre os dois módulos** — isso é o que
garante que os dois módulos possam evoluir e ser mantidos de forma
independente.

### O que o módulo NÃO faz

- Não guarda senha, sessão, papéis (roles) ou permissões — isso é do módulo
  `identity`.
- Não processa pedidos, carrinho ou pagamento — isso é dos módulos `order`,
  `cart` e `payment`. O `customer` apenas fornece um "retrato" (snapshot)
  do endereço para esses módulos usarem no momento do checkout.
- Não guarda CPF, data de nascimento ou outros dados que o MVP não exige
  (minimização de dados: só se guarda o que é realmente necessário).
- Não valida se o CEP realmente existe (não há integração com Correios); só
  valida o formato (8 dígitos).

---

## 2. Onde o código vive

```
code/back/spacefit/src/main/java/com/spacefit/customer/   <- código do módulo
code/back/spacefit/src/test/java/com/spacefit/customer/   <- testes automatizados
docs/customer/TECHNICAL.md                                 <- especificação oficial resumida
docs/customer/TASKS.md                                      <- checklist histórico de implementação
docs/customer/ESPECIFICACAO_TECNICA.md                      <- este documento
```

Assim como `identity` e `catalog`, `customer` faz parte do mesmo artefato
Spring Boot (monolito modular). A separação entre módulos é por **pacote
Java**, validada por testes de arquitetura do Spring Modulith
(`ApplicationModules.verify()`).

---

## 3. Arquitetura em camadas (hexagonal)

```
┌─────────────────────────────────────────────────────────────────┐
│ api/            → Controllers REST, DTOs de entrada/saída        │
│   (fala HTTP)   → Depende de: application                        │
├─────────────────────────────────────────────────────────────────┤
│ application/    → Casos de uso (Services), orquestra o domínio   │
│  (regras de     → Define "ports" (interfaces) que a infra         │
│   aplicação)      implementa. Depende de: domain                 │
├─────────────────────────────────────────────────────────────────┤
│ domain/         → Regras de negócio puras (sem Spring, sem JPA)  │
│  (o coração)    → Não depende de mais nada dentro do módulo      │
├─────────────────────────────────────────────────────────────────┤
│ infrastructure/ → Implementações técnicas: JPA/Hibernate,        │
│  (os "plugues") → mensageria, publicação de eventos              │
│                 → Depende de: application (implementa os ports)  │
└─────────────────────────────────────────────────────────────────┘
```

Igual ao módulo `identity`: as camadas de dentro (`domain`, `application`)
nunca conhecem as de fora (`infrastructure`, `api`). Isso é o que permite,
por exemplo, trocar o banco de dados sem alterar as regras de negócio do
`Customer`/`Address`.

---

## 4. Diagrama de classes

### 4.1 Domínio

```mermaid
classDiagram
    class Customer {
        -UUID id
        -UUID userId
        -String fullName
        -PhoneNumber phone
        -boolean active
        -Instant createdAt
        -Instant updatedAt
        -long version
        -List~Address~ addresses
        +create(id, userId, fullName, phone, now)$ Customer
        +restore(...)$ Customer
        +updateProfile(fullName, phone, now)
        +activate(now)
        +deactivate(now)
        +requireActiveForCheckout()
        +addAddress(address, makePrimary, now)
        +setPrimaryAddress(addressId, now)
        +removeAddress(addressId, now) Address
        +address(addressId) Address
        +addressSnapshotForCheckout(addressId) AddressSnapshot
    }

    class Address {
        -UUID id
        -UUID customerId
        -String label
        -String recipientName
        -PostalCode postalCode
        -String street
        -String number
        -String complement
        -String neighborhood
        -String city
        -BrazilianState state
        -String country
        -boolean primary
        -Instant createdAt
        -Instant updatedAt
        +create(...)$ Address
        +restore(...)$ Address
        +update(...)
        +markPrimary(now)
        +clearPrimary(now)
        +snapshot() AddressSnapshot
    }

    class PhoneNumber {
        -String value
        +of(raw)$ PhoneNumber
    }

    class PostalCode {
        -String value
        +of(raw)$ PostalCode
    }

    class BrazilianState {
        <<enum>>
        SP
        RJ
        MG
        ... (27 UFs)
    }

    class AddressSnapshot {
        <<record/DTO público>>
        +UUID addressId
        +String recipientName
        +String postalCode
        +String street
        +String number
        +String complement
        +String neighborhood
        +String city
        +String state
        +String country
    }

    class InactiveCustomerException
    class AddressNotFoundException
    class AddressOwnershipException

    Customer "1" *-- "0..*" Address : addresses
    Customer --> PhoneNumber
    Address --> PostalCode
    Address --> BrazilianState
    Address ..> AddressSnapshot : snapshot()
    Customer ..> InactiveCustomerException
    Customer ..> AddressNotFoundException
    Customer ..> AddressOwnershipException
```

### 4.2 Aplicação, portas e infraestrutura

```mermaid
classDiagram
    class CustomerRegistrationApi {
        <<interface>>
        +register(command) CustomerRegistrationResult
        +findCustomerIdByUserId(userId) Optional~UUID~
    }
    class CustomerQueryApi {
        <<interface>>
        +findByUserId(userId) Optional~CustomerSummary~
        +getForCheckout(customerId) CustomerCheckoutView
        +getAddressForCheckout(customerId, addressId) AddressSnapshot
    }
    class CustomerRegistrationService
    class CustomerQueryService
    CustomerRegistrationApi <|.. CustomerRegistrationService
    CustomerQueryApi <|.. CustomerQueryService

    class CustomerSelfService {
        +getOwnProfile(actor) CustomerProfileView
        +updateOwnProfile(actor, command) CustomerProfileView
        +addAddress(actor, command) AddressView
        +updateAddress(actor, addressId, command) AddressView
        +removeAddress(actor, addressId)
        +setPrimaryAddress(actor, addressId) AddressView
        +listOwnAddresses(actor) List~AddressView~
    }
    class CustomerAdminService {
        +list(actor, criteria, page) PageResult~CustomerAdminView~
        +get(actor, customerId) CustomerAdminView
    }

    class CustomerRepository {
        <<interface>>
        +findById(id) Optional~Customer~
        +findByUserId(userId) Optional~Customer~
        +existsByUserId(userId) boolean
        +save(customer)
        +search(criteria, page) PageResult~Customer~
    }
    class AddressRepository {
        <<interface>>
        +findByCustomerAndId(customerId, addressId) Optional~Address~
    }
    class CustomerEventPublisher {
        <<interface>>
        +publish(event)
    }

    class CustomerRepositoryAdapter
    class AddressRepositoryAdapter
    class SpringCustomerEventPublisher

    CustomerRepository <|.. CustomerRepositoryAdapter
    AddressRepository <|.. AddressRepositoryAdapter
    CustomerEventPublisher <|.. SpringCustomerEventPublisher

    CustomerRegistrationService --> CustomerRepository
    CustomerRegistrationService --> CustomerEventPublisher
    CustomerSelfService --> CustomerRepository
    CustomerAdminService --> CustomerRepository

    class CustomerRegistrationRequestedHandler
    CustomerRegistrationRequestedHandler --> CustomerRegistrationService : consome evento da Identity

    class CustomerProfileController
    class CustomerAddressController
    class AdminCustomerController
    CustomerProfileController --> CustomerSelfService
    CustomerAddressController --> CustomerSelfService
    AdminCustomerController --> CustomerAdminService
```

---

## 5. Passeio guiado pelos pacotes

```
com.spacefit.customer
│
├── CustomerRegistrationApi.java   → API pública: registrar/consultar Customer a partir de um userId
├── CustomerQueryApi.java          → API pública: consultas de leitura para outros módulos (ex.: Order)
├── CustomerRegistrationCommand.java / CustomerRegistrationResult.java → DTOs da API de registro
├── CustomerSummary.java           → DTO leve de retorno (id, nome, ativo)
├── CustomerCheckoutView.java      → DTO usado no momento do checkout (Order)
├── AddressSnapshot.java           → "foto" imutável de um endereço, usada por Order; não muda
│                                     retroativamente se o endereço original for editado depois
├── package-info.java              → declara o módulo para o Spring Modulith
│
├── domain/                         → regras de negócio puras
│   ├── customer/
│   │   ├── Customer.java          → Aggregate Root: perfil comercial do cliente
│   │   ├── PhoneNumber.java       → Value Object: telefone normalizado
│   │   └── InactiveCustomerException.java
│   └── address/
│       ├── Address.java           → Entity: endereço de entrega, parte do agregado Customer
│       ├── PostalCode.java        → Value Object: CEP (8 dígitos, sem validação externa)
│       ├── BrazilianState.java    → enum das 27 UFs
│       ├── AddressNotFoundException.java
│       └── AddressOwnershipException.java → endereço não pertence ao Customer informado
│
├── application/                   → casos de uso
│   ├── CustomerRegistrationService.java  → cria/localiza Customer de forma idempotente (via evento)
│   ├── CustomerQueryService.java         → implementa CustomerQueryApi
│   ├── CustomerSelfService.java          → casos de uso "meu perfil"/"meus endereços"
│   ├── CustomerAdminService.java         → casos de uso administrativos (somente leitura)
│   ├── CustomerActorAuthorization.java   → helper de checagem de authority
│   ├── model/                            → DTOs internos (commands, views, critérios de busca)
│   ├── port/                              → interfaces que a infraestrutura implementa
│   └── *Exception.java                    → exceções de aplicação (mapeadas para HTTP na camada api)
│
├── infrastructure/                → "plugues" técnicos
│   ├── persistence/                 → JPA: CustomerEntity/AddressEntity + Adapters + Mapper
│   ├── event/                       → SpringCustomerEventPublisher (outbox/afterCommit)
│   ├── messaging/                   → consumidor do evento de cadastro vindo da Identity
│   └── config/                      → configuração Spring do módulo
│
├── api/                            → camada HTTP (REST)
│   ├── selfservice/                 → endpoints do próprio cliente autenticado (/customers/me/...)
│   ├── admin/                       → endpoints administrativos (somente leitura)
│   └── common/                      → tratamento de erro, paginação, correlationId
│
└── event/                          → CustomerCreatedEvent (contrato público publicado pelo módulo)
```

---

## 6. Fluxos principais passo a passo

### 6.1 Criação do Customer a partir do cadastro (assíncrono, via Identity)

Esse fluxo já foi visto do lado do módulo `identity`
([`docs/identity/ESPECIFICACAO_TECNICA.md`](../identity/ESPECIFICACAO_TECNICA.md#61-cadastro-público-de-cliente-post-apiv1authregister)).
Do lado do `customer`:

```
1. Identity publica "identity.customer-registration-requested" v1
   (contém userId, fullName, phone, correlationId)
2. CustomerRegistrationRequestedHandler (infrastructure/messaging) consome
   a mensagem e chama CustomerRegistrationService.register(command)
3. CustomerRegistrationService:
     a. Verifica se já existe um Customer com esse userId (idempotência:
        se a mensagem for reprocessada, não duplica o Customer)
     b. Se não existir: cria um novo Customer.create(...) e salva
     c. Publica CustomerCreatedEvent (contendo customerId, userId,
        createdAt — nunca nome/telefone/endereço) SOMENTE APÓS o commit
        da transação (padrão "outbox"/afterCommit)
     d. Publica de volta "customer.registered" (sucesso) via mensageria
        para a Identity concluir a ativação do User
4. Se a criação falhar de forma permanente, publica
   "customer.registration-failed" em vez de "customer.registered"
```

Por que existe esse vai-e-volta de mensagens entre `identity` e `customer`?
Porque os dois módulos não podem ter uma dependência Java direta (regra do
monolito modular) nem podem compartilhar uma única transação de banco (são
"bounded contexts" distintos). Cada lado só sabe fazer sua parte e avisar o
outro por evento.

### 6.2 Cliente atualiza o próprio perfil (`PUT /api/v1/customers/me`)

```
1. CustomerProfileController.updateProfile(request)
2. Resolve o Customer atual através do userId do usuário autenticado
   (nunca recebe customerId no request — evita que alguém tente editar
   o perfil de outra pessoa manipulando um ID)
3. CustomerSelfService.updateOwnProfile(actor, command):
     a. Verifica CUSTOMER_UPDATE_OWN via @PreAuthorize
     b. Busca o Customer pelo userId do actor
     c. Customer.updateProfile(fullName, phone, now) normaliza e valida
     d. Salva (optimistic locking pela coluna version)
4. Retorna 200 com o perfil atualizado
```

### 6.3 Cliente adiciona um novo endereço (`POST /api/v1/customers/me/addresses`)

```
1. CustomerAddressController.addAddress(request)
2. CustomerSelfService.addAddress(actor, command):
     a. Verifica ADDRESS_MANAGE_OWN
     b. Busca o Customer (com lock pessimista, para serializar
        mutações concorrentes de endereço do mesmo cliente)
     c. Cria o Address.create(...) já vinculado ao customerId
     d. Customer.addAddress(address, makePrimary, now):
        - Se for o primeiro endereço, OU se makePrimary=true, OU se o
          endereço já vier marcado como primary, ele se torna o principal
        - Ao promover um novo principal, todos os demais são despromovidos
          (no máximo 1 primary por Customer — regra de negócio #7)
     e. Persiste em duas fases na mesma transação (limpa o principal
        atual, depois grava o novo) para nunca violar o índice único
        parcial do banco (`ux_customer_address_one_primary`)
3. Retorna 201 com o endereço criado
```

### 6.4 Consulta de endereço para checkout (chamada por Order via `CustomerQueryApi`)

```
1. Order chama CustomerQueryApi.getAddressForCheckout(customerId, addressId)
2. CustomerQueryService:
     a. Busca o Customer, chama requireActiveForCheckout() (cliente
        inativo não finaliza compra)
     b. Busca o Address dentro do Customer (garante ownership: só retorna
        se o endereço pertence àquele customerId)
     c. Retorna address.snapshot() → um AddressSnapshot imutável
3. O AddressSnapshot é gravado dentro do Order. Se o cliente editar o
   endereço original depois, o snapshot do pedido antigo NÃO muda — é uma
   "foto" congelada no momento da compra.
```

---

## 7. Regras de negócio importantes

| # | Regra | Onde está implementada |
|---|-------|-------------------------|
| 1 | Um `userId` corresponde a no máximo um `Customer` | `CustomerRepository.existsByUserId`, `CustomerRegistrationService` |
| 2 | Nome é obrigatório (2–160 caracteres); telefone, se presente, é normalizado | `Customer.normalizeFullName`, `PhoneNumber` |
| 3 | `Customer` inativo não realiza checkout | `Customer.requireActiveForCheckout`, `InactiveCustomerException` |
| 4 | Endereço pertence a um único `Customer` (ownership) | `Address.customerId`, `AddressOwnershipException` |
| 5 | Cliente só acessa seus próprios endereços | `Customer.address(addressId)`, camada `api`/`application` resolvendo sempre pelo `userId` autenticado |
| 6 | País é sempre `BR`; estado deve ser uma UF válida | `Address.normalizeCountry`, `BrazilianState` |
| 7 | No máximo **um** endereço principal (`primary`) por `Customer` | `Customer.validateAddresses`, `Customer.addAddress/setPrimaryAddress`, índice único parcial no banco |
| 8 | Primeiro endereço cadastrado pode virar principal automaticamente | `Customer.addAddress` (`promote = addresses.isEmpty() || makePrimary || address.primary()`) |
| 9 | Ao remover o endereço principal, o mais antigo dos restantes é promovido | `Customer.removeAddress` |
| 10 | O endereço usado no checkout vira um `AddressSnapshot` imutável no `Order`; edições futuras não o alteram | `Address.snapshot()`, `AddressSnapshot` |
| 11 | CEP só é validado no formato (8 dígitos); não há verificação de existência real | `PostalCode` |

---

## 8. Segurança: ownership e IDOR

Diferente do `identity` (que trata autenticação/sessão), a preocupação de
segurança central do `customer` é **IDOR** (*Insecure Direct Object
Reference* — quando um usuário consegue acessar/alterar um recurso de outra
pessoa apenas trocando um ID na URL).

- **Nenhum endpoint self-service recebe `customerId`** no corpo ou na URL. O
  `Customer` atual é sempre resolvido a partir do `userId` do usuário
  autenticado (`IdentityPrincipal` → `CurrentActor`).
- Toda consulta/mutação de endereço combina o `customerId` já resolvido com
  o `addressId` da URL — nunca confia apenas no `addressId` isoladamente.
- Endereço inexistente **ou** pertencente a outro `Customer` sempre retornam
  o mesmo `404 ADDRESS_NOT_FOUND` — não revelam se o endereço existe mas
  pertence a outra pessoa (evita vazar informação por diferença de resposta).
- Autorização em duas camadas: rota HTTP exige a authority (`CUSTOMER_READ_OWN`,
  `CUSTOMER_UPDATE_OWN`, `ADDRESS_MANAGE_OWN`) **e** a camada `application`
  confere de novo via `@PreAuthorize`/`CustomerActorAuthorization`.
- Endpoints administrativos (`/api/v1/admin/customers/**`) exigem
  `CUSTOMER_READ_ALL` e são **somente leitura** — não editam senha nem roles.
- Responses nunca incluem `userId` cru, senha, hash, roles, permissions,
  sessão ou token — apenas dados comerciais do próprio cliente.
- Responses usam `Cache-Control: no-store` para não deixar dados pessoais
  em cache de navegador/proxy.

---

## 9. Banco de dados

Schema `customer` (ver `docs/architecture/DATABASE.md` para o detalhe completo):

| Tabela | Papel |
|---|---|
| `customer` | Perfil comercial (nome, telefone, `user_id` único, sem FK para Identity) |
| `address` | Endereços do cliente, FK interna `customer_id` com `ON DELETE CASCADE` |

Constraints importantes:
- `customer.user_id` é único (garante a regra #1) mas **não** tem foreign
  key para a tabela `app_user` do módulo Identity — isso é proposital, para
  não criar acoplamento de banco entre módulos.
- `ux_customer_address_one_primary`: índice único parcial que impede, no
  próprio PostgreSQL, mais de um endereço `primary=true` por cliente (reforça
  a regra #7 mesmo em caso de bug na aplicação).

O mapeamento JPA fica isolado em `infrastructure/persistence`
(`CustomerEntity`, `AddressEntity`); o `domain.Customer`/`domain.Address`
**nunca** são entidades JPA — a conversão é feita por
`CustomerPersistenceMapper`.

---

## 10. Como o módulo conversa com os outros módulos

`customer` também não tem dependência Java direta de nenhum outro módulo de
negócio. A comunicação acontece por:

1. **`CustomerRegistrationApi`**: usada internamente para registrar/consultar
   um Customer a partir de um `userId` (hoje, o único consumidor real é o
   próprio fluxo de mensageria vindo da Identity).
2. **`CustomerQueryApi`**: consultada por outros módulos (por exemplo,
   `order`) para obter um resumo do cliente (`CustomerSummary`), validar se
   ele está ativo para checkout (`CustomerCheckoutView`) e obter o
   `AddressSnapshot` de um endereço específico.
3. **Mensageria**: consome `identity.customer-registration-requested` e
   publica `customer.registered` / `customer.registration-failed` de volta
   para a Identity, além de publicar `CustomerCreated` (evento público do
   próprio módulo, para quem mais quiser reagir, ex.: `reporting`).

---

## 11. API REST — referência rápida

### Self-service (cliente autenticado)

| Método | Rota | Permission | O que faz |
|---|---|---|---|
| GET | `/api/v1/customers/me` | `CUSTOMER_READ_OWN` | Consulta o próprio perfil |
| PUT | `/api/v1/customers/me` | `CUSTOMER_UPDATE_OWN` | Atualiza nome/telefone |
| GET | `/api/v1/customers/me/addresses` | `ADDRESS_MANAGE_OWN` | Lista os próprios endereços |
| POST | `/api/v1/customers/me/addresses` | `ADDRESS_MANAGE_OWN` | Adiciona um endereço |
| GET | `/api/v1/customers/me/addresses/{addressId}` | `ADDRESS_MANAGE_OWN` | Detalhe de um endereço próprio |
| PUT | `/api/v1/customers/me/addresses/{addressId}` | `ADDRESS_MANAGE_OWN` | Atualiza um endereço |
| PATCH | `/api/v1/customers/me/addresses/{addressId}/primary` | `ADDRESS_MANAGE_OWN` | Torna o endereço principal |
| DELETE | `/api/v1/customers/me/addresses/{addressId}` | `ADDRESS_MANAGE_OWN` | Remove um endereço |

### Administrativa (somente leitura)

| Método | Rota | Permission | O que faz |
|---|---|---|---|
| GET | `/api/v1/admin/customers` | `CUSTOMER_READ_ALL` | Lista/filtra clientes |
| GET | `/api/v1/admin/customers/{customerId}` | `CUSTOMER_READ_ALL` | Detalhe operacional mínimo |

---

## 12. Como dar manutenção (guia prático)

**Quero adicionar um novo campo ao perfil do cliente (ex.: data de nascimento):**
1. Adicione o campo em `domain.customer.Customer` com sua validação.
2. Adicione a coluna via migration Flyway no schema `customer`.
3. Atualize `CustomerEntity` e `CustomerPersistenceMapper`.
4. Atualize os DTOs (`CustomerProfileView`, `CustomerProfileResponse`,
   `UpdateCustomerProfileRequest`/`Command`).
5. Avalie se o novo campo deve ser exposto no `CustomerSummary`/`CustomerCheckoutView`
   (API pública) — só exponha o mínimo necessário.

**Quero adicionar um novo endpoint self-service:**
1. Crie o método no controller (`api/selfservice`), resolvendo sempre o
   `Customer` a partir do `userId` autenticado (nunca aceite `customerId`
   vindo do cliente).
2. Proteja com a authority correta (`@PreAuthorize`).
3. Delegue para `CustomerSelfService` (ou crie um novo caso de uso).
4. Escreva testes de ownership (garanta que o cliente A nunca acessa dado
   do cliente B).

**Quero investigar um bug de endereço principal duplicado:**
1. Veja `Customer.addAddress`/`setPrimaryAddress`/`removeAddress` (regras).
2. Veja `CustomerRepositoryAdapter` (lock pessimista e persistência em duas
   fases).
3. Verifique o índice `ux_customer_address_one_primary` no banco.

**Nunca faça isso:**
- Não aceite `customerId` vindo de request self-service.
- Não crie dependência Java direta com `identity` — use `userId` (UUID) e
  mensageria/API pública.
- Não permita mais de um endereço `primary` por cliente.
- Não altere um `AddressSnapshot` já gravado em um `Order` existente.
- Não adicione campos sensíveis (CPF, data de nascimento) sem avaliar
  necessidade real e impacto de LGPD.

---

## 13. Glossário

| Termo | Significado |
|---|---|
| **Monolito modular** | Aplicação que roda como um único processo/deploy, mas organizada internamente em módulos com fronteiras bem definidas. |
| **Spring Modulith** | Extensão do Spring que verifica, em tempo de teste, se os módulos respeitam as fronteiras definidas. |
| **Arquitetura hexagonal (Ports & Adapters)** | Estilo em que as regras de negócio ficam isoladas de detalhes técnicos por meio de interfaces (`ports`) implementadas por adaptadores (`adapters`). |
| **Aggregate / Aggregate Root** | Conjunto de objetos tratado como uma unidade, com um objeto "raiz" que garante a consistência interna — aqui, `Customer` é raiz e `Address` faz parte do mesmo agregado. |
| **Value Object (VO)** | Objeto que representa um valor, imutável e comparado pelo conteúdo — ex.: `PhoneNumber`, `PostalCode`. |
| **Entity (dentro de um agregado)** | Objeto com identidade própria (`id`), mas que só existe dentro do ciclo de vida de um agregado maior — ex.: `Address` só existe vinculado a um `Customer`. |
| **DTO (Data Transfer Object)** | Objeto simples usado só para transportar dados entre camadas, sem lógica de negócio. |
| **Snapshot** | "Foto" imutável de um dado em um momento específico (ex.: `AddressSnapshot`), usada para que alterações futuras no dado original não afetem registros históricos (como um `Order` já criado). |
| **Port** | Interface definida pela camada `application` que descreve um contrato que a infraestrutura precisa cumprir (ex.: `CustomerRepository`, `AddressRepository`). |
| **Adapter** | Implementação concreta de um `Port`, usando uma tecnologia específica (ex.: `CustomerRepositoryAdapter` usa Spring Data JPA). |
| **IDOR (Insecure Direct Object Reference)** | Vulnerabilidade em que um usuário consegue acessar/alterar um recurso de outra pessoa apenas manipulando um identificador (ex.: trocar o `addressId` na URL). Mitigada exigindo que todo acesso combine o dono (resolvido pela sessão) com o recurso. |
| **Ownership** | Regra de que um recurso (ex.: um endereço) só pode ser acessado/alterado pelo seu dono legítimo. |
| **Idempotente / Idempotência** | Propriedade de uma operação que pode ser executada mais de uma vez sem causar efeitos colaterais adicionais — importante para o registro de `Customer` a partir de mensagens que podem ser reprocessadas. |
| **Outbox pattern** | Padrão em que um evento só é publicado depois que a transação de banco que o originou foi confirmada (commit), evitando publicar eventos de operações que falharam. |
| **`afterCommit`** | Callback do Spring que executa um código apenas após o commit bem-sucedido da transação atual — usado por `SpringCustomerEventPublisher` para só publicar o `CustomerCreated` depois que o `Customer` foi realmente salvo. |
| **Correlation ID** | Identificador único por requisição, propagado entre módulos/eventos/logs para rastrear uma ação de ponta a ponta. |
| **Optimistic locking (bloqueio otimista)** | Controle de concorrência via campo `version`: se duas atualizações concorrentes tentarem salvar a mesma linha, uma falha, evitando sobrescrita silenciosa. |
| **Pessimistic locking (bloqueio pessimista)** | Controle de concorrência em que o banco trava a linha durante a transação; usado ao mutar endereços do mesmo `Customer` para serializar operações concorrentes (ex.: duas requisições tentando definir o endereço principal ao mesmo tempo). |
| **Índice único parcial** | Tipo de índice do PostgreSQL que garante unicidade apenas para as linhas que satisfazem uma condição (ex.: `WHERE primary = true`), usado para impedir mais de um endereço principal por cliente diretamente no banco. |
| **CEP (Código de Endereçamento Postal)** | Código postal brasileiro de 8 dígitos; aqui só se valida o formato, não a existência real do endereço. |
| **UF (Unidade Federativa)** | Sigla de estado brasileiro (ex.: SP, RJ, MG), representada pelo enum `BrazilianState`. |
| **Minimização de dados** | Princípio (ligado à LGPD/privacidade) de coletar e armazenar apenas os dados pessoais estritamente necessários para a finalidade do sistema. |
| **LGPD** | Lei Geral de Proteção de Dados (Brasil) — regula a coleta, uso e armazenamento de dados pessoais. |
| **`@PreAuthorize`** | Anotação do Spring Security que verifica, antes de executar um método, se o usuário autenticado tem a permissão exigida. |
| **`@Transactional`** | Anotação do Spring que garante que um conjunto de operações de banco execute como uma única transação (tudo ou nada). |
| **Flyway** | Ferramenta de migração de banco de dados versionada. |
| **`ddl-auto=validate`** | Configuração do Hibernate que apenas confere se o schema do banco bate com as entidades mapeadas, sem alterar tabelas automaticamente. |
| **Named interface** | Pacote/classe explicitamente marcado como "porta pública" de um módulo Spring Modulith (aqui, `CustomerQueryApi` e `CustomerRegistrationApi`). |
| **Javadoc** | Formato padrão de comentário de documentação em Java (`/** ... */`), usado para explicar classes/métodos no próprio código. |

---

*Documento gerado como parte da iniciativa de documentação técnica do módulo
`customer`. Mantenha-o atualizado sempre que o comportamento do módulo mudar
— um documento desatualizado é pior do que nenhum documento.*
