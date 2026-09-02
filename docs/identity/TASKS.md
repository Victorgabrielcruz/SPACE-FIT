# Identity Module — Implementation Tasks

## 1. Identity-Domain

- [x] Criar `User` com email normalizado, hash, status, controle de falhas, timestamps e version.
- [x] Criar `Role`, `Permission` e associações many-to-many internas.
- [x] Criar `NormalizedEmail` e testes de normalização.
- [x] Definir RoleCode CUSTOMER/OWNER e reservar EMPLOYEE/MANAGER sem ativá-los.
- [x] Definir catálogo de Permission conforme SECURITY.md.
- [x] Implementar ativação/desativação e bloqueio temporário de User.
- [x] Implementar regra que impede remoção/desativação do último OWNER.
- [x] Criar `AuditLog` append-only e `AuditAction` allowlist.
- [x] Impedir secrets e metadata ilimitada no AuditLog.

## 2. Identity-Application

- [ ] Implementar `RegisterCustomerAccount` criando User CUSTOMER e Customer atomicamente.
- [ ] Implementar `Login` com AuthenticationManager, counters e rotação de sessão.
- [ ] Implementar `Logout` e invalidação server-side.
- [ ] Implementar `GetCurrentSession`.
- [ ] Implementar list/detail/status de usuários administrativos.
- [ ] Implementar substituição segura de roles.
- [ ] Implementar consulta de roles/permissions.
- [ ] Implementar `RecordAuditLog` e filtros de auditoria.
- [ ] Implementar `BootstrapFirstOwner` explícito e idempotente.

## 3. Identity-Infrastructure

- [ ] Configurar `DelegatingPasswordEncoder` com BCrypt strength inicial 12.
- [ ] Configurar Spring Session JDBC no schema Identity.
- [ ] Implementar UserDetailsService/AuthenticationProvider sem expor hash.
- [ ] Implementar adapters JPA internos de User/Role/Permission/Audit.
- [ ] Configurar Clock injetável.
- [ ] Implementar bootstrap por variáveis de ambiente sem logging de senha.
- [ ] Configurar limpeza segura de sessões expiradas.

## 4. Identity-API

- [ ] Criar DTOs específicos de register/login/session/admin.
- [ ] Implementar `GET /api/v1/auth/csrf`.
- [ ] Implementar `POST /api/v1/auth/register`.
- [ ] Implementar `POST /api/v1/auth/login`.
- [ ] Implementar `POST /api/v1/auth/logout`.
- [ ] Implementar `GET /api/v1/auth/session`.
- [ ] Implementar endpoints `/api/v1/admin/users` de lista/detalhe/status/roles.
- [ ] Implementar `GET /api/v1/admin/roles`.
- [ ] Implementar `GET /api/v1/admin/audit-logs` paginado.
- [ ] Garantir que responses nunca incluam passwordHash/session ID/counters internos.

## 5. Identity-Database

- [ ] Criar migration do schema `identity`.
- [ ] Criar `app_user` com unique case-insensitive de email e checks.
- [ ] Criar role, permission, user_role e role_permission com constraints nomeadas.
- [ ] Seed CUSTOMER/OWNER e matriz de permissions via Flyway.
- [ ] Criar tabelas Spring Session pela versão oficial, via Flyway.
- [ ] Criar audit_log append-only e índices de consulta.
- [ ] Validar mappings com `ddl-auto=validate`.

## 6. Identity-Events

- [ ] Definir `UserRegistered` somente se surgir consumer real.
- [ ] Garantir que nenhum evento carregue senha/hash/session.
- [ ] Integrar correlationId ao AuditLog.

## 7. Identity-Security

- [ ] Criar `SecurityFilterChain` deny-by-default.
- [ ] Configurar sessão/cookie HttpOnly, Secure e SameSite por profile.
- [ ] Habilitar method security e `@PreAuthorize` nos casos críticos.
- [ ] Configurar CSRF para frontend cookie/session.
- [ ] Configurar CORS por allowlist sem wildcard com credentials.
- [ ] Criar handlers JSON padronizados 401/403.
- [ ] Implementar proteção de login repetido sem enumeração de email.
- [ ] Impedir cadastro/atribuição pública de OWNER.
- [ ] Exigir USER_MANAGE/AUDIT_READ nos endpoints administrativos.

## 8. Identity-Validation

- [ ] Validar email, senha, tamanho de campos e propriedades desconhecidas.
- [ ] Rejeitar role/permission no cadastro público.
- [ ] Validar roles solicitadas como existentes/ativas.
- [ ] Validar metadata do audit por action.

## 9. Identity-Tests

- [ ] Testar User/NormalizedEmail/lock/last OWNER unitariamente.
- [ ] Testar encoder sem comparar/registrar plaintext.
- [ ] Testar register CUSTOMER e rollback se Customer falhar.
- [ ] Testar payload com `role=OWNER` bloqueado.
- [ ] Testar login válido/inválido/bloqueado e mensagem genérica.
- [ ] Testar session fixation, timeout e logout.
- [ ] Testar CSRF e CORS.
- [ ] Testar CUSTOMER em admin → 403.
- [ ] Testar OWNER autorizado e AuditLog.
- [ ] Testar concorrência do último OWNER.
- [ ] Testar uniques/migrations com PostgreSQL Testcontainers.
- [ ] Testar controllers e contrato 400/401/403/404/409.
- [ ] Executar teste de módulo e arquitetura Spring Modulith.

## 10. Identity-Integration

- [ ] Integrar cadastro com `CustomerRegistrationApi` sem acessar repository Customer.
- [ ] Expor `IdentityQueryApi` como named interface mínima.
- [ ] Implementar os contratos técnicos shared `AuditApi` e `CurrentActor` sem mover AuditLog para shared.
- [ ] Integrar CurrentActor/correlation sem domínio de negócio compartilhado.
- [ ] Verificar que desativação invalida/impede novas sessões conforme política.

## 11. Identity-Definition of Done

- [ ] Cadastro público sempre gera CUSTOMER e perfil Customer consistente.
- [ ] Login/logout/sessão funcionam com CSRF e cookie seguro.
- [ ] Passwords existem apenas como hash persistido.
- [ ] Role × Permission corresponde a SECURITY.md.
- [ ] Último OWNER está protegido.
- [ ] Endpoints admin exigem permissions corretas.
- [ ] AuditLog registra ações críticas sem secrets.
- [ ] Migrations, testes, Modulith e Docker profile local passam.
- [ ] Repositories/entities permanecem internos.
- [ ] Documentação reflete a implementação.
