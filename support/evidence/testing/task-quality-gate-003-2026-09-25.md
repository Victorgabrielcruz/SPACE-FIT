# TASK-QUALITY-GATE-003 — evidência de execução da Phase 16 (2026-09-25)

## Proveniência e limite

Branch `feat/sprint-02`; HEAD inicial `db38ef89c6c61a05b7e85fde47c1e7cc9bcb53b5`, igual a `origin/feat/sprint-02`, working tree limpo antes da execução. A [Sprint 2](../../../docs/09-management/sprints/sprint-02.md) tinha exatamente QG-003, QG-005 e PAYMENT-CHECKOUT-001 committed e todas READY no GitHub Project. Esta continuidade executa somente QG-003. Não há commit, push, deploy, transação externa nem migração.

## Determinação normativa

- `docs/02-requirements/non-functional-requirements.md` NFR-005 exige autorização backend e prevenção de elevação de privilégio; NFR-013 exige evidência executável para comportamento crítico de segurança.
- `docs/05-security/security-architecture.md` §§6, 12, 18 e 20 especifica `PRODUCT_CREATE` na filter chain e em método/caso de uso, CUSTOMER sem permission com `403`, ator autenticado com corpo inválido com `400`, ausência de sessão com `401` e rejeição de POST sem CSRF.
- `docs/04-api/api.md` confirma especificamente `POST /api/v1/admin/products`: `403` antes de desserializar JSON sem authority; `400` para ator autorizado com corpo inválido. `initialQuantity` omitido equivale a zero.

Com CSRF válido, a precedência observada é autenticação → autorização HTTP por `PRODUCT_CREATE` → parsing/desserialização → Bean Validation → `@PreAuthorize` do controller e do serviço → regras de domínio. CSRF inválido ou ausente interrompe o POST antes do controller e pode resultar em `403` independentemente da authority; isso não redefine o contrato 403 × 400 para o request com CSRF válido. `CatalogExceptionHandler` mapeia JSON ilegível para `INVALID_REQUEST`/400, Bean Validation e `DomainValidationException` para `VALIDATION_ERROR`/400, e acesso negado para 403. Conflito de domínio e recurso ausente conservam outros status próprios.

## Origem e revisão da correção focal

A [evidência focal anterior](catalog-403-400-followup-2026-09-24.md) e o commit `54e9d88616815573821fdf74e5d4fdd06d600dc6` foram revistos. O failure original veio de `CreateVariantRequest.initialQuantity` primitivo (`long`): JSON sem o campo causava `HttpMessageNotReadableException` antes de `@PreAuthorize` e o teste observava 400. A correção persistida troca por `Long` normalizado a `0L`, mantendo negativos inválidos, e adiciona o matcher HTTP `PRODUCT_CREATE` antes do parsing. `@PreAuthorize` permanece no controller e em `ProductApplicationService.create`. A revisão não encontrou conflito normativo nem PEND que impeça o contrato. Nenhum código de produção foi alterado nesta Task.

## Mudança focal desta Task

`CatalogProductCreateContractTest` une **a configuração real** `IdentitySecurityConfiguration`, `AdminProductController` e `CatalogExceptionHandler`. Testa no mesmo fluxo: anônimo com JSON malformado → 401; CUSTOMER com JSON válido, Bean-invalid e malformado → 403 genérico sem field errors e sem chamada ao serviço; ator com `PRODUCT_CREATE` e JSON malformado → 400 `INVALID_REQUEST`; ator autorizado e Bean-invalid → 400 `VALIDATION_ERROR`; ator autorizado e payload válido alcança regra de domínio simulada; POST sem CSRF → 403 e sem chamada ao serviço. Os mocks tornam a ausência de chamada ao caso de uso observável; não há escrita em banco nesse teste. `CatalogEndpointSecurityTest` mantém a prova de method security e a ausência de interação no caminho anterior. `ProductApplicationServiceTest` cobre o caso de uso em sua suíte adjacente.

## Execuções locais

Diretório: `code/back/spacefit`. Maven 3.9.16, compilação Java release 21. A tentativa inicial no sandbox não resolveu o parent POM Maven por `Permission denied: getsockopt`; os comandos abaixo foram executados com acesso às dependências Maven. Todos os resultados abaixo pertencem a esta execução, não aos nove testes históricos.

```text
mvn.cmd -Dtest=CatalogEndpointSecurityTest,CatalogRequestValidationTest,IdentitySecurityConfigurationTest#rejectsCustomerProductCreationBeforeParsingTheBody test
BUILD SUCCESS — 9 testes, 0 failures, 0 errors, 0 skipped.

mvn.cmd -Dtest=CatalogProductCreateContractTest test
BUILD SUCCESS — 5 testes, 0 failures, 0 errors, 0 skipped.

mvn.cmd -Dtest=CatalogProductCreateContractTest,CatalogEndpointSecurityTest,CatalogRequestValidationTest,CatalogApiPolicyTest,ProductApplicationServiceTest,IdentitySecurityConfigurationTest#rejectsCustomerProductCreationBeforeParsingTheBody test
BUILD SUCCESS — 24 testes, 0 failures, 0 errors, 0 skipped.

mvn.cmd -Dtest=IdentitySecurityConfigurationTest test
BUILD FAILURE — 16 testes, 1 failure, 0 errors, 0 skipped.
Failure único: exposesTheCsrfTokenThroughTheExpectedCookie, linha 175; GET /api/v1/auth/csrf não trouxe Set-Cookie: XSRF-TOKEN.
```

A suíte completa de Identity confirma a falha CSRF já documentada antes da QG-003; o teste de criação de produto nessa suíte passou. O novo teste confirma que CSRF continua exigido para o POST. Não se investigou a causa do cookie ausente nem se alterou CSRF: `TASK-QUALITY-GATE-005` permanece READY. A suíte backend integral pertence a QG-004 e não foi executada. Não se afirma quality gate global verde nem release pronto.

`graphify update .` concluiu com exit code 0 após a adição do teste: 12.774 nós, 34.362 arestas e 509 comunidades. O aviso de 41 arquivos SQL sem `tree_sitter_sql` permanece; não houve migration nesta Task. A revisão de `git diff --check` não encontrou erro de whitespace (houve apenas aviso de conversão futura LF → CRLF do Git para documentos).

## Aceite, segurança e risco residual

Os três acceptance criteria de QG-003 foram comprovados: fonte autorizada localizada; código, testes e documentação concordam; ator sem autoridade não chega ao serviço de criação com corpo válido ou inválido. O DoD focal está satisfeito sem migration, novo contrato, PEND fechado ou ampliação de escopo. `RISK-SEC-007` permanece OPEN / NEEDS REVIEW para cobertura geral de rotas administrativas novas; a prova desta rota não fecha esse risco. `TD-002` permanece para envelopes de erro entre módulos. `TASK-QUALITY-GATE-004` continua BLOCKED por QG-005 e pela ausência de gate integral, e Phase 18 permanece `RELEASE NOT READY`.

## Sincronização GitHub

Na [view Sprint 2 — Execution](https://github.com/users/Victorgabrielcruz/projects/5/views/12), QG-003 percorreu `Ready → In progress → In review → Done`. O Project fechou automaticamente a [Issue #149](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/149) como completed; sua descrição foi atualizada com o resultado e o caminho da evidência local ainda não versionada. Após recarga, a view mostrou exatamente três itens: QG-003 `Done`/closed, QG-005 `Ready`/open e PAYMENT-CHECKOUT-001 `Ready`/open. Nenhum outro item recebeu Sprint 2.
