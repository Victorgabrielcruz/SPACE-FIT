# TASK-QUALITY-GATE-005 — evidência de execução da Phase 16 (2026-09-27)

## Proveniência e escopo

Branch `feat/sprint-02`; HEAD inicial `247d7ea74793b41ea125b7fc5563af4d3087fcac`, igual a `origin/feat/sprint-02`, working tree limpo antes da execução. A Sprint 2 continha exatamente QG-003 `Done`, QG-005 `Ready` e PAYMENT-CHECKOUT-001 `Ready` no Project. O commit inicial já contém QG-003. Esta execução trata somente QG-005; não houve alteração de código de produção, commit, push, deploy, cobrança ou execução da Task QG-004.

## Reprodução antes da alteração

Ambiente: Windows, Maven 3.9.16, JDK 24 com compilação `release 21`, Spring Security 7.1.1, MockMvc; diretório `code/back/spacefit`. A primeira tentativa Maven no sandbox não resolveu o parent POM por `Permission denied: getsockopt`; a execução com acesso às dependências produziu os resultados abaixo.

```text
mvn.cmd -Dtest=IdentitySecurityConfigurationTest#exposesTheCsrfTokenThroughTheExpectedCookie test
BUILD SUCCESS — 1 teste, 0 failures, 0 errors, 0 skipped.

mvn.cmd -Dtest=IdentitySecurityConfigurationTest test
BUILD FAILURE — 16 testes, 1 failure, 0 errors, 0 skipped.
Failure único: exposesTheCsrfTokenThroughTheExpectedCookie, linha 175;
GET /api/v1/auth/csrf retornou 200 sem Set-Cookie.

mvn.cmd -Dtest=IdentitySecurityConfigurationTest#rejectsCustomerProductCreationBeforeParsingTheBody+exposesTheCsrfTokenThroughTheExpectedCookie test
BUILD FAILURE — 2 testes, 1 failure, 0 errors, 0 skipped;
mesma ausência de Set-Cookie após o teste que usa with(csrf()).
```

O caso isolado passa, mas a execução após uma mutação com `with(csrf())` falha. Isso reproduz a dependência de ordem da fixture; o failure não demonstra ausência de cookie no endpoint de produção.

## Causa raiz e classificação

`IdentitySecurityConfiguration` constrói `CookieCsrfTokenRepository.withHttpOnlyFalse()` com `XSRF-TOKEN`, `X-XSRF-TOKEN` e path `/`; o GET público alcança a filter chain. `AuthController.csrf` chama `CsrfResponse.from(csrfToken)`, que lê o valor e materializa o token diferido. A fixture anterior usava um controller mínimo no mesmo caminho, que também chamava `token.getToken()`.

O bytecode do `spring-security-test-7.1.1.jar` mostra que `SecurityMockMvcRequestPostProcessors.CsrfRequestPostProcessor.postProcessRequest` invoca `WebTestUtils.setCsrfTokenRepository`. Esse método altera por reflexão o campo `tokenRepository` do `CsrfFilter` encontrado no contexto compartilhado. O novo `TestCsrfTokenRepository` delega a `HttpSessionCsrfTokenRepository`; seu `saveToken` em requisição de teste não escreve o cookie. A substituição permanece no filtro para as requisições seguintes do mesmo contexto. Assim, o token continua sendo gerado/materializado e o GET retorna 200, mas é salvo na sessão de teste e nenhum `Set-Cookie: XSRF-TOKEN` sai na resposta. Classificação: **defeito da fixture de segurança MockMvc**, sem evidência de defeito na configuração de produção.

## Correção e prova de segurança

