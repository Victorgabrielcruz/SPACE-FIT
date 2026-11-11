# Space Fit — Segurança, Autenticação e Autorização

> **Classificação documental:** CANONICAL para a arquitetura geral de segurança. Referências a PickupCode pertencem ao modelo anterior e estão CONFLICTING com ADR-001/BR-032; a recuperação de senha aprovada é regida por [`security-requirements.md`](./security-requirements.md), ADR-006 e pelas pendências ainda abertas.

## 1. Princípios

1. Segurança é obrigatória no backend.
2. Toda entrada é não confiável, inclusive frontend oficial.
3. Autenticação não substitui autorização.
4. Role/permission não substitui ownership.
5. Negar por padrão; liberar explicitamente.
6. DTO público contém apenas campos que o cliente pode controlar.
7. Operação crítica exige defesa na rota e no caso de uso.
8. Segredos, credenciais e PickupCode nunca são logados.

Ocultar “Alterar estoque” no frontend melhora UX, mas o backend ainda deve responder `403` a um CUSTOMER que chamar a URL manualmente.

## 2. Decisão de autenticação

### Escolha: sessão server-side

O MVP usa Spring Security com sessão persistida no PostgreSQL (Spring Session JDBC ou adapter equivalente controlado por migration), identificada por cookie seguro.

Justificativa:

- monólito e storefront web não precisam de JWT distribuído;
- logout/revogação são imediatos;
- authorities não ficam congeladas em token longo;
- reduz complexidade de access/refresh token;
- sessão sobrevive ao restart quando persistida.

JWT pode ser avaliado se surgir aplicativo mobile/API third-party. Não implementar ambos no MVP.

### Cookie/session

- `HttpOnly=true`;
- `Secure=true` fora de ambiente local;
- `SameSite=Lax` no deploy same-site;
- nome sem revelar framework, por exemplo `SPACEFIT_SESSION`;
- path `/`;
- ID rotacionado no login (session fixation protection);
- timeout idle inicial de 2 horas, configurável;
- logout invalida no servidor e expira cookie;
- “remember me” não faz parte do MVP.

Se frontend e API forem cross-site, revisar SameSite/CORS/CSRF antes de mudar para `None`; nunca fazer mudança isolada.

## 3. Password hashing

- `DelegatingPasswordEncoder` com BCrypt como encoding atual;
- strength inicial `12`, medido no hardware real;
- hash inclui prefixo do encoder, permitindo migração;
- senha nunca é criptografada reversivelmente;
- senha nunca aparece em evento, log, AuditLog ou response;
- comparar somente via `PasswordEncoder.matches`;
- rehash no login quando parâmetros ficarem desatualizados.

Política inicial:

- 12 a 64 caracteres;
- permitir passphrases e caracteres Unicode;
- não exigir composição artificial de símbolo/número/maiúscula;
- bloquear senhas muito comuns quando houver lista local segura;
- mensagem de login é genérica para email/senha inválidos.

## 4. Fluxos de autenticação

### Cadastro CUSTOMER

```text
POST /api/v1/auth/register
  ↓
validar DTO allowlist
  ↓
normalizar email e verificar unique
  ↓
criar User com CUSTOMER (servidor)
  ↓
salvar solicitação na outbox na mesma transação
  ↓
commit e retornar 202/PENDING
  ↓
Customer consome a mensagem e cria o perfil
  ↓
Identity consome o resultado e ativa o User
  ↓
cliente consulta status e realiza login
```

Request não possui `role` ou `permissions`. Campo desconhecido sensível deve ser rejeitado ou ignorado de forma consistente; preferir rejeitar propriedades desconhecidas em requests de segurança.

Decisão atual: cadastro é assíncrono e não autentica automaticamente. A response retorna `202 Accepted` com status `PENDING`; somente após `ACTIVE` o login é permitido. Falha permanente deixa o User inativo com status `FAILED`.

### Login

`POST /api/v1/auth/login` recebe email/senha, autentica por `AuthenticationManager`, migra session ID, carrega authorities e retorna `AuthSessionResponse` sem hash.

- resposta inválida genérica;
- falhas incrementam controle por conta normalizada;
- bloqueio temporário/backoff após tentativas repetidas;
- sucesso limpa contador e registra `lastLoginAt`;
- não revelar se email existe;
- AuditLog para login administrativo relevante, sem senha.

### Logout

