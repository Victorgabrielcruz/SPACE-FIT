# Customer Module — Technical Documentation

> **Classificação documental:** SUPPORT / REFERENCE / NEEDS REVIEW. Este arquivo é útil para compreender o desenho anterior, mas não substitui código/migrations/testes como evidência do implementado nem requisitos/ADRs como baseline-alvo.

## 1. Objetivo

O módulo `customer` mantém o perfil comercial do cliente e seus endereços. Ele é separado de `identity`: User autentica; Customer representa a pessoa cliente no negócio.

## 2. Escopo e não escopo

### Incluído

- `Customer` vinculado por `userId` externo único;
- dados de contato necessários ao negócio;
- endereços brasileiros e endereço principal;
- ownership de perfil/endereço;
- consumo assíncrono do cadastro e API interna para checkout.

### Não incluído

- senha, sessão, role e permission;
- pedidos/carrinho;
- CPF, data de nascimento e dados não requeridos no MVP;
- CRM avançado, segmentação ou marketing consent;
- cálculo de frete.

## 3. Arquitetura

```text
com.spacefit.customer
├── CustomerRegistrationApi
├── CustomerQueryApi
├── AddressSnapshot
├── domain
│   ├── customer
│   └── address
├── application
├── infrastructure/persistence
└── api
    ├── selfservice
    └── admin
```

Customer não importa `User` nem Identity. O handler de `identity.customer-registration-requested` passa o `userId` ao serviço idempotente do próprio módulo e publica o resultado pela mensageria.

## 4. Modelo de domínio

### 4.1 Customer

| Atributo | Tipo | Obrigatório | Regra |
|---|---|:---:|---|
| `id` | UUID | sim | identidade comercial |
| `userId` | UUID | sim | ID externo único, imutável |
| `fullName` | String | sim | trim, 2–160 caracteres |
| `phone` | PhoneNumber/String | não no cadastro inicial | normalizado, não inventar DDI |
| `active` | boolean | sim | inativo não faz checkout |
| `createdAt` | Instant | sim | UTC |
| `updatedAt` | Instant | sim | UTC |
| `version` | long | sim | optimistic lock |

Desativação comercial não remove User; coordenação de status é caso administrativo futuro. O MVP normalmente mantém ambos ativos.

### 4.2 Address

| Atributo | Tipo | Obrigatório | Regra |
|---|---|:---:|---|
| `id` | UUID | sim | PK |
| `customerId` | UUID | sim | proprietário interno |
| `label` | String | não | exemplo “Casa”, até 60 |
| `recipientName` | String | sim | destinatário |
| `postalCode` | PostalCode | sim | CEP com 8 dígitos normalizados |
| `street` | String | sim | logradouro |
| `number` | String | sim | permite “S/N” conforme regra |
| `complement` | String | não | até 120 |
| `neighborhood` | String | sim | bairro |
| `city` | String | sim | cidade |
| `state` | BrazilianState | sim | UF válida |
| `country` | String | sim | `BR` no MVP |
| `primary` | boolean | sim | no máximo um por customer |
| `createdAt` | Instant | sim | UTC |
| `updatedAt` | Instant | sim | UTC |

### 4.3 Value Objects/enums

- `PhoneNumber`: representação normalizada e validada sem assumir que todo input já possui +55.
- `PostalCode`: mantém oito dígitos e formata apenas na apresentação.
- `BrazilianState`: enum das UFs, persistido como sigla.
- `AddressSnapshot`: DTO/value público imutável usado pelo Order; não é relacionamento JPA.

## 5. Relacionamentos

```text
User (Identity) 1 ---- 0..1 Customer   [ID externo, sem JPA/FK]
Customer 1 ---- 0..* Address
Customer 1 ---- 0..1 primary Address
```

## 6. UML

