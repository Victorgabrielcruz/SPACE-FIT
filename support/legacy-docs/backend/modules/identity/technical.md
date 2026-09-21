# Identity Module — Technical Documentation

> **Classificação documental:** LEGACY / CONFLICTING. Este documento preserva o desenho anterior e não é fonte canônica para o escopo de recuperação de senha. Consulte FR-011, NFR-012, ADR-006 e `docs/09-management/conflicts.md`.

## 1. Objetivo

O módulo `identity` controla identidade técnica, autenticação, autorização, sessões, roles, permissions e auditoria administrativa. Ele responde “quem é o usuário?” e “quais ações ele pode executar?”, sem armazenar o perfil comercial do cliente.

## 2. Escopo e não escopo

### Incluído

- `User`, `Role`, `Permission`, associações e status;
- password hashing e login/logout;
- sessão server-side Spring Security;
- cadastro público coordenado com Customer;
- bootstrap seguro do primeiro OWNER;
- AuditLog de ações críticas;
- policies de login e method security.

### Não incluído

- nome/endereço comercial, pertencentes a Customer;
- catálogo, pedidos, pagamentos;
- OAuth/social login, MFA e password reset no primeiro MVP;
- JWT;
- autorização baseada apenas em frontend.

## 3. Arquitetura

```text
com.spacefit.identity
├── IdentityQueryApi
├── domain
│   ├── user
│   ├── authorization
│   └── audit
├── application
│   ├── authentication
│   ├── registration
│   ├── usermanagement
│   └── audit
├── infrastructure
│   ├── persistence
│   ├── security
│   └── bootstrap
└── api
    ├── auth
    └── admin

com.spacefit.messaging
├── BusinessMessagePublisher
└── contracts/registration

com.spacefit.shared
├── AuditApi
├── CurrentActor
└── CorrelationContext
```

O package público não expõe `User` nem hash. Identity depende somente do módulo técnico `messaging` para publicar a solicitação e consumir o resultado do cadastro, além de `shared` para contratos técnicos. Não existe dependência Java de Customer.

## 4. Modelo de domínio

### 4.1 User

| Atributo | Tipo | Obrigatório | Regra |
|---|---|:---:|---|
| `id` | UUID | sim | imutável |
| `email` | NormalizedEmail/String | sim | lowercase/trim, único |
| `passwordHash` | String | sim | nunca exposto |
| `active` | boolean | sim | false bloqueia autenticação |
| `failedLoginAttempts` | int | sim | não negativo |
| `lockedUntil` | Instant | não | bloqueio temporário |
| `lastLoginAt` | Instant | não | atualizado no sucesso |
| `createdAt` | Instant | sim | UTC |
| `updatedAt` | Instant | sim | UTC |
| `version` | long | sim | optimistic locking |

Um User possui uma ou mais roles. Não é apagado quando possui histórico; é desativado.

### 4.2 Role

| Atributo | Tipo | Regra |
|---|---|---|
| `id` | UUID | PK |
| `code` | RoleCode | único, imutável |
| `description` | String | administrativa |
| `active` | boolean | role inativa não é atribuída |

Ativas inicialmente: `CUSTOMER`, `OWNER`. `EMPLOYEE` e `MANAGER` são reservadas para futura ativação.

### 4.3 Permission

| Atributo | Tipo | Regra |
|---|---|---|
| `id` | UUID | PK |
| `code` | PermissionCode/String | único e imutável |
| `description` | String | significado operacional |

Permissions seguem a matriz de [`security-architecture.md`](../../../../../docs/05-security/security-architecture.md). Não são cadastradas arbitrariamente via API no MVP; migrations versionadas mantêm o catálogo.

### 4.4 AuditLog

Entidade append-only:

| Atributo | Tipo | Regra |
|---|---|---|
| `id` | UUID | PK |
| `userId` | UUID | actor ou SYSTEM controlado |
| `action` | AuditAction | allowlist |
| `resourceType` | String | tipo estável |
| `resourceId` | String | identificador seguro |
| `timestamp` | Instant | UTC |
| `correlationId` | UUID | obrigatório |
| `metadata` | Map/JSONB | pequena e allowlisted |

Não possui update/delete de negócio.

### 4.5 Sessão

Sessão é detalhe de infrastructure persistido pelas tabelas do Spring Session JDBC. Não é entity de domínio. Ela contém apenas o SecurityContext e atributos técnicos necessários, com timeout.

### 4.6 Value Objects e enums

- `NormalizedEmail`: trim, lowercase com `Locale.ROOT`, validação sintática/tamanho; não tenta canonicalizar providers.
- `RoleCode`: CUSTOMER, OWNER; EMPLOYEE/MANAGER reservados.
- `PermissionCode`: catálogo definido em Security.
- `AuditAction`: ações críticas allowlisted.
- `Actor`: userId, authorities e tipo SYSTEM/USER para application services.

## 5. Relacionamentos

```text
User * ---- * Role
Role * ---- * Permission
User 1 ---- 0..* AuditLog (actor reference)
User 1 ---- 0..* Session
```

Customer referencia `userId`, mas não existe relacionamento JPA cross-module.