`POST /api/v1/auth/logout` exige CSRF, invalida sessão no servidor, limpa SecurityContext e cookie. Sempre pode retornar `204` para não expor estado anterior.

### Sessão atual

`GET /api/v1/auth/session` retorna userId, customerId quando aplicável, role codes e permissions públicas necessárias à UI. Não retorna dados internos de sessão.

### Revogação após mudança de roles

O principal autenticado mantém um snapshot de roles/permissions na sessão. A desativação de usuário invalida suas sessões. Após uma substituição efetiva de roles, `UserManagementService.replaceRoles` também invalida todas as sessões do principal pelo `SessionPort`, inclusive em elevação de privilégio. Uma substituição sem mudança não revoga sessões nem gera novo evento de auditoria. Se a invalidação falhar, a exceção é propagada e a transação de alteração de roles e auditoria é revertida.

O teste de integração de `TASK-IDENTITY-HARDENING-004` cria duas sessões JDBC com `USER_MANAGE` antes da redução para `CUSTOMER` e comprova que ambas deixam de ser recuperáveis após a alteração. A evidência e o comportamento foram revisados e confirmados pelo owner em 2026-09-24; `RISK-SEC-002` permanece aberto para risco residual e validação transversal. A política após password reset foi [decidida em PEND-TECH-002](../09-management/decisions/owner-recovery-session-policy-2026-11-05.md): revogar todas as sessões e exigir login normal; integração e validação do reset continuam pendentes. A revogação não cancela uma requisição que já esteja em andamento com um `SecurityContext` carregado antes da alteração.

## 5. CSRF e CORS

Como autenticação usa cookie, todos os métodos mutáveis exigem CSRF.

- endpoint `GET /api/v1/auth/csrf` ou token cookie padrão fornece token ao frontend;
- frontend envia `X-XSRF-TOKEN`/header configurado;
- login, logout e cadastro também seguem política CSRF compatível;
- GET/HEAD/OPTIONS não mudam estado;
- desabilitar CSRF globalmente é proibido.

CORS:

- origins vêm de allowlist `SPACEFIT_ALLOWED_ORIGINS`;
- wildcard `*` é proibido com credentials;
- métodos/headers mínimos;
- preflight não autentica negócio;
- local permite apenas origins de desenvolvimento explícitas.

## 6. SecurityFilterChain

Configuração conceitual em ordem específica:

1. correlation/erro técnico;
2. headers de segurança e CORS;
3. CSRF;
4. sessão/SecurityContext;
5. autenticação;
6. autorização de request;
7. handlers JSON de 401/403.

Política de rotas:

| Rota | Regra |
|---|---|
| `POST /api/v1/auth/register` | público + CSRF/política antiabuso |
| `POST /api/v1/auth/login` | público + CSRF/política antiabuso |
| `GET /api/v1/auth/csrf` | público |
| catálogo GET público | `permitAll`, retorna somente ativos |
| `/api/v1/cart/**` | CUSTOMER autenticado + ownership |
| `/api/v1/checkout` | CUSTOMER + `ORDER_CREATE` |
| `POST /api/v1/orders/{orderId}/payment-attempts` | CUSTOMER own + `ORDER_CREATE` + CSRF; amount/status/outcome proibidos |
| `/api/v1/orders/**` | CUSTOMER own ou permission admin específica |
| `POST /api/v1/payments/webhooks/mercado-pago` | público sem sessão/CSRF, mas assinatura `x-signature` e `x-request-id` obrigatória |
| `/api/v1/customers/me/**` | CUSTOMER own |
| `POST /api/v1/admin/products` | `PRODUCT_CREATE` na filter chain, antes da leitura do corpo; method security permanece |
| `/api/v1/admin/**` | autenticado + authority por método/caso de uso |
| qualquer outra | deny by default |

`/api/v1/admin/**` não usa apenas role OWNER de forma genérica; cada método recebe permission específica para preparar EMPLOYEE/MANAGER. A regra específica de criação de produto nega CUSTOMER com `403` mesmo quando o JSON é inválido; para quem possui `PRODUCT_CREATE`, validação de corpo inválido continua retornando `400`.