Em `IdentitySecurityConfigurationTest`, o uso de `with(csrf())` foi substituído por um helper que chama `GET /api/v1/auth/csrf`, captura o `XSRF-TOKEN` realmente emitido e envia o cookie com o header `X-XSRF-TOKEN` nas mutações legítimas. Isso mantém o `CookieCsrfTokenRepository` real da filter chain durante a classe inteira. O teste de GET verifica que o valor materializado no corpo coincide com o cookie, path `/`, `HttpOnly=false`, `Secure=false` em HTTP e `Secure=true` em HTTPS simulado. Um teste adicional executa o `AuthController` real com a filter chain e o `CsrfTokenArgumentResolver`, verificando corpo JSON, `no-store` e cookie. A configuração atual não define explicitamente `SameSite` para o cookie CSRF; o `SameSite=Lax` configurado em ambiente se refere ao cookie de sessão e não foi alterado. O teste de checkout verifica separadamente: sem token `403`; com cookie e sem header `403`; com header inválido `403`; com cookie e header correspondente a requisição atravessa CSRF e alcança o controller `200`. Os testes de autorização continuam verificando as fronteiras seguintes. Nenhuma exceção de CSRF ou autorização foi ampliada.

## Execução após a correção

```text
mvn.cmd -Dtest=IdentitySecurityConfigurationTest test
BUILD SUCCESS — 17 testes, 0 failures, 0 errors, 0 skipped.

mvn.cmd -Dtest=IdentitySecurityConfigurationTest,AuthenticationInfrastructureTest,IdentityTechnicalContextTest,IdentityPublicApiTest,CatalogProductCreateContractTest,CatalogEndpointSecurityTest test
BUILD SUCCESS — 33 testes, 0 failures, 0 errors, 0 skipped.
```

Os cinco testes de `CatalogProductCreateContractTest` preservam a prova integrada da QG-003 para 401/403/400 e ausência de escrita sem autorização. O conjunto adjacente também cobre configuração de Identity, infraestrutura de autenticação, contexto técnico e acesso público. Na construção do teste adicional com `AuthController` real, uma execução intermediária de 17 testes teve 1 error: o MockMvc standalone não registrava o `CsrfTokenArgumentResolver`; o resolver foi incluído explicitamente na fixture e as duas execuções finais acima passaram. Esse error intermediário não veio da aplicação. A suíte backend integral não foi executada; pertence a QG-004. Não houve skip, disable ou alteração de assert para encobrir o failure.

## Aceite, rastreabilidade e limites

Os três acceptance criteria da Task estão satisfeitos: causa reproduzida e classificada, correção mínima da fixture com fluxo legítimo e negação de mutações inválidas, e testes dirigidos/adjacentes verdes. NFR-005/013 e ADR-006/007 permanecem atendidos no escopo examinado; `RISK-SEC-005/007` permanecem abertos. A documentação de API e planejamento foi reconciliada. O gate backend integral e a decisão de release continuam não verificados nesta execução. Os predecessores HARD de QG-004 ficam concluídos, permitindo somente sua reclassificação de dependência para READY, fora da Sprint 2; a Task não foi executada.

## Graphify, GitHub e revisão

Graphify `query`, `explain` e `path` foram usados antes da alteração para relacionar a configuração de segurança e os testes. `graphify update .` concluiu com exit code 0 após a edição final do teste: 12.793 nós, 34.409 arestas e 502 comunidades. O aviso anterior de 41 arquivos SQL sem `tree_sitter_sql` permanece, sem migration nesta Task.

No [Project Sprint 2 — Execution](https://github.com/users/Victorgabrielcruz/projects/5/views/12), QG-005 percorreu `Ready → In progress → In review → Done`; a [Issue #180](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/180) foi fechada automaticamente como completed e sua descrição registra a causa e a evidência local ainda não versionada. A view recarregada contém exatamente QG-003 `Done`, QG-005 `Done` e PAYMENT-CHECKOUT-001 `Ready`. A [Issue QG-004 #150](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/150) foi atualizada apenas para `Ready` por dependência; o campo Sprint segue vazio. `git diff --check` não encontrou erro de whitespace; o diff de teste e documentação foi revisado. Os arquivos `graphify-out/` mudaram por atualização automática.