```plantuml
@startuml
title Customer Module

class Customer <<Aggregate>> {
  id: UUID
  userId: UUID
  fullName: String
  phone: String?
  active: boolean
  createdAt: Instant
  updatedAt: Instant
  version: long
  +updateProfile(name, phone)
  +addAddress(address)
  +setPrimaryAddress(id)
}

class Address <<Entity>> {
  id: UUID
  customerId: UUID
  label: String?
  recipientName: String
  postalCode: String
  street: String
  number: String
  complement: String?
  neighborhood: String
  city: String
  state: String
  country: String
  primary: boolean
  createdAt: Instant
  updatedAt: Instant
}

Customer "1" *-- "0..*" Address
@enduml
```

## 7. Regras de negócio

1. Um `userId` corresponde a no máximo um Customer.
2. Nome é obrigatório; telefone, quando presente, é normalizado.
3. Customer inativo não realiza checkout.
4. Endereço pertence a um único Customer.
5. Customer só acessa seus próprios endereços.
6. País é BR no MVP e UF deve ser válida.
7. No máximo um endereço é principal.
8. Primeiro endereço pode tornar-se principal automaticamente.
9. Ao remover o principal, promover o endereço restante mais antigo ou deixar sem principal se não houver outro.
10. Endereço usado no checkout vira snapshot no Order; alterações futuras não o modificam.
11. Não validar existência real do CEP sem integração externa no MVP.

## 8. Casos de uso

- `CreateCustomerForUser` (chamado internamente pelo consumer de cadastro).
- `GetOwnCustomerProfile`.
- `UpdateOwnCustomerProfile`.
- `AddAddress`, `UpdateAddress`, `DeleteAddress`, `SetPrimaryAddress`.
- `ListOwnAddresses`, `GetOwnAddress`.
- `GetCustomerForCheckout`: valida active e retorna snapshot mínimo.
- `GetAddressForCheckout`: valida ownership e retorna AddressSnapshot.
- `ListCustomersAdmin`, `GetCustomerAdmin` com permission.

## 9. API pública interna

### `CustomerRegistrationApi`

```text
register(userId, fullName, phone?, correlationId) -> CustomerRegistrationResult
findCustomerIdByUserId(userId) -> Optional<customerId>
```

Idempotência por `userId`: repetição retorna o Customer compatível existente ou conflito se dados indicarem operação diferente.

### `CustomerQueryApi`

- `findByUserId(userId)` → customerId, displayName, active;
- `getForCheckout(customerId)`;
- `getAddressForCheckout(customerId,addressId)` → snapshot;
- não retorna entity/coleções lazy.

## 10. REST API

### CUSTOMER autenticado

| Método/URL | Objetivo | Códigos |
|---|---|---|
| `GET /api/v1/customers/me` | consultar perfil próprio | `200`, `401`, `404` |
| `PUT /api/v1/customers/me` | atualizar nome/telefone | `200`, `400`, `409` |
| `GET /api/v1/customers/me/addresses` | listar próprios endereços | `200` |
| `POST /api/v1/customers/me/addresses` | adicionar | `201`, `400` |
| `GET /api/v1/customers/me/addresses/{addressId}` | detalhe próprio | `200`, `404` |
| `PUT /api/v1/customers/me/addresses/{addressId}` | atualizar | `200`, `400`, `404`, `409` |
| `PATCH /api/v1/customers/me/addresses/{addressId}/primary` | tornar principal | `200`, `404` |
| `DELETE /api/v1/customers/me/addresses/{addressId}` | remover | `204`, `404`, `409` se política impedir |

`customerId` não é recebido no body/path de self-service.

Todos os responses de perfil/endereço usam `Cache-Control: no-store`. Mutações propagam `X-Correlation-Id`, e erros seguem envelope JSON com timestamp, status, código, mensagem, path, correlationId e erros de campo. Propriedades desconhecidas são rejeitadas para impedir mass assignment.

### Administrativo

| Método/URL | Permission | Objetivo |
|---|---|---|
| `GET /api/v1/admin/customers` | CUSTOMER_READ_ALL | listar/pesquisar |
| `GET /api/v1/admin/customers/{customerId}` | CUSTOMER_READ_ALL | detalhe operacional mínimo |