## 6. UML

```plantuml
@startuml
title Identity Module

class User <<Aggregate>> {
  id: UUID
  email: String
  passwordHash: String
  active: boolean
  failedLoginAttempts: int
  lockedUntil: Instant?
  lastLoginAt: Instant?
  createdAt: Instant
  updatedAt: Instant
  version: long
  +recordLoginSuccess()
  +recordLoginFailure(now)
  +activate()
  +deactivate()
}

class Role {
  id: UUID
  code: String
  description: String
  active: boolean
}

class Permission {
  id: UUID
  code: String
  description: String
}

class AuditLog <<AppendOnly>> {
  id: UUID
  userId: UUID
  action: String
  resourceType: String
  resourceId: String
  timestamp: Instant
  correlationId: UUID
  metadata: JSON
}

User "*" -- "*" Role
Role "*" -- "*" Permission
User "1" -- "0..*" AuditLog : actor
@enduml
```

## 7. Regras de negócio

1. Email normalizado é único.
2. Password plaintext existe apenas durante request/encoder e não é persistida/logada.
3. Cadastro público sempre atribui CUSTOMER server-side.
4. Role/permission recebida em cadastro é rejeitada.
5. User inativo/bloqueado não autentica.
6. Login inválido usa mensagem genérica.
7. Sucesso rotaciona session ID e limpa falhas.
8. Logout invalida sessão.
9. OWNER só é criado por bootstrap inicial ou USER_MANAGE.
10. Último OWNER ativo não pode ser desativado/perder OWNER.
11. Role futura inativa não pode ser atribuída.
12. Mudança de role/permission gera AuditLog.
13. Audit metadata não aceita secrets.

## 8. Casos de uso

- `RegisterCustomerAccount`: cria User CUSTOMER inativo, salva a solicitação na outbox e retorna `PENDING`.
- `CustomerRegistrationOutcomeHandler`: consome sucesso/falha e conclui o cadastro de forma idempotente.
- `Login`: autentica, controla falhas, cria sessão.
- `Logout`: invalida sessão.
- `GetCurrentSession`: retorna identidade segura.
- `ActivateUser` / `DeactivateUser`.
- `AssignUserRoles`: OWNER, protege último owner.
- `ListUsers` / `GetUser` administrativos.
- `RecordAuditLog` pela API interna.
- `SearchAuditLogs` com filtros/paginação.
- `BootstrapFirstOwner` explícito e idempotente.

## 9. API pública interna

### `IdentityQueryApi`

- `getUserStatus(userId)` → id, active, role/authority codes necessárias;
- não retorna email se o consumidor não precisar;
- nunca retorna entity, passwordHash, session ou login counters.

### `AuditApi`

```text
record(actorId, action, resourceType, resourceId, correlationId, metadata)
```

O contrato técnico fica em `shared`; Identity fornece a implementação e possui a tabela. Metadata passa por allowlist/tamanho. Falha ao auditar operação obrigatória deve reverter a operação crítica quando fizer parte da mesma transação.

## 10. REST API

### Público/autenticação

| Método/URL | Objetivo | Request | Response/códigos |
|---|---|---|---|
| `GET /api/v1/auth/csrf` | obter token CSRF | nenhum | `200` |
| `POST /api/v1/auth/register` | aceitar cadastro CUSTOMER assíncrono | `RegisterCustomerRequest` | `202`, `400`, `409` email |
| `GET /api/v1/auth/registrations/{userId}` | acompanhar criação do perfil | nenhum | `200` com `PENDING`, `ACTIVE` ou `FAILED`; `404` |
| `POST /api/v1/auth/login` | autenticar/criar sessão | `LoginRequest` | `200`, `400`, `401`, `423` opcional bloqueio |
| `POST /api/v1/auth/logout` | invalidar sessão | CSRF | `204` |
| `GET /api/v1/auth/session` | sessão atual | cookie | `200`, `401` |

### Administrativo

| Método/URL | Permission | Objetivo |
|---|---|---|
| `GET /api/v1/admin/users` | USER_MANAGE | listar/filtrar usuários |
| `GET /api/v1/admin/users/{userId}` | USER_MANAGE | detalhe seguro |
| `PATCH /api/v1/admin/users/{userId}/status` | USER_MANAGE | ativar/desativar |
| `PUT /api/v1/admin/users/{userId}/roles` | USER_MANAGE | substituir roles permitidas |
| `GET /api/v1/admin/roles` | USER_MANAGE | consultar roles/permissions |
| `GET /api/v1/admin/audit-logs` | AUDIT_READ | consultar auditoria |

Não há endpoint para editar permission catalog no MVP.

## 11. DTOs

- `RegisterCustomerRequest`: email, password, fullName, phone?; sem role.
- `LoginRequest`: email, password.
- `CustomerRegistrationResponse`: requestId, userId, customerId?, status.
- `AuthSessionResponse`: userId, customerId?, roles, permissions, authenticated.
- `UserSummaryResponse`, `UserAdminResponse`: sem hash/counters sensíveis desnecessários.
- `UpdateUserStatusRequest`: active.
- `ReplaceUserRolesRequest`: roleCodes allowlisted.
- `RoleResponse`, `PermissionResponse`.
- `AuditLogResponse`: metadata filtrada.

