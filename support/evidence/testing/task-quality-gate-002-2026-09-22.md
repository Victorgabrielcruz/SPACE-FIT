# TASK-QUALITY-GATE-002 — Execution Evidence

> **Classificação documental:** EVIDENCE / CURRENT FOR THE RECORDED WORKTREE. Este registro comprova a execução da Task no estado identificado abaixo; não substitui nova execução após mudanças posteriores e não declara o backend quality gate completo como verde.

## Identification

- **Phase:** 16 — Sprint Execution
- **Sprint:** Sprint 1
- **Task:** `TASK-QUALITY-GATE-002` — Alinhar event registry nos contextos modulares
- **Epic:** `EPIC-QUALITY-GATE`
- **Priority:** `CRITICAL`
- **GitHub Issue:** [#148](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/148)
- **Branch:** `feat/estruct-front`
- **Base HEAD:** `ddb1de97ee2ee46bcc7cb66c24c8b65e5bef1923`
- **Execution date:** 2026-09-22, America/Sao_Paulo
- **Initial canonical/Project status:** `READY` / `Ready`
- **Final canonical/Project status:** `REVIEW` / `In review`

## Readiness

- A execução anterior de `TASK-QUALITY-GATE-001` está persistida no Base HEAD e a Issue `#147` foi confirmada em `In review`.
- Docker/Testcontainers estava disponível por Docker Desktop `28.3.3`.
- Não existe dependência HARD, blocker, conflito ou PEND que impeça a correção do bootstrap atual.
- A dependência `SOFT` em `TASK-MESSAGING-RELIABILITY-001` governa a futura matriz de publicação/entrega e não bloqueia o uso das migrations reais já existentes nos testes.
- `PEND-TECH-010` permanece `PENDING`: bloqueia a decisão final por publicação, retry/DLQ/recovery e boundary de entrega, mas a própria especificação da QG-002 separa essa decisão da reparação do contexto de teste.
- `NFR-003`, `NFR-013`, `ADR-004`, `CONF-011`, `RISK-ARCH-001`, Phase 11 grupo B e a Task canônica delimitam o trabalho.
- Security boundary: a infraestrutura persistente não pode ser removida ou desabilitada para obter um resultado verde. `SEC-WO-001` e `SEC-IDENT-001` não são alterados por esta Task.

## Baseline and Reproduction

A referência persistida após QG-001 era `553` executados, `547` aprovados, `5` errors, `1` failure e `0` skipped. Ela foi usada apenas para comparação; a reprodução atual foi executada antes da alteração.

```powershell
mvn.cmd "-Dtest=CartModuleIntegrationTest,CatalogModuleIntegrationTest,NewArrivalsIntegrationTest,CustomerModuleIntegrationTest,IdentityModuleIntegrationTest" test
```

Resultado observado antes da correção: `BUILD FAILURE`; `Tests run: 5, Failures: 0, Errors: 5, Skipped: 0`. Cada classe falhou ao iniciar seu contexto, antes das assertions, com `relation "event_publication" does not exist` originada por `JdbcEventPublicationRepositoryV2.findIncompletePublications`.

Suites reproduzidas:

- `CartModuleIntegrationTest`;
- `CatalogModuleIntegrationTest`;
- `NewArrivalsIntegrationTest`;
- `CustomerModuleIntegrationTest`;
- `IdentityModuleIntegrationTest`.

## Root Cause

A configuração da aplicação desabilita a inicialização automática do schema do Spring Modulith e inicia o registro persistente, inclusive a retomada de publicações pendentes. Cada uma das cinco suites restringia `spring.flyway.locations` somente à migration de seu módulo, embora o contexto carregasse o repositório JDBC do Modulith.

A migration real `db/migration/order/V202609131310__order_payment_events.sql` cria `event_publication` e seus índices, depois da migration Order `V202609131300__order_checkout_payment.sql`. Como as duas não pertenciam às locations das suites, o repositório consultava uma relação ausente. Isso explica os cinco errors atribuídos à QG-002 sem converter a localização atual da tabela em decisão arquitetural final.

## Change

As cinco suites passaram a acrescentar `classpath:db/migration/order` à location já existente:

- `CartModuleIntegrationTest`: Cart + Order;
- `CatalogModuleIntegrationTest`: Catalog + Order;
- `NewArrivalsIntegrationTest`: Catalog + Order;
- `CustomerModuleIntegrationTest`: Customer + Order;
- `IdentityModuleIntegrationTest`: Identity + Order.

Foram reutilizadas somente as migrations reais. Nenhuma migration, entidade, aplicação, API, contrato, assertion ou comportamento de produção foi criado, removido ou alterado. A solução não usa mock do registro e não desabilita a publicação.

## Validation Commands and Results

### Directed validation after the change

```powershell
mvn.cmd "-Dtest=CartModuleIntegrationTest,CatalogModuleIntegrationTest,NewArrivalsIntegrationTest,CustomerModuleIntegrationTest,IdentityModuleIntegrationTest" test
```

Resultado: `BUILD SUCCESS`; `Tests run: 24, Failures: 0, Errors: 0, Skipped: 0`.

| Suite | Tests | Migrations validadas | Resultado |
| --- | ---: | ---: | --- |
| `CartModuleIntegrationTest` | 7 | 4 (2 Cart + 2 Order) | 7/7 |
| `CatalogModuleIntegrationTest` | 6 | 12 (10 Catalog + 2 Order) | 6/6 |
| `NewArrivalsIntegrationTest` | 8 | 12 (10 Catalog + 2 Order) | 8/8 |
| `CustomerModuleIntegrationTest` | 2 | 4 (2 Customer + 2 Order) | 2/2 |
| `IdentityModuleIntegrationTest` | 1 | 15 (13 Identity + 2 Order) | 1/1 |

Os logs registram a aplicação de `V202609131300` e `V202609131310` em cada contexto.

### Publication regression

```powershell
mvn.cmd "-Dtest=OrderPaymentEventIntegrationTest" test
```

Resultado: `BUILD SUCCESS`; `Tests run: 4, Failures: 0, Errors: 0, Skipped: 0`. O cenário de falha controlada reteve e reenviou uma publicação até completá-la; o erro assíncrono registrado nesse cenário é esperado pelo teste e não representa failure da suíte.

### Complete backend suite

```powershell
mvn.cmd test
```

Resultado atual: `BUILD FAILURE`; `Tests run: 572, Failures: 1, Errors: 0, Skipped: 0`, portanto `571` aprovados. Os cinco errors de `event_publication` foram eliminados.

O total aumentou de `553` para `572` porque as cinco classes que antes eram contabilizadas apenas como errors de contexto passaram a executar seus `24` métodos — diferença líquida de `19`. O único resultado não aprovado continua sendo `CatalogEndpointSecurityTest.customerCannotCreateProducts`: esperado `403`, observado `400`. Sua causa normativa permanece `UNVERIFIED` e está fora do escopo desta Task, preservada para `TASK-QUALITY-GATE-003`. O backend quality gate, portanto, ainda não está verde.

Warnings de encerramento de pools Hikari/Testcontainers e a finalização do fork Surefire após 30 segundos foram observados depois dos resultados; não alteraram as contagens e não foram reclassificados por esta Task.

## Files Changed

- `code/back/spacefit/src/test/java/com/spacefit/cart/CartModuleIntegrationTest.java`;
- `code/back/spacefit/src/test/java/com/spacefit/catalog/CatalogModuleIntegrationTest.java`;
- `code/back/spacefit/src/test/java/com/spacefit/catalog/NewArrivalsIntegrationTest.java`;
- `code/back/spacefit/src/test/java/com/spacefit/customer/CustomerModuleIntegrationTest.java`;
- `code/back/spacefit/src/test/java/com/spacefit/identity/IdentityModuleIntegrationTest.java`;
- `docs/06-quality/testing-strategy.md`;
- a Task canônica, Epic overview e task index, reconciliados para `REVIEW`;
- este arquivo de evidência e o índice de support;
- artefatos gerados de `graphify-out/` após `graphify update .`.

## Graphify

Graphify foi consultado antes da inspeção ampla. A query encontrou a QG-002, as cinco suites, conceitos de Spring Modulith/Order e a migration relacionada; `explain` e `path` não produziram uma ligação semântica completa para o SQL, o que foi tratado como limitação do grafo e não como ausência de schema.

Após a mudança, `graphify update .` foi executado com sucesso e atualizou o grafo para `12154` nodes, `29639` edges e `538` communities. A query de verificação encontrou a Task, este arquivo de evidência e as cinco suites alteradas no grafo atualizado.

`TD-003` permanece aberto: o update advertiu que `41` arquivos `.sql` não contribuíram ao grafo por ausência de `tree_sitter_sql`. A análise semântica dos SQLs não substitui a inspeção direta; as migrations `V202609131300` e `V202609131310` foram verificadas diretamente.

## Decisions, Risks and Open Gates

- `PEND-TECH-010`: `PENDING`; nenhuma decisão de mecanismo por publicação, delivery boundary, retry, DLQ ou recovery foi criada.
- `CONF-011`: permanece aberto; a Task reparou bootstrap, não decidiu a autoridade de entrega.
- `RISK-ARCH-001`: permanece aberto até a confiabilidade de Messaging ser demonstrada além deste bootstrap.
- `TD-003`: permanece aberto.
- `SEC-WO-001`: `OPEN / RELEASE BLOCKER`.
- `SEC-IDENT-001`: obrigatório/não satisfeito.
- o failure `403` × `400`: preservado para investigação na `TASK-QUALITY-GATE-003`; não foi corrigido ou reinterpretado.

## Acceptance and Completion Gate

- `event_publication` existe em todos os cinco contextos: satisfeito por runtime com migrations reais.
- os cinco errors deixaram de ocorrer sem desabilitar infraestrutura: satisfeito pelo resultado dirigido `24/24` e pela suíte completa com `0 errors`.
- `CONF-011` não foi resolvido silenciosamente: satisfeito; permanece explícito neste registro.
- regressão de publicação aprovada: `4/4`.
- documentação, rastreabilidade, Graphify e evidência foram atualizados.
- nenhum blocker conhecido da QG-002 foi ocultado; o quality gate global continua vermelho pelo failure fora do escopo.

`TASK-QUALITY-GATE-002` está implementada e pronta para review, não `DONE`.

## Cold Handoff

A próxima Task pela ordem do Sprint Plan é `TASK-IDENTITY-HARDENING-001` / Issue `#111`, ordem `1C`. Ela permanece canonicamente `READY`, não tem dependência HARD e parece executável para modelagem de ameaças; evidências operacionais externas podem limitar o risco residual e parâmetros continuam pendentes. Esta execução não iniciou nem modificou essa Task.