Em `POST /api/v1/admin/products`, o CSRF é verificado antes da autorização HTTP. Com CSRF válido, uma sessão ausente resulta em `401`; para sessão autenticada sem `PRODUCT_CREATE`, a autorização HTTP resulta em `403` antes de parsing ou Bean Validation, sem chamar a criação no caso de uso. Só após essa fronteira um ator autorizado recebe `400` por JSON malformado ou violação de Bean Validation e pode alcançar regras de domínio. `@PreAuthorize` no controller e em `ProductApplicationService.create` permanece como defesa adicional. A [evidência da TASK-QUALITY-GATE-003](../../support/evidence/testing/task-quality-gate-003-2026-09-25.md) verifica essa precedência; ela não substitui o gate backend integral.

## 7. Roles

### Ativas no MVP

- `CUSTOMER`;
- `OWNER`.

### Preparadas, não concedidas automaticamente

- `EMPLOYEE`;
- `MANAGER`.

Roles são grupos de permissions. Código de aplicação verifica authorities/permissions. Prefixos `ROLE_` podem existir internamente no Spring Security, mas o contrato de negócio usa os codes acima.

Cadastro público sempre atribui CUSTOMER. Somente OWNER com `USER_MANAGE` pode alterar roles, e nunca por endpoint de atualização do próprio perfil.

## 8. Permissions

### Catálogo

- `CATALOG_READ`;
- `CATEGORY_CREATE`, `CATEGORY_UPDATE`, `CATEGORY_ACTIVATE`, `CATEGORY_DEACTIVATE`;
- `PRODUCT_CREATE`, `PRODUCT_UPDATE`, `PRODUCT_ACTIVATE`, `PRODUCT_DEACTIVATE`;
- `VARIANT_MANAGE`, `IMAGE_MANAGE`, `LABEL_MANAGE`;
- `STOCK_READ`, `STOCK_ENTRY`, `STOCK_EXIT`, `STOCK_ADJUST`, `STOCK_MOVEMENT_READ`.

### Customer/Cart/Order

- `CUSTOMER_READ_OWN`, `CUSTOMER_UPDATE_OWN`, `ADDRESS_MANAGE_OWN`, `CUSTOMER_READ_ALL`;
- `CART_MANAGE_OWN`;
- `ORDER_CREATE`, `ORDER_READ_OWN`, `ORDER_READ_ALL`;
- `ORDER_UPDATE_STATUS`, `ORDER_CANCEL_OWN`, `ORDER_CANCEL`;
- `ORDER_PICKUP_VALIDATE`, `ORDER_MANUAL_COMPLETE`.

### Storefront Content

- `STOREFRONT_CONTENT_READ`, `STOREFRONT_CONTENT_MANAGE`;
- `STOREFRONT_CONTENT_PUBLISH`, `STOREFRONT_MEDIA_MANAGE`.

### Sales/Payment/Reporting/Admin

- `SALE_CREATE`, `SALE_READ`, `SALE_UPDATE`, `SALE_DELETE`;
- `PAYMENT_READ`, `PAYMENT_REFUND` (refund futuro);
- `REPORT_READ`;
- `USER_MANAGE`;
- `AUDIT_READ`.

## 9. Matriz Role × Permission

Legenda: `✓` concedida; `—` não concedida; `F` proposta futura, sem efeito até role ser habilitada. OWNER recebe todas as permissions implementadas.