Cadastro converte o DTO HTTP em payload versionado e grava o envelope na outbox; senha e hash nunca são publicados.

## 12. Repositories

Internos:

- `UserRepository`: by id/email, exists normalized, lock/contagem OWNER;
- `RoleRepository`: by codes active;
- `PermissionRepository`: consulta seed;
- `AuditLogRepository`: append e filtros;
- repositories Spring Session pertencem ao adapter.

Nenhum é named interface pública.

## 13. Segurança e transações

- decisões completas em `architecture/SECURITY.md`;
- o `SecurityFilterChain` libera explicitamente apenas CSRF, cadastro, login e leitura pública de catálogo; qualquer rota não declarada é negada;
- sessão e logout exigem autenticação; endpoints administrativos exigem `USER_MANAGE` ou `AUDIT_READ` na rota e novamente via `@PreAuthorize` no controller/application service;
- CSRF usa cookie `XSRF-TOKEN` e header `X-XSRF-TOKEN`, inclusive no cadastro e login;
- CORS aceita credentials somente para origins explícitas em `SPACEFIT_ALLOWED_ORIGINS` e rejeita wildcard;
- o cookie `SPACEFIT_SESSION` é HttpOnly, SameSite=Lax e Secure por padrão; o profile `local` desativa Secure para HTTP local;
- falhas do Spring Security retornam JSON padronizado 401/403 com `correlationId`, sem redirect ou formulário de login;
- tentativas repetidas usam contador e bloqueio temporário, mensagem genérica e comparação BCrypt também para usuário inexistente, inativo ou bloqueado para reduzir enumeração por conteúdo e tempo;
- criação do User pendente e da mensagem na outbox é transacional; a criação do Customer e a ativação posterior são transações idempotentes separadas;
- mudança de role/status e audit ocorre na mesma transação;
- a desativação remove todas as sessões persistidas do principal e o usuário inativo não pode autenticar novamente;
- atribuição de role usa lock/consulta que impede remover último OWNER em concorrência;
- login atualiza counters em transação curta;
- `@PreAuthorize` protege application services administrativos;
- CSRF/CORS/cookie são configurados em infrastructure.

## 14. Eventos

- publica `identity.customer-registration-requested` v1;
- consome `customer.registered` e `customer.registration-failed` v1;
- persiste `customerRegistrationStatus` e `customerId` para autenticar apenas depois da conclusão;
- preserva `eventId`/`correlationId` e usa a tabela compartilhada de idempotência da mensageria.
- `UserRegistered` não foi criado porque ainda não existe consumer real; adicionar o evento antes disso produziria um contrato e acoplamento sem necessidade.
- Quando surgir um consumer, todo evento Identity deverá implementar `IdentityEvent`, usar o envelope padrão e receber testes de contrato do payload e do consumo idempotente.
- `CustomerCreated` é publicado por Customer, não Identity.
- eventos nunca carregam senha, hash, session ID, cookie, token, secret ou credential; um teste arquitetural protege os nomes de campos dos contratos futuros.
- o `correlationId` é propagado da requisição para o caso de uso e gravado sem alteração no `AuditLog`; auditoria não é tratada como evento.
- AuditLog não depende de SNS/SQS.

## 15. Exceptions

- `EmailAlreadyRegisteredException` → `409 EMAIL_ALREADY_REGISTERED`;
- `InvalidCredentialsException` → `401 INVALID_CREDENTIALS` genérico;
- `UserLockedException` → `423` ou `401` conforme política anti-enumeração escolhida;
- `UserNotFoundException` → `404` admin;
- `InactiveRoleException` → `409`;
- `LastOwnerException` → `409 LAST_OWNER_REQUIRED`;
- `AccessDeniedException` → `403`;
- validation → `400`.

## 16. Migrations

Criar schema/tabelas listados em `DATABASE.md`, uniques em email normalizado, joins, índices, role/permission seeds, sessão e AuditLog. Owner/password nunca em migration.

## 17. Testes

- domínio: active/lock/last owner/role;
- password encoder e normalização;
- register atribui CUSTOMER e grava User + solicitação na outbox atomicamente; Customer é criado de forma eventual e idempotente antes da ativação do User;
- request com role OWNER é rejeitado;
- login genérico, session fixation e logout;
- CSRF/CORS/401/403;
- CUSTOMER em endpoint admin → 403;
- OWNER USER_MANAGE → permitido/auditado;
- concorrência removendo último OWNER;
- repository unique email PostgreSQL;
- `ApplicationModules.verify()` e `@ApplicationModuleTest`;
- AuditLog sem secrets.

## 18. Decisões e evoluções

- Sessão server-side foi escolhida sobre JWT para o monólito web.
- Role/Permission é persistida/seeded para evolução; autorização usa authorities.
- User e Customer permanecem separados.
- Futuro: password reset, MFA para OWNER, OAuth, EMPLOYEE/MANAGER, sessões/dispositivos e policy de senha vazada.
- JWT só entra com consumidor real que justifique.
