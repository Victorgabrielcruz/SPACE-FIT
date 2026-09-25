# Catalog 403 × 400 — correção focal após Phase 18 (2026-09-24)

## Escopo e proveniência

Solicitação direta do owner para ajustar o failure `CatalogEndpointSecurityTest.customerCannotCreateProducts` após a avaliação de release. Branch `feat/sprint-01`; base `34d6f04`. Esta correção local não pertence às cinco Tasks committed da Sprint 1, não executa `TASK-QUALITY-GATE-004` e não modifica o resultado histórico da Phase 18. Nenhum commit, push ou estado remoto foi alterado.

## Causa reproduzida

O relatório Surefire da Phase 17 registrou `HttpMessageNotReadableException`: `Cannot map null into type long`. O corpo do teste omitia `initialQuantity`. `CreateVariantRequest` tinha `long` no construtor canônico; a sobrecarga de seis argumentos e sua documentação prometiam saldo inicial zero quando omitido, mas a desserialização JSON usa o construtor canônico e falhava antes de verificar `@PreAuthorize("hasAuthority('PRODUCT_CREATE')")`. Por isso o teste observou `400` em lugar do `403` esperado.

O contrato canônico em `docs/05-security/security-architecture.md` §§6, 12 e 18 especifica CUSTOMER sem `PRODUCT_CREATE` negado com `403` ao criar produto. Não foi necessário decidir um novo status por preferência. O fluxo de estoque inicial omitido foi preservado em zero.

## Alterações e validação de segurança

- `CreateVariantRequest.initialQuantity` aceita ausência no JSON e normaliza para `0L`; número negativo continua rejeitado.
- A filter chain exige `PRODUCT_CREATE` em `POST /api/v1/admin/products` antes da leitura do corpo; `@PreAuthorize` no controller e serviço permanece.
- Testes cobrem desserialização com saldo inicial omitido, CUSTOMER com payload válido, CUSTOMER com JSON inválido negado antes do parsing, ator autorizado com JSON inválido recebendo `400` e ausência de interação com `ProductApplicationService` nos casos negados.
- Não houve alteração de migration, modelo persistente, regra de estoque, outro endpoint ou resposta de erro global.

## Execuções nesta continuidade

Comando dirigido em `code/back/spacefit`:

```text
mvn.cmd -Dtest=CatalogEndpointSecurityTest,CatalogRequestValidationTest,IdentitySecurityConfigurationTest#rejectsCustomerProductCreationBeforeParsingTheBody test
```

**Resultado final: BUILD SUCCESS, 9 testes, 0 failures, 0 errors, 0 skipped.** As três classes geraram respectivamente 4, 4 e 1 teste. Compilação de código e testes passou. O comando precisou ser executado fora do sandbox para obter dependências Maven; a primeira tentativa confinada recebeu `Permission denied: getsockopt`. Duas execuções iniciais após a edição revelaram literais `int` incompatíveis com o novo `Long`; ambos foram ajustados antes da execução final.

Uma execução mais ampla das três classes, com todos os testes de `IdentitySecurityConfigurationTest`, produziu **23 testes, 1 failure, 0 errors**: `exposesTheCsrfTokenThroughTheExpectedCookie` não encontrou `Set-Cookie`. O mesmo teste falhou em execução isolada juntamente com o novo teste de rota, enquanto o novo teste passou. Esse teste é de `GET /api/v1/auth/csrf`, fora da rota `POST /api/v1/admin/products` alterada. A causa da falha CSRF não foi investigada nem corrigida neste escopo; não é seguro afirmar que a suíte de segurança completa está verde. A suíte backend integral também não foi reexecutada nesta continuidade.

`graphify update .` terminou com exit code 0 após as mudanças de código: 12.624 nós, 34.056 arestas e 506 comunidades. A limitação conhecida de 41 arquivos SQL sem `tree_sitter_sql` permanece; não há migration alterada nesta correção.

## Estado operacional

O failure Catalog específico foi corrigido e comprovado no teste dirigido. `TASK-QUALITY-GATE-003` continua fora da Sprint 1 e sem transição remota nesta solicitação focal. Seu DoD e o gate backend integral não são declarados DONE. `TASK-QUALITY-GATE-004` permanece bloqueada até evidência de gate integral apropriada. O novo failure CSRF deve ser triado em trabalho próprio, sem ser ocultado pelo sucesso focal. O resultado global da Phase 18 permanece `RELEASE NOT READY`.