Admin não edita senha/roles aqui.

## 11. DTOs

- `UpdateCustomerProfileRequest`: fullName, phone?;
- `CustomerProfileResponse`;
- `CreateAddressRequest`, `UpdateAddressRequest`;
- `AddressResponse`;
- `CustomerAdminSummaryResponse` sem dados excessivos;
- `CustomerCheckoutView` e `AddressSnapshot` intermodulares.

DTOs não aceitam userId/customerId/active/role.

## 12. Repositories e transações

- `CustomerRepository`: by id/userId, exists userId;
- `AddressRepository`: sempre por customerId + addressId, lista/primary;
- implementações em infrastructure.

Criação, perfil, add/update/delete/set primary são transacionais. Operações que trocam principal bloqueiam/serializam o Customer ou endereços e confiam também no índice único parcial. Optimistic version evita lost update de perfil.

A implementação usa lock pessimista no `Customer` para serializar mutações de endereço. A troca do principal é persistida em duas fases na mesma transação: primeiro limpa o principal atual e depois grava o estado final, evitando violação transitória do índice único parcial. Entities, Spring Data repositories e mappers permanecem package-private em `infrastructure.persistence`.

## 13. Segurança

- o filtro HTTP global libera `/api/v1/customers/**` apenas para sessões autenticadas e mantém `denyAll` como fallback;
- os controllers usam `@PreAuthorize`: leitura própria exige `CUSTOMER_READ_OWN`, atualização de perfil exige `CUSTOMER_UPDATE_OWN` e mutações de endereço exigem `ADDRESS_MANAGE_OWN`;
- a camada de aplicação repete a verificação de authority para proteger também chamadas internas que não passam pelo controller;
- o Customer atual é sempre resolvido pelo `userId` do `IdentityPrincipal` através de `CurrentActor`; nenhum endpoint self-service recebe `customerId`;
- toda consulta ou mutação de endereço combina `customerId` resolvido e `addressId`, prevenindo IDOR;
- endereço inexistente ou pertencente a outro Customer retorna o mesmo `404 ADDRESS_NOT_FOUND`;
- `/api/v1/admin/customers/**` exige `CUSTOMER_READ_ALL` no controller e na aplicação;
- responses self-service não incluem `userId/customerId`; nenhum response inclui password, hash, roles, permissions, session, token ou credential;
- responses com perfil/endereço usam `Cache-Control: no-store`, e logs de erro registram somente `correlationId` e stack técnico, sem imprimir DTOs ou dados pessoais;
- AuditLog para acesso/alteração administrativa sensível permanece condicionado a uma política/consumer real.

## 14. Eventos

`CustomerCreated v1` é um contrato público imutável na named interface `customer::events`. Seu envelope contém `eventId`, `eventType`, `occurredAt`, `correlationId`, `aggregateId`, `version` e um payload mínimo com `customerId`, `userId` e `createdAt`. Nome, telefone e endereço não são publicados.

O `CustomerRegistrationService` cria o evento somente após `CustomerRepository.save` retornar com sucesso. O adapter Spring agenda a emissão para `afterCommit`; rollback, erro de persistência, conflito e repetição idempotente não emitem o fato. Fora de uma transação ativa, o adapter publica imediatamente, permitindo seu uso seguro em testes e fluxos técnicos controlados.

O cadastro possui consumidor ativo para `identity.customer-registration-requested`. Após criar ou localizar idempotentemente o Customer, publica `customer.registered`; validação permanente publica `customer.registration-failed`. No profile local o transporte é em processo, e no profile `aws` o mesmo envelope percorre SNS → SQS. Ambos usam outbox e tabela de mensagens processadas. Eventos de atualização de perfil ou endereço não foram criados sem necessidade de consumo.

## 15. Exceptions

