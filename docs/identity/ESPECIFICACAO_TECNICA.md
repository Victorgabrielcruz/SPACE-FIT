# Módulo Identity — Especificação Técnica Detalhada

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
8. [Segurança: como a "porta" do sistema é trancada](#8-segurança-como-a-porta-do-sistema-é-trancada)
9. [Banco de dados](#9-banco-de-dados)
10. [Como o módulo conversa com os outros módulos](#10-como-o-módulo-conversa-com-os-outros-módulos)
11. [API REST — referência rápida](#11-api-rest--referência-rápida)
12. [Como dar manutenção (guia prático)](#12-como-dar-manutenção-guia-prático)
13. [Glossário](#13-glossário)

---

## 1. Visão geral: para que serve o módulo

O **SPACE-FIT** é um e-commerce organizado como **monolito modular** (um único
deployable, mas dividido internamente em módulos com fronteiras claras, no
estilo *Spring Modulith*). O módulo `identity` é o módulo responsável por
responder a duas perguntas em toda a aplicação:

1. **"Quem é você?"** → autenticação (login/logout, sessão).
2. **"O que você pode fazer?"** → autorização (roles e permissions).

Além disso, ele guarda um **registro de auditoria** (`AuditLog`) de ações
administrativas críticas realizadas em qualquer módulo do sistema (por
exemplo, alteração de estoque, cancelamento de pedido, mudança de role de um
usuário), funcionando como o "livro de ocorrências" do sistema.

### O que o módulo NÃO faz

- Não guarda dados comerciais do cliente (nome de exibição, endereço,
  telefone) — isso é responsabilidade do módulo `customer`.
- Não lida com catálogo, pedidos, pagamentos.
- Não implementa login social (Google/Facebook), MFA (autenticação em duas
  etapas) ou "esqueci minha senha" nesta primeira versão (MVP).
- Não usa JWT (JSON Web Token) — a sessão é controlada pelo próprio servidor
  (ver seção 8).

---

## 2. Onde o código vive

```
code/back/spacefit/src/main/java/com/spacefit/identity/   <- código do módulo
code/back/spacefit/src/test/java/com/spacefit/identity/   <- testes automatizados
docs/identity/TECHNICAL.md                                 <- especificação oficial resumida
docs/identity/TASKS.md                                     <- checklist histórico de implementação
docs/identity/ESPECIFICACAO_TECNICA.md                     <- este documento
docs/architecture/SECURITY.md                              <- matriz de roles x permissions
```

O projeto é um Maven multi-módulo lógico dentro de um único artefato Spring
Boot (`pom.xml` na raiz de `code/back/spacefit`). Não há um `pom.xml` separado
por módulo de negócio — a separação é feita por **pacotes Java** e validada
por testes de arquitetura (`ApplicationModules.verify()` do Spring Modulith).

---

## 3. Arquitetura em camadas (hexagonal)

O módulo segue **arquitetura hexagonal / ports & adapters**, dividida em 4
camadas. A regra de ouro é: **as camadas de dentro nunca conhecem as de
fora**.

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
│  (os "plugues") → Spring Security, Spring Session, mensageria    │
│                 → Depende de: application (implementa os ports)  │
└─────────────────────────────────────────────────────────────────┘
```

Analogia: pense em `domain` como as regras de um jogo de tabuleiro (imutáveis,
não importa em qual mesa você jogue). `application` é o "juiz" que aplica as
regras em uma partida real. `infrastructure` é a mesa, as peças físicas e o
relógio — pode ser trocada (Postgres, outro banco, outro provedor de sessão)
sem alterar as regras do jogo. `api` é a pessoa que fica na porta explicando
as regras para quem chega de fora (o navegador/frontend).

Essa separação é o que permite, por exemplo, trocar o banco de dados ou trocar
Spring Session por outra tecnologia de sessão **sem mexer** em `domain` ou
`application`.

---

## 4. Diagrama de classes

### 4.1 Domínio (regras de negócio)

```mermaid
classDiagram
    class User {
        -UUID id
        -NormalizedEmail email
        -PasswordHash passwordHash
        -boolean active
        -CustomerRegistrationStatus customerRegistrationStatus
        -UUID customerId
        -int failedLoginAttempts
        -Instant lockedUntil
        -Instant lastLoginAt
        -Instant createdAt
        -Instant updatedAt
        -long version
        -Set~Role~ roles
        +registerCustomer(...)$ User
        +registerCustomerPending(...)$ User
        +createManaged(...)$ User
        +completeCustomerRegistration(customerId, now)
        +failCustomerRegistration(now)
        +recordLoginFailure(now, maxAttempts, lockDuration)
        +recordLoginSuccess(now)
        +activate(now)
        +deactivate(anotherOwnerExists, now)
        +replaceRoles(newRoles, anotherOwnerExists, now)
        +isLockedAt(now) boolean
        +hasRole(RoleCode) boolean
        +hasPermission(PermissionCode) boolean
    }

    class Role {
        -UUID id
        -RoleCode code
        -String description
        -boolean active
        -Set~Permission~ permissions
        +requireActive()
        +grants(PermissionCode) boolean
    }

    class Permission {
        -UUID id
        -PermissionCode code
        -String description
    }

    class RoleCode {
        <<enum>>
        CUSTOMER
        OWNER
        EMPLOYEE (reservado)
        MANAGER (reservado)
    }

    class PermissionCode {
        <<enum>>
        USER_MANAGE
        AUDIT_READ
        CART_MANAGE_OWN
        ORDER_CREATE
        ... (matriz completa em SECURITY.md)
    }

    class AuditLog {
        -UUID id
        -UUID userId
        -AuditAction action
        -String resourceType
        -String resourceId
        -Instant timestamp
        -UUID correlationId
        -Map metadata
    }

    class AuditAction {
        <<enum>>
        USER_ROLE_CHANGED
        USER_STATUS_CHANGED
        OWNER_BOOTSTRAPPED
        ORDER_CANCELLED
        ... (allowlist de metadata por ação)
    }

    class NormalizedEmail {
        -String value
        +of(raw)$ NormalizedEmail
        +value() String
    }

    class PasswordHash {
        -String value
    }

    class Actor {
        -UUID userId
        -ActorType type
        -Set~String~ authorities
    }

    class ActorType {
        <<enum>>
        USER
        SYSTEM
    }

    User "*" -- "*" Role
    Role "*" -- "*" Permission
    User "1" --> "0..*" AuditLog : actor (por userId)
    User --> NormalizedEmail
    User --> PasswordHash
    User --> RoleCode
    Role --> RoleCode
    Permission --> PermissionCode
    AuditLog --> AuditAction
```

### 4.2 Aplicação (casos de uso) e Infraestrutura (adapters)

```mermaid
classDiagram
    class IdentityQueryApi {
        <<interface>>
        +findUserStatus(userId) Optional~IdentityUserStatus~
    }
    class IdentityQueryService {
        +findUserStatus(userId) Optional~IdentityUserStatus~
    }
    IdentityQueryApi <|.. IdentityQueryService

    class RegisterCustomerAccount {
        +register(RegisterCustomerCommand) CustomerRegistrationView
        +status(userId) CustomerRegistrationView
    }
    class AuthenticationService {
        +login(LoginCommand) AuthSessionView
        +logout()
        +getCurrentSession() AuthSessionView
    }
    class UserManagementService {
        +list(actor, criteria, page) PageResult~UserAdminView~
        +get(actor, userId) UserAdminView
        +updateStatus(actor, userId, active, correlationId) UserAdminView
        +replaceRoles(actor, userId, codes, correlationId) UserAdminView
    }
    class AuditApplicationService {
        +record(actorId, action, resourceType, resourceId, correlationId, metadata)
        +search(criteria, page) PageResult~AuditLogView~
    }
    class BootstrapFirstOwner {
        +bootstrap(OwnerBootstrapCommand) OwnerBootstrapResult
    }
    class RoleQueryService {
        +listRoles() List~RoleView~
    }

    class UserRepository {
        <<interface>>
        +findById(id) Optional~User~
        +findByEmail(email) Optional~User~
        +save(user)
        +existsAnotherActiveOwner(userId) boolean
        +search(criteria, page) PageResult~User~
    }
    class RoleRepository {
        <<interface>>
        +findByCode(code) Optional~Role~
        +findAllByCode(codes) Set~Role~
    }
    class AuditLogRepository {
        <<interface>>
        +save(auditLog)
        +search(criteria, page) PageResult~AuditLogView~
    }
    class AuthenticationPort {
        <<interface>>
        +authenticate(email, rawPassword) boolean
    }
    class SessionPort {
        <<interface>>
        +establishOrRotate(user, customerId) AuthSessionView
        +invalidate()
        +invalidateAllForPrincipal(email)
        +current() Optional~AuthSessionView~
    }
    class PasswordHashingPort {
        <<interface>>
        +encode(rawPassword) PasswordHash
    }

    class UserRepositoryAdapter
    class RoleRepositoryAdapter
    class AuditLogRepositoryAdapter
    class AuthenticationManagerAdapter
    class SpringSessionAdapter
    class PasswordHashingAdapter

    RegisterCustomerAccount --> UserRepository
    RegisterCustomerAccount --> RoleRepository
    RegisterCustomerAccount --> PasswordHashingPort
    AuthenticationService --> UserRepository
    AuthenticationService --> AuthenticationPort
    AuthenticationService --> SessionPort
    UserManagementService --> UserRepository
    UserManagementService --> RoleRepository
    UserManagementService --> AuditApplicationService
    UserManagementService --> SessionPort

    UserRepository <|.. UserRepositoryAdapter
    RoleRepository <|.. RoleRepositoryAdapter
    AuditLogRepository <|.. AuditLogRepositoryAdapter
    AuthenticationPort <|.. AuthenticationManagerAdapter
    SessionPort <|.. SpringSessionAdapter
    PasswordHashingPort <|.. PasswordHashingAdapter

    class AuthController {
        +csrf() CsrfResponse
        +register(RegisterCustomerRequest) CustomerRegistrationResponse
        +registrationStatus(userId) CustomerRegistrationResponse
        +login(LoginRequest) AuthSessionResponse
        +logout()
        +session() AuthSessionResponse
    }
    class AdminUserController
    class AdminRoleController
    class AdminAuditController

    AuthController --> RegisterCustomerAccount
    AuthController --> AuthenticationService
    AdminUserController --> UserManagementService
    AdminRoleController --> RoleQueryService
    AdminAuditController --> AuditApplicationService
```

> Os diagramas usam a sintaxe **Mermaid**, renderizada automaticamente pelo
> GitHub e por editores como VS Code (extensão "Markdown Preview Mermaid
> Support"). Se precisar de PlantUML, o `TECHNICAL.md` já traz uma versão
> reduzida em `@startuml`.

---

## 5. Passeio guiado pelos pacotes

```
com.spacefit.identity
│
├── IdentityQueryApi.java          → único ponto público exposto para outros módulos
├── IdentityUserStatus.java        → DTO de retorno da IdentityQueryApi (id, active, authorities)
├── package-info.java              → declara o módulo para o Spring Modulith
│
├── domain/                        → regras de negócio puras (sem @Service, sem JPA)
│   ├── user/
│   │   ├── User.java              → Aggregate Root: usuário técnico do sistema
│   │   ├── NormalizedEmail.java   → Value Object: e-mail normalizado (lowercase/trim)
│   │   ├── PasswordHash.java      → Value Object: hash de senha (nunca a senha em texto puro)
│   │   ├── CustomerRegistrationStatus.java → enum PENDING/ACTIVE/FAILED/NOT_APPLICABLE
│   │   ├── UserInactiveException.java
│   │   ├── UserLockedException.java
│   │   └── LastOwnerException.java → protege o último OWNER do sistema
│   ├── authorization/
│   │   ├── Role.java              → papel (ex: CUSTOMER, OWNER) com conjunto de Permissions
│   │   ├── RoleCode.java          → enum dos códigos de papel
│   │   ├── Permission.java        → uma permissão concedida por um Role
│   │   ├── PermissionCode.java    → enum com o catálogo completo de permissões do sistema
│   │   ├── Actor.java             → "quem está fazendo a ação agora" (para auditoria/autorização)
│   │   ├── ActorType.java         → USER ou SYSTEM
│   │   └── InactiveRoleException.java
│   └── audit/
│       ├── AuditLog.java          → registro append-only de uma ação crítica
│       ├── AuditAction.java       → enum das ações auditáveis + chaves de metadata permitidas
│       └── InvalidAuditMetadataException.java
│
├── application/                   → casos de uso (orquestram domain + ports)
│   ├── RegisterCustomerAccount.java   → caso de uso: cadastro público de cliente
│   ├── AuthenticationService.java     → caso de uso: login/logout/sessão atual
│   ├── UserManagementService.java     → casos de uso administrativos de usuário
│   ├── AuditApplicationService.java   → grava/consulta AuditLog
│   ├── BootstrapFirstOwner.java       → cria o primeiro usuário OWNER do sistema
│   ├── RoleQueryService.java          → lista roles/permissions
│   ├── IdentityQueryService.java      → implementa IdentityQueryApi
│   ├── IdentityAuditApiAdapter.java   → implementa o contrato compartilhado AuditApi
│   ├── ActorAuthorization.java        → helper para checar permission de um Actor
│   ├── model/                         → DTOs internos (commands, views, critérios de busca)
│   ├── port/                          → interfaces que a infraestrutura precisa implementar
│   └── *Exception.java                → exceções de aplicação (mapeadas para HTTP na camada api)
│
├── infrastructure/                → "plugues" técnicos
│   ├── persistence/                → JPA: Entities + Repositories Spring Data + Adapters
│   ├── security/                   → Spring Security: filtro, encoder, authentication provider
│   ├── session/                    → Spring Session: adapter de sessão
│   ├── messaging/                  → consumidor de eventos de cadastro do Customer
│   ├── bootstrap/                  → cria o primeiro OWNER na subida da aplicação
│   └── config/                     → configurações/properties do módulo
│
├── api/                            → camada HTTP (REST)
│   ├── auth/                       → endpoints públicos (csrf, register, login, logout, session)
│   ├── admin/                      → endpoints administrativos (users, roles, audit-logs)
│   └── common/                     → tratamento de erro, correlationId, paginação
│
└── event/                          → contrato-base para futuros eventos publicados por Identity
```

---

## 6. Fluxos principais passo a passo

### 6.1 Cadastro público de cliente (`POST /api/v1/auth/register`)

Esse fluxo é **assíncrono** porque o cadastro do perfil comercial vive em
outro módulo (`customer`), e os dois módulos não podem se acoplar diretamente
(regra do monolito modular: sem dependência Java direta entre módulos de
negócio, apenas por mensagens).

```
1. Frontend chama POST /api/v1/auth/register (email, senha, nome, telefone)
2. AuthController.register(...)
3. RegisterCustomerAccount.register(command):
     a. Normaliza e valida o e-mail (NormalizedEmail.of)
     b. Verifica se já existe usuário com esse e-mail → 409 se existir
     c. Busca o Role CUSTOMER (nunca aceita role vinda do request)
     d. Gera o hash da senha (PasswordHashingPort) — a senha em texto puro
        nunca é salva nem logada
     e. Cria um User com status PENDING (User.registerCustomerPending)
     f. Salva o User no banco (transação)
     g. Publica o evento "identity.customer-registration-requested" v1
        na mesma transação (outbox pattern)
4. Resposta 202 ACCEPTED com status PENDING e um link para consultar o status
5. [Assíncrono] O módulo Customer consome o evento, cria o perfil comercial
   e publica de volta "customer.registered" (sucesso) ou
   "customer.registration-failed" (falha)
6. CustomerRegistrationOutcomeHandler consome esse retorno:
     - sucesso → User.completeCustomerRegistration(customerId) → active=true
     - falha   → User.failCustomerRegistration() → active=false, status=FAILED
7. Frontend consulta GET /api/v1/auth/registrations/{userId} até
   status virar ACTIVE (pode logar) ou FAILED (precisa tentar de novo)
```

Por que isso é assíncrono e não uma simples transação? Porque `identity` e
`customer` são módulos diferentes com bancos/tabelas separados logicamente;
se fosse uma única transação síncrona, os módulos ficariam fortemente
acoplados, quebrando a regra de modularidade do projeto.

### 6.2 Login (`POST /api/v1/auth/login`)

```
1. AuthController.login(email, senha)
2. AuthenticationService.login(command):
     a. Normaliza o e-mail e busca o User
     b. Delega a validação da senha para AuthenticationPort (Spring Security
        AuthenticationManager, que usa BCrypt por baixo dos panos)
     c. Se o usuário não existe, está inativo, bloqueado ou a senha é
        inválida → sempre lança InvalidCredentialsException genérica
        (nunca revela qual dos motivos foi — anti-enumeração de e-mail)
     d. Se a senha bate: User.recordLoginSuccess() zera contadores de falha
     e. Se a senha não bate: User.recordLoginFailure() incrementa contador;
        ao atingir o limite, bloqueia temporariamente (lockedUntil)
     f. SessionPort.establishOrRotate(user, customerId): cria uma sessão
        nova (rotaciona o ID da sessão para evitar "session fixation") e
        associa o SecurityContext (usuário autenticado) a ela
3. Resposta 200 com AuthSessionResponse (roles, permissions, authenticated)
   e um cookie de sessão (SPACEFIT_SESSION)
```

### 6.3 Alterar roles de um usuário (admin)

```
1. PUT /api/v1/admin/roles/{userId} exige authority USER_MANAGE
2. UserManagementService.replaceRoles(actor, userId, codes, correlationId):
     a. Confere USER_MANAGE via @PreAuthorize + ActorAuthorization
     b. Busca o User e valida se todos os RoleCode pedidos existem/estão ativos
     c. User.replaceRoles(...) → se o usuário for o último OWNER ativo e a
        nova lista não contiver OWNER, lança LastOwnerException (409)
     d. Salva o usuário e grava um AuditLog (USER_ROLE_CHANGED) na MESMA
        transação — se a auditoria falhar, a alteração de role é revertida
```

---

## 7. Regras de negócio importantes

| # | Regra | Onde está implementada |
|---|-------|-------------------------|
| 1 | E-mail é sempre normalizado (trim + lowercase) e único | `NormalizedEmail`, `UserRepository` |
| 2 | Senha em texto puro nunca é persistida/logada; só o hash (BCrypt) | `PasswordHash`, `PasswordHashingPort`, `PasswordInput` (limpa o array de char após uso) |
| 3 | Cadastro público **sempre** vira `CUSTOMER`; nunca aceita `role` vinda do request | `RegisterCustomerAccount` |
| 4 | Usuário inativo ou bloqueado não autentica | `User.recordLoginSuccess/Failure`, `AuthenticationService` |
| 5 | Falha de login usa mensagem genérica (não revela se e-mail existe) | `InvalidCredentialsException` |
| 6 | Login bem-sucedido rotaciona o ID de sessão (evita session fixation) | `SessionPort.establishOrRotate`, config `sessionFixation(changeSessionId())` |
| 7 | Logout invalida a sessão no servidor | `AuthenticationService.logout`, `SessionPort.invalidate` |
| 8 | O **último OWNER ativo** não pode ser desativado nem perder o papel OWNER | `User.protectLastOwner`, `LastOwnerException` |
| 9 | Papéis reservados (`EMPLOYEE`, `MANAGER`) não podem ser atribuídos enquanto inativos | `Role.requireActive`, `InactiveRoleException` |
| 10 | Toda mudança de role/status gera `AuditLog` na mesma transação | `UserManagementService` |
| 11 | Metadata do `AuditLog` só aceita chaves da allowlist de cada `AuditAction` | `AuditAction.allowedMetadataKeys()` |
| 12 | Desativar um usuário invalida todas as sessões ativas dele | `UserManagementService.updateStatus` → `SessionPort.invalidateAllForPrincipal` |

---

## 8. Segurança: como a "porta" do sistema é trancada

- **Modelo de sessão**: sessão de servidor (Spring Session + JDBC), não JWT.
  A cada requisição autenticada, o navegador envia um cookie
  `SPACEFIT_SESSION` (HttpOnly, SameSite=Lax, Secure em produção) e o servidor
  consulta a sessão no banco.
- **CSRF (Cross-Site Request Forgery)**: como a autenticação é por cookie, o
  sistema exige um token CSRF (`XSRF-TOKEN` no cookie, `X-XSRF-TOKEN` no
  header) em requisições que alteram estado (POST/PUT/PATCH/DELETE),
  inclusive `/register` e `/login`.
- **CORS**: só origens explicitamente configuradas em
  `SPACEFIT_ALLOWED_ORIGINS` podem chamar a API com credenciais; wildcard
  (`*`) nunca é aceito junto com `allowCredentials=true`.
- **Autorização em duas camadas**: a rota é protegida no
  `SecurityFilterChain` (`IdentitySecurityConfiguration`, ex:
  `.hasAuthority("USER_MANAGE")`) **e** de novo no método da camada
  `application` via `@PreAuthorize`, como defesa em profundidade.
- **Deny-by-default**: qualquer rota não listada explicitamente é negada
  (`anyRequest().denyAll()`).
- **Anti-enumeração de e-mail**: tentar logar com e-mail inexistente, senha
  errada ou usuário bloqueado sempre retorna a mesma mensagem/erro genérico,
  para dificultar descobrir quais e-mails estão cadastrados.

---

## 9. Banco de dados

Consulte `docs/architecture/DATABASE.md` para o schema completo. Resumo das
tabelas principais deste módulo (schema `identity`):

| Tabela | Papel |
|---|---|
| `app_user` | Usuários técnicos (e-mail normalizado, hash, status, contadores) |
| `role` | Papéis (CUSTOMER, OWNER, ...) |
| `permission` | Catálogo de permissões |
| `user_role` | Associação N:N entre `app_user` e `role` |
| `role_permission` | Associação N:N entre `role` e `permission` |
| `audit_log` | Log append-only de ações críticas |
| tabelas do Spring Session | Sessões ativas (gerenciadas pela biblioteca, não por entidades de domínio) |

O mapeamento JPA fica isolado em `infrastructure/persistence` (`UserEntity`,
`RoleEntity`, `PermissionEntity`, `AuditLogEntity`) — o `domain.User` **nunca**
é uma entidade JPA; existe um `IdentityPersistenceMapper` que converte entre
o objeto de domínio e a entidade JPA.

---

## 10. Como o módulo conversa com os outros módulos

Identity **não tem nenhuma dependência Java direta** de outros módulos de
negócio (como `customer`). A comunicação acontece por dois canais:

1. **`IdentityQueryApi`** (named interface pública): outros módulos podem
   perguntar "esse `userId` está ativo? quais authorities ele tem?" sem
   acessar a tabela `app_user` diretamente. Nunca retorna o e-mail, hash ou
   contadores de login.
2. **Mensageria (`com.spacefit.messaging`)**: Identity publica
   `identity.customer-registration-requested` e consome
   `customer.registered` / `customer.registration-failed`. Isso é o
   "outbox pattern": a mensagem é gravada na mesma transação do `User`
   pendente, garantindo que nunca se perca um cadastro por falha de rede.
3. **`shared`**: contratos técnicos comuns como `AuditApi` (Identity
   implementa e é o dono da tabela `audit_log`, mas qualquer módulo pode
   chamar para registrar uma auditoria) e `CurrentActor`/`CorrelationContext`
   (identifica quem está autenticado e o ID de correlação da requisição,
   usado para rastrear uma ação de ponta a ponta nos logs).

---

## 11. API REST — referência rápida

### Pública / autenticação

| Método | Rota | O que faz | Códigos possíveis |
|---|---|---|---|
| GET | `/api/v1/auth/csrf` | Retorna/inicializa o token CSRF | 200 |
| POST | `/api/v1/auth/register` | Aceita cadastro de CUSTOMER (assíncrono) | 202, 400, 409 |
| GET | `/api/v1/auth/registrations/{userId}` | Consulta status do cadastro (PENDING/ACTIVE/FAILED) | 200, 404 |
| POST | `/api/v1/auth/login` | Autentica e cria sessão | 200, 400, 401, 423 |
| POST | `/api/v1/auth/logout` | Invalida a sessão atual | 204 |
| GET | `/api/v1/auth/session` | Retorna a identidade autenticada atual | 200, 401 |

### Administrativa (exige permission)

| Método | Rota | Permission | O que faz |
|---|---|---|---|
| GET | `/api/v1/admin/users` | `USER_MANAGE` | Lista/filtra usuários |
| GET | `/api/v1/admin/users/{userId}` | `USER_MANAGE` | Detalhe de um usuário |
| PATCH | `/api/v1/admin/users/{userId}/status` | `USER_MANAGE` | Ativa/desativa usuário |
| PUT | `/api/v1/admin/users/{userId}/roles` | `USER_MANAGE` | Substitui os roles do usuário |
| GET | `/api/v1/admin/roles` | `USER_MANAGE` | Lista roles/permissions disponíveis |
| GET | `/api/v1/admin/audit-logs` | `AUDIT_READ` | Consulta o log de auditoria (paginado/filtrado) |

---

## 12. Como dar manutenção (guia prático)

**Quero adicionar uma nova permission:**
1. Adicione o valor no enum `PermissionCode`.
2. Crie a migration Flyway (schema `identity`) inserindo a permission e a
   associação com o(s) role(s) adequados.
3. Use `.hasAuthority("NOVA_PERMISSION")` no `IdentitySecurityConfiguration`
   e/ou `@PreAuthorize("hasAuthority('NOVA_PERMISSION')")` no service.
4. Atualize `docs/architecture/SECURITY.md` (matriz de permissões).

**Quero adicionar um novo endpoint administrativo:**
1. Crie o método no controller (`api/admin`).
2. Delegue para um método de um `application` service já existente ou crie um
   novo caso de uso.
3. Proteja a rota no `SecurityFilterChain` **e** com `@PreAuthorize` no
   service.
4. Escreva/gere DTOs de request/response em `api/admin`.
5. Adicione testes (unitários no domínio, de integração no controller).

**Quero investigar um bug de autenticação:**
1. Veja `AuthenticationService.login` (fluxo de negócio).
2. Veja `IdentityAuthenticationProvider`/`AuthenticationManagerAdapter`
   (onde o Spring Security realmente compara o hash da senha).
3. Veja `SpringSessionAdapter` (como a sessão é criada/rotacionada).
4. Verifique o `AuditLog`/logs de correlação (`correlationId`) para rastrear
   a requisição de ponta a ponta.

**Nunca faça isso:**
- Não exponha `User`, `passwordHash` ou contadores de login fora do módulo.
- Não aceite `role`/`permission` vindos de request de cadastro público.
- Não crie dependência Java direta com o módulo `customer` — use mensageria.
- Não coloque segredos (senha, hash, token, cookie) em `AuditLog` ou em
  eventos publicados.

---

## 13. Glossário

| Termo | Significado |
|---|---|
| **Monolito modular** | Uma aplicação que roda como um único processo/deploy, mas cujo código é organizado internamente em módulos com fronteiras bem definidas (como se fossem "microsserviços dentro de casa"). |
| **Spring Modulith** | Extensão do Spring que verifica, em tempo de teste, se os módulos respeitam as fronteiras definidas (ex.: proíbe que um módulo acesse classes internas de outro). |
| **Arquitetura hexagonal (Ports & Adapters)** | Estilo de arquitetura em que as regras de negócio (`domain`/`application`) ficam isoladas de detalhes técnicos (banco, framework web) por meio de interfaces ("ports") implementadas por adaptadores ("adapters"). |
| **Aggregate / Aggregate Root** | Conceito de Domain-Driven Design (DDD): um conjunto de objetos tratado como uma unidade, com um objeto "raiz" (aqui, `User`) que garante todas as regras de consistência internas. |
| **Value Object (VO)** | Objeto que representa um valor (não uma entidade com identidade própria), imutável e comparado pelo conteúdo — ex.: `NormalizedEmail`, `PasswordHash`. |
| **DTO (Data Transfer Object)** | Objeto simples usado só para transportar dados entre camadas (ex.: request/response HTTP), sem lógica de negócio. |
| **Port** | Interface definida pela camada `application` que descreve um contrato que a infraestrutura precisa cumprir (ex.: `SessionPort`, `PasswordHashingPort`). |
| **Adapter** | Implementação concreta de um `Port`, usando uma tecnologia específica (ex.: `SpringSessionAdapter` implementa `SessionPort` usando Spring Session). |
| **Named interface** | Um pacote/classe explicitamente marcado como a "porta pública" de um módulo Spring Modulith, que outros módulos têm permissão de importar (aqui, `IdentityQueryApi`). |
| **Role** | Papel/perfil de um usuário no sistema (ex.: `CUSTOMER`, `OWNER`), que agrupa um conjunto de `Permission`. |
| **Permission (authority)** | Uma permissão granular e específica (ex.: `USER_MANAGE`, `ORDER_CANCEL`) que autoriza uma ação concreta. No Spring Security isso é chamado de "authority". |
| **RBAC (Role-Based Access Control)** | Modelo de controle de acesso baseado em papéis: o usuário tem roles, e os roles concedem permissions. |
| **BCrypt** | Algoritmo de hash de senha, projetado para ser lento de propósito (dificulta ataques de força bruta). Usado via `DelegatingPasswordEncoder` do Spring Security. |
| **Hash** | Resultado de uma função matemática que transforma a senha original em uma string irreversível; usado para nunca guardar a senha em texto puro. |
| **Session fixation** | Ataque em que um invasor força a vítima a usar um ID de sessão conhecido; mitigado rotacionando o ID da sessão a cada login bem-sucedido. |
| **CSRF (Cross-Site Request Forgery)** | Ataque em que um site malicioso induz o navegador da vítima (já autenticado) a enviar uma requisição indesejada para o sistema. Mitigado com token CSRF. |
| **CORS (Cross-Origin Resource Sharing)** | Mecanismo do navegador que controla quais origens (domínios) podem chamar a API via JavaScript. |
| **Enumeração de e-mail (user enumeration)** | Técnica de ataque em que o atacante descobre quais e-mails estão cadastrados observando diferenças nas respostas de erro do sistema. |
| **Outbox pattern** | Padrão em que uma mensagem/evento é gravada na mesma transação de banco da operação de negócio, garantindo que a mensagem só existe se a operação também foi salva (evita perda de eventos). |
| **Idempotente / Idempotência** | Propriedade de uma operação que pode ser executada mais de uma vez sem causar efeitos colaterais adicionais (importante ao reprocessar mensagens). |
| **Correlation ID** | Identificador único gerado por requisição, propagado entre módulos/eventos/logs para permitir rastrear todo o caminho de uma ação (ex.: do clique do usuário até a gravação no `AuditLog`). |
| **Append-only** | Estrutura de dados/tabela em que só é permitido inserir novos registros; nunca se atualiza ou apaga um registro existente (usado no `AuditLog` para preservar histórico confiável). |
| **Allowlist (lista de permissão)** | Lista explícita do que é permitido; tudo que não está na lista é bloqueado por padrão (oposto de blocklist). |
| **Optimistic locking (bloqueio otimista)** | Estratégia de controle de concorrência em banco de dados usando um campo de versão (`version`); se dois processos tentarem salvar a mesma linha ao mesmo tempo, um deles falha, evitando sobrescrita silenciosa. |
| **Bootstrap** | Processo de inicialização/configuração inicial do sistema — aqui, criar o primeiro usuário `OWNER` quando o sistema é implantado pela primeira vez. |
| **MVP (Minimum Viable Product)** | Versão mínima do produto, com o essencial funcionando, deixando funcionalidades extras para depois (ex.: MFA, OAuth, reset de senha). |
| **JWT (JSON Web Token)** | Um formato de token autocontido usado para autenticação sem estado no servidor; este módulo optou por sessão de servidor em vez de JWT. |
| **HttpOnly (cookie)** | Atributo de cookie que impede o JavaScript no navegador de ler seu valor, reduzindo o risco de roubo de sessão via XSS. |
| **SameSite (cookie)** | Atributo de cookie que restringe o envio do cookie em requisições vindas de outros sites, ajudando a mitigar CSRF. |
| **@PreAuthorize** | Anotação do Spring Security que verifica, antes de executar um método, se o usuário autenticado tem a permissão exigida. |
| **@Transactional** | Anotação do Spring que garante que um conjunto de operações de banco execute como uma única transação (tudo ou nada). |
| **Flyway** | Ferramenta de migração de banco de dados versionada (os arquivos SQL numerados que criam/alteram tabelas de forma controlada). |
| **Spring Session (JDBC)** | Biblioteca que armazena o estado da sessão HTTP no banco de dados em vez de na memória do servidor, permitindo múltiplas instâncias da aplicação compartilharem sessões. |
| **SecurityContext** | Objeto do Spring Security que guarda quem está autenticado na requisição/sessão atual. |
| **Javadoc** | Formato padrão de comentário de documentação em Java (`/** ... */`), usado para gerar documentação de API automaticamente e para explicar classes/métodos no próprio código. |

---

*Documento gerado como parte da iniciativa de documentação técnica do módulo
`identity`. Mantenha-o atualizado sempre que o comportamento do módulo mudar
— um documento desatualizado é pior do que nenhum documento.*