| Permission | CUSTOMER | EMPLOYEE (futuro) | MANAGER (futuro) | OWNER |
|---|:---:|:---:|:---:|:---:|
| CATALOG_READ | ✓ | F | F | ✓ |
| CATEGORY_CREATE | — | — | F | ✓ |
| CATEGORY_UPDATE | — | — | F | ✓ |
| CATEGORY_ACTIVATE | — | — | F | ✓ |
| CATEGORY_DEACTIVATE | — | — | F | ✓ |
| PRODUCT_CREATE | — | — | F | ✓ |
| PRODUCT_UPDATE | — | — | F | ✓ |
| PRODUCT_ACTIVATE | — | — | F | ✓ |
| PRODUCT_DEACTIVATE | — | — | F | ✓ |
| VARIANT_MANAGE | — | — | F | ✓ |
| IMAGE_MANAGE | — | — | F | ✓ |
| LABEL_MANAGE | — | F | F | ✓ |
| STOCK_READ | — | F | F | ✓ |
| STOCK_ENTRY | — | F | F | ✓ |
| STOCK_EXIT | — | F | F | ✓ |
| STOCK_ADJUST | — | — | F | ✓ |
| STOCK_MOVEMENT_READ | — | F | F | ✓ |
| STOREFRONT_CONTENT_READ | — | F | F | ✓ |
| STOREFRONT_CONTENT_MANAGE | — | — | F | ✓ |
| STOREFRONT_CONTENT_PUBLISH | — | — | F | ✓ |
| STOREFRONT_MEDIA_MANAGE | — | — | F | ✓ |
| CUSTOMER_READ_OWN | ✓ | — | — | ✓ |
| CUSTOMER_UPDATE_OWN | ✓ | — | — | ✓ |
| ADDRESS_MANAGE_OWN | ✓ | — | — | ✓ |
| CUSTOMER_READ_ALL | — | F (limitado) | F | ✓ |
| CART_MANAGE_OWN | ✓ | — | — | ✓ |
| ORDER_CREATE | ✓ | — | — | ✓ |
| ORDER_READ_OWN | ✓ | — | — | ✓ |
| ORDER_READ_ALL | — | F | F | ✓ |
| ORDER_UPDATE_STATUS | — | F | F | ✓ |
| ORDER_CANCEL_OWN | — no MVP | — | — | ✓ |
| ORDER_CANCEL | — | — | F | ✓ |
| ORDER_PICKUP_VALIDATE | — | F | F | ✓ |
| ORDER_MANUAL_COMPLETE | — | — | F | ✓ |
| RETURN_READ_ADMIN | — | — | — | ✓ |
| RETURN_REVIEW | — | — | — | ✓ |
| RETURN_AUTHORIZE | — | — | — | ✓ |
| RETURN_RECEIVE | — | — | — | ✓ |
| RETURN_INSPECT | — | — | — | ✓ |
| RETURN_RESOLVE | — | — | — | ✓ |
| RETURN_REPORT_ARRIVAL | — | — | — | ✓ |
| SALE_CREATE | — | F | F | ✓ |
| SALE_READ | — | F | F | ✓ |
| SALE_UPDATE | — | — | F | ✓ |
| SALE_DELETE | — | — | F | ✓ |
| PAYMENT_READ | — | — | F | ✓ |
| PAYMENT_REFUND | — | — | — | ✓ (futuro) |
| REPORT_READ | — | — | F | ✓ |
| USER_MANAGE | — | — | — | ✓ |
| AUDIT_READ | — | — | F limitado | ✓ |

EMPLOYEE/MANAGER exigem definição final de responsabilidades antes de seed. A coluna futura não cria acesso no MVP.

## 10. CUSTOMER: permitido e proibido

### Permitido

- criar conta, login e logout;
- consultar catálogo/produtos ativos;
- gerenciar próprio perfil/endereço/carrinho;
- realizar checkout com preço recalculado;
- consultar próprios pedidos/tickets/PickupCode;
- acompanhar status;
- atualizar próprios dados.

### Proibido

- criar/editar/ativar produto ou categoria;
- visualizar/alterar custo;
- movimentar estoque;
- consultar pedido de outro customer;
- registrar venda balcão;
- consultar clientes em massa;
- acessar dashboard, faturamento ou lucro;
- gerenciar roles/users;
- alterar orderStatus/paymentStatus via DTO público.

## 11. OWNER

OWNER pode, pelas permissions correspondentes:

- gerenciar catálogo, variantes, imagens, etiquetas;
- consultar/movimentar/ajustar estoque com auditoria;
- gerenciar pedidos e retirada;
- registrar, corrigir e excluir logicamente venda presencial;
- consultar clientes quando necessário à operação;
- consultar pagamentos, dashboard e relatórios;
- gerenciar usuários/roles conforme regras;
- concluir excepcionalmente pedido com auditoria.

OWNER não pode quebrar invariantes por endpoint genérico: ajustes exigem razão/movimento e transições de pedido continuam validadas.

## 12. Method security

Usar `@EnableMethodSecurity` e `@PreAuthorize` nos casos críticos, além do filter chain.

Exemplos conceituais:

```text
createProduct       -> hasAuthority('PRODUCT_CREATE')
adjustStock         -> hasAuthority('STOCK_ADJUST')
createCounterSale   -> hasAuthority('SALE_CREATE')
updateCounterSale   -> hasAuthority('SALE_UPDATE')
deleteCounterSale   -> hasAuthority('SALE_DELETE')
readDashboard       -> hasAuthority('REPORT_READ')
manageUser          -> hasAuthority('USER_MANAGE')
```

Controllers podem declarar proteção, mas application service também protege operação crítica que possa ser chamada por outro adapter.

## 13. Ownership e IDOR/BOLA