- `CustomerNotFoundException` → 404;
- `CustomerAlreadyExistsException` → 409;
- `InactiveCustomerException` → 409 checkout;
- `AddressNotFoundException` → 404;
- `InvalidAddressException` → 400;
- `AddressOwnershipException` é traduzida como 404 no self-service;
- `ConcurrentCustomerUpdateException` → 409.

## 16. Migrations e testes

O Flyway executa as migrations globais em ordem e mantém os objetos do módulo no schema `customer`:

- `V202609021500__customer_create_schema.sql`: cria o schema do módulo;
- `V202609021510__customer_create_tables.sql`: cria `customer`, `address`, constraints e índices;
- `customer.user_id` é único e permanece sem FK para `identity`, preservando a separação entre módulos;
- `address.customer_id` possui FK interna com `ON DELETE CASCADE`;
- checks repetem as invariantes essenciais do domínio para nome, telefone, CEP, UF, país BR e timestamps;
- `ux_customer_address_one_primary` garante no PostgreSQL no máximo um endereço principal por Customer;
- `ix_customer_active_name` e `ix_customer_created_at` atendem às buscas administrativas conhecidas;
- `ix_customer_address_customer_created` atende ownership, listagem e escolha determinística do fallback.

Hibernate usa `ddl-auto=validate`: ele não altera o schema e interrompe a inicialização se as entities divergirem das migrations. `CustomerDatabaseMigrationTest` sobe PostgreSQL 18 real via Testcontainers e valida migrations, mappings, constraints, cascade e índices.

### 16.1 Validação em camadas

- DTOs rejeitam dados malformados antes do caso de uso, incluindo telefone sem 8–15 dígitos, UF fora das 27 unidades federativas, país diferente de BR e limites de texto;
- domínio normaliza e repete as invariantes para proteger chamadas internas;
- PostgreSQL mantém checks essenciais para proteger importações e acesso SQL;
- CEP valida somente o formato de oito dígitos. `99999-999`, por exemplo, é sintaticamente válido; existência real exigiria uma integração externa que não faz parte do MVP.

### 16.2 Integração e concorrência

- `CustomerModuleIntegrationTest` inicializa Customer isoladamente, com apenas contratos de `shared` substituídos;
- o mesmo teste simula o consumidor Order usando `CustomerQueryApi` e comprova que `AddressSnapshot` não muda após edição do endereço original;
- `CustomerIdentityTransactionalIntegrationTest` usa Identity e Customer reais: sucesso conclui o fluxo eventual e ativa o User; falha permanente preserva o User inativo com status `FAILED`, sem criar Customer nem publicar `CustomerCreated`;
- o teste concorrente no PostgreSQL disputa dois endereços principais simultaneamente e comprova que o índice parcial aceita apenas um;
- `CustomerPublicApiContractTest` impede que as APIs intermodulares exponham domain objects, application services, infraestrutura ou entities.

### 16.3 Estratégia de testes

A suíte cobre regras de domínio, validação de DTO, mass assignment, authorization, ownership/IDOR, códigos HTTP `400/401/403/404/409`, adapters, migrations, eventos, concorrência, integração transacional e fronteiras do Spring Modulith. O teste de contexto completo também usa PostgreSQL Testcontainers para que `ddl-auto=validate` seja exercitado no build.

Testes obrigatórios:

- um Customer por userId e cadastro idempotente;
- primeiro/endereço principal, troca e remoção;
- UF/CEP/phone validations;
- Customer A nunca acessa Address B;
- snapshot não muda após update do Address;
- concorrência definindo principais;
- CUSTOMER/admin permissions;
- repositories PostgreSQL e controllers;
- module/architecture tests.

## 17. Decisões/evoluções

- User/Customer separados por responsabilidade e retenção.
- Sem CPF no MVP por minimização de dados.
- Sem consulta externa de CEP; frontend/backend validam apenas formato.
- Futuro: preferências, consentimentos, anonymization/LGPD, múltiplos países e CRM, com decisão própria.