Nunca aceitar `customerId` do body como autoridade para recurso próprio. Derivar `userId/customerId` do principal autenticado.

Padrões seguros:

- `findOrderByIdAndCustomerId(orderId, currentCustomerId)`;
- `findAddressByIdAndCustomerId(addressId, currentCustomerId)`;
- `findCartItemByIdAndCartCustomerId(itemId, currentCustomerId)`;
- endpoint `/customers/me`, não `/customers/{arbitraryId}` para cliente;
- Order de outro customer retorna `404` para não confirmar existência, salvo política administrativa.

Exemplo:

```text
Customer A -> Order A: permitido
Customer B -> Order A: 404/negado
OWNER com ORDER_READ_ALL -> permitido + audit quando operação sensível
```

Ownership é testado no repository/query/application, não só comparado depois de carregar dados de outro cliente.

## 14. Mass assignment

DTO público de cadastro/perfil não contém:

- role/permissions;
- active administrativo;
- cost/profit;
- stock/reservedQuantity;
- orderStatus/paymentStatus;
- customerId/userId arbitrário;
- audit metadata.

Exemplo enviado por atacante:

```json
{
  "name": "João",
  "email": "joao@example.com",
  "password": "correct horse battery staple",
  "role": "OWNER"
}
```

O endpoint deve rejeitar propriedade não permitida ou, no mínimo, nunca vinculá-la. A regra server-side atribui CUSTOMER. Mappers são explícitos; não usar binding request → entity.

## 15. PickupCode

### Geração

- exatamente quatro dígitos, inclusive zeros iniciais (`0007` é válido);
- `SecureRandom`, nunca orderId/timestamp/sequence;
- não exige unicidade global;
- validado junto de `orderId` e estado `READY_FOR_PICKUP`;
- gerado para fulfillment PICKUP no momento seguro definido pelo Order.

### Proteção em repouso

Para permitir que o customer visualize novamente, o código é armazenado criptografado com AES-GCM. A chave vem de variável/secret de ambiente externo ao repositório. IV aleatório acompanha ciphertext. Não usar hash isolado, pois o código precisa ser recuperável e possui espaço de apenas 10.000 valores.

### Validação

- decriptar somente dentro do caso de uso autorizado;
- comparação constante;
- máximo inicial de 5 falhas por Order em 15 minutos;
- `failedAttempts`, `lockedUntil`, `usedAt` persistidos com lock;
- mensagem de erro genérica;
- sucesso marca `usedAt` e Order `DELIVERED` na mesma transação;
- reutilização é rejeitada;
- código não é enviado à proprietária via WhatsApp;
- filtros de log mascaram body do endpoint de validação.

### Conclusão excepcional

OWNER com `ORDER_MANUAL_COMPLETE` pode concluir sem código apenas por endpoint separado, motivo obrigatório e `ORDER_MANUALLY_COMPLETED` no AuditLog. A UI não deve tornar esse o caminho normal.

## 16. AuditLog

Campos:

| Campo | Regra |
|---|---|
| `id` | UUID |
| `userId` | actor autenticado ou SYSTEM controlado |
| `action` | enum/string allowlisted |
| `resourceType` | tipo estável |
| `resourceId` | UUID/string pública quando aplicável |
| `timestamp` | Instant UTC |
| `correlationId` | UUID do fluxo |
| `metadata` | JSONB allowlisted e pequeno |

Ações mínimas:

- `STOCK_ADJUSTED`;
- `PRODUCT_PRICE_CHANGED`;
- `PRODUCT_DEACTIVATED`;
- `ORDER_CANCELLED`;
- `ORDER_PICKUP_COMPLETED`;
- `ORDER_MANUALLY_COMPLETED`;
- `USER_ROLE_CHANGED`;
- `USER_PERMISSION_CHANGED`;
- `OWNER_BOOTSTRAPPED`;
- `STOREFRONT_HOME_UPDATED` e `STOREFRONT_FEATURED_CATEGORIES_UPDATED`;
- `STOREFRONT_HERO_PUBLISHED` e `STOREFRONT_HERO_ARCHIVED`;
- `STOREFRONT_MUSA_FIT_PUBLISHED`, `STOREFRONT_MUSA_FIT_ARCHIVED` e `STOREFRONT_MUSA_FIT_REORDERED`;
- `STOREFRONT_MEDIA_UPLOADED` e `STOREFRONT_MEDIA_REMOVED`.

As ações do Storefront Content registram somente IDs, estado e contagens ou metadados técnicos
allowlistados da imagem. Texto editorial, nome interno, nome original do arquivo, conteúdo binário,
hash e `storageId` não entram no AuditLog.

Não armazenar em AuditLog senha, PickupCode, session ID, token, chave, corpo completo de request ou dados de pagamento. A única persistência permitida para token Mercado Pago é a instrução efêmera cifrada, associada à PaymentAttempt, com expiração e remoção após consumo; ela nunca entra em evento, SQS, log, response ou analytics.

## 17. Bootstrap do primeiro OWNER

- Flyway não insere senha padrão.
- Um runner/command explícito é habilitado por flag de bootstrap e variáveis de ambiente para email/senha.
- Executa somente se não houver OWNER ativo.
- Senha é hasheada antes de persistir e nunca logada.
- Ação gera AuditLog.
- Startup falha se flag estiver ativa e configuração incompleta.
- Remover variáveis/flag depois do uso.
- Não existe endpoint público permanente para criar OWNER.
- Não permitir remover/desativar o último OWNER ativo.

## 18. 401 e 403

### 401 Unauthorized

Credencial ausente, sessão expirada ou autenticação inválida.

```json
{
  "status": 401,
  "error": "UNAUTHENTICATED",
  "message": "Authentication is required",
  "path": "/api/v1/orders",
  "correlationId": "..."
}
```

### 403 Forbidden

Usuário autenticado, sem permission/ownership.

```json
{
  "status": 403,
  "error": "ACCESS_DENIED",
  "message": "You do not have permission to perform this operation",
  "path": "/api/v1/admin/stock/movements",
  "correlationId": "..."
}
```

Para IDOR de recurso próprio, `404` pode ser usado para ocultar existência. Aplicar política consistentemente.

## 19. Headers e dados

- HTTPS obrigatório fora de local;
- HSTS no ambiente TLS adequado;
- `X-Content-Type-Options: nosniff`;
- frame ancestors/CSP configurados no frontend/proxy conforme deploy;
- cache `no-store` em sessão, PickupCode e dados sensíveis;
- não retornar passwordHash/failed attempts/lockedUntil em DTO público;
- serialização ignora campos internos por DTO, não só `@JsonIgnore` em entity.

## 20. Testes obrigatórios

- CUSTOMER chama criar/editar produto → `403`.
- CUSTOMER chama entrada/ajuste de estoque → `403`.
- CUSTOMER acessa reports/dashboard → `403`.
- Customer A tenta Order de Customer B → `404`/bloqueado.
- Customer A tenta Address de Customer B → bloqueado.
- cadastro envia role OWNER → request rejeitado e user continua CUSTOMER.
- frontend envia price/cost/status → campo não aceito e backend usa valor oficial.
- OWNER cria produto/ajusta estoque → permitido.
- ajuste OWNER gera AuditLog sem dado sensível.
- 401 e 403 usam JSON padronizado.
- CSRF ausente em POST autenticado → rejeitado.
- CORS origin não permitido → rejeitado.
- session ID muda após login e deixa de funcionar após logout.
- sessão criada antes da remoção de role/permission deixa imediatamente de autorizar a operação removida.
- senha armazenada somente como hash.
- último OWNER não pode ser removido.
- PickupCode errado incrementa tentativa e não entrega.
- PickupCode correto entrega uma vez.
- PickupCode reutilizado é rejeitado.
- lock de tentativas de PickupCode funciona.
- PickupCode não aparece em logs, eventos, ticket administrativo/WhatsApp.
- endpoint de conclusão manual exige permission, motivo e auditoria.


## Operação administrativa de Return — Sprint 17

A aplicação usa as sete permissões Return da matriz em matchers HTTP, `@PreAuthorize` e no serviço antes/depois do lock Order. Os perfis reservados conservam suas restrições. As alterações locais e a auditoria são transacionais. A razão factual de análise, avaliação e chegada excepcional fica no diário imutável da Return, com até 280 caracteres e validação de conteúdo mínimo. Auditoria global contém referências e estados. A leitura exige `RETURN_READ_ADMIN` e usa `no-store`. A checagem pós-lock observa o SecurityContext da requisição, com o limite de revogação persistida durante uma requisição já em curso registrado no contrato. Os gates de release e controles globais conservam seus estados. [Contrato administrativo](../03-architecture/return-administration-contract.md).
