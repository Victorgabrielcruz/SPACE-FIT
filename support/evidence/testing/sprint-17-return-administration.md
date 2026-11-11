# Sprint 17 — operação administrativa de Return

Task única `RETURN-004` / #161, no worktree `.worktrees/sprint-12`, HEAD histórico `3f0d8747a55eae7c9616ff463b9b204e41a6ef7b` e diff local acumulado. Execução retomada em 2026-11-10, com validações em 2026-11-11. [Task](../../../docs/09-management/implementation/epics/EPIC-RETURN/tasks/TASK-RETURN-004-process-receipt-inspection-resolution.md) · [Plano](../../../docs/09-management/sprints/sprint-17.md) · [Contrato](../../../docs/03-architecture/return-administration-contract.md).

## Critérios de aceite

| Critério | Evidência |
| --- | --- |
| AC1 — Cliente não executa ações administrativas | `customerMissingAuthorityWrongActionAndMissingCsrfAreDeniedBeforePayloadProcessing` valida o cliente persistido, role isolada, autoridade de outra ação, CSRF e ausência de concessões aos perfis reservados. `ownerApiSeparatesFactsPreservesAuditAndLeavesAllDownstreamTablesUntouched` usa `IdentityPrincipal` obtido pelo `UserRepository` com OWNER e catálogo de permissões efetivo no banco. O teste injeta essa autenticação na fronteira HTTP e não substitui o adapter de `CurrentActor`. Os testes unitários cobrem autoridade por ação antes e depois do lock e troca de identidade contextual. |
| AC2 — Recebimento e inspeção são fatos separados | O teste de OWNER verifica que recebimento não cria inspeção, que a inspeção exige o recebimento e que a resolução referencia a inspeção corrente. O snapshot mantém por linha o recebimento, a inspeção, a resolução aplicável e a avaliação pendente. `exceptionalArrivalsPreserveStateAndQuantitiesAndGuardPreviouslyWithdrawnLines` e `uncertainAndUnmatchedArrivalsAreVisibleWithoutInferringReceiptOrReopeningClosedReturn` comprovam a distinção entre chegada e recebimento, inclusive após retirada ou encerramento. |
| AC3 — Transições inválidas/stale rejeitadas | `malformedMassAssignedCrossScopeAndStaleCommandsHaveDistinctErrors`, `receiptInspectionResolutionPrerequisitesAndStableObligationsAreProtected` e as constraints verificam entrada, escopo e pré-requisitos. `commandReplayIsExactStableAndIndependentOfSharedTracingCorrelation` preserva a resposta imutável e correlação sem confundir commandId. `duplicateReceiptCommandsOnSameOrderSerializeAndReplayExactlyOnce`, `sameCommandIdAcrossOrdersRejectsUniqueConflictAndRollsBackLosingTransition`, `receiptAndWithdrawalUseSameRootLockAndRejectTheStaleContender` e `committedArrivalPreventsWaitingWithdrawalFromAcceptingSyntheticAbsence` executam transações concorrentes reais. |
| AC4 — Resolução conserva a separação de efeitos | O teste do fluxo OWNER compara hashes dos snapshots de todas as tabelas Catalog, Payment e Messaging, além de `event_publication` e do registro original de Order, antes e depois das operações. `REFUND_DUE` é um fato local durável. `HOLD_FOR_EVALUATION` preserva casos sem resolução aprovada, inclusive pedido de troca sem coordenação de aceite, variante e reserva. Efeitos e sua originação permanecem em Return005 e nas Tasks consumidoras. |

## Persistência, auditoria e segurança

`orders.return_admin_operation` é um diário append-only com commandId global, JSON do comando validado, campos estruturados, ator, correlação, instante do PostgreSQL e revisão resultante. FKs compostas exigem processo, item e pré-requisito da ação correta na mesma linha. Uma linha possui recebimento único. `databasePreservesOperationalFactsAndRejectsCrossLinePrerequisites` comprova o vínculo e recusa UPDATE/DELETE. `auditFailureRollsBackReceiptAndDiaryWithoutPartialWrites` injeta falha no `AuditApi` e confirma rollback de estado, diário e revisão.

O `ReturnAdministrationService` abre transação `READ COMMITTED`, o adapter exige transação existente e verifica isolamento. O mesmo lock Order coordena chegada, recebimento e retirada. A fundação consulta os fatos persistidos de chegada ao verificar ausência física, inclusive para linha retirada anteriormente. Nova análise administrativa usa `startReview` com replay controlado pelo diário, conservando o contrato anterior de `review`.

A review focal identificou que o UUID de evidência sem resolvedor disponível era insuficiente para consultar o motivo. A correção acrescentou `reason` ao comando e à coluna do diário, obrigatório para análise, chegada excepcional e inspeção/resolução em avaliação. São aceitos de 1 a 280 caracteres, com rejeição de branco, controles e espaços nas bordas. `factualReasonsAreRequiredBoundedAndRejectBlankOrControlCharacters` cobre as quatro exigências. `factualReasonIsPersistedReadableAndProtectedByReplayAndDatabaseConstraints` comprova leitura administrativa, replay exato incluindo o motivo, constraint de obrigatoriedade e ausência do texto no audit global. A migration local da Sprint 17 foi ajustada antes do aceite ou deploy. As migrations das entregas anteriores permanecem preservadas.

A auditoria canônica `RETURN_ADMIN_OPERATION` guarda metadados permitidos de autor, recurso, ação, estado anterior/novo, evidência e correlação. O OWNER recebe sete autoridades por migration aditiva Identity. A evidência das guardas pós-lock é contextual. `SpringSecurityCurrentActor` lê o `SecurityContext` e não comprova revogação persistida durante uma requisição que já aguardava o lock.

`upgradesPopulatedOrderAndIdentityWithoutCreatingOperationalFactsOrChangingHistoricalData` aplica as 25 migrations anteriores de Order e Identity, grava usuário, role, Order, Return, item e histórico, e aplica somente as duas migrations novas. Compara todas as colunas históricas, confirma o diário vazio e concessões somente ao OWNER. `ReturnFoundationMigrationTest` mantém a prova da migration da fundação e acrescenta o upgrade administrativo. Os testes Identity preservam os checks anteriores com contagens atualizadas para 18 migrations e 51 permissões.

## Comandos e resultados

Java 24.0.2 com target 21. `postgres:18-alpine` efetivamente PostgreSQL 18.6 via Testcontainers na máquina Podman existente. Comandos executados a partir de `code/back/spacefit`, com `JAVA_HOME=C:/Program Files/Java/jdk-24`.

```powershell
./mvnw.cmd -q -DskipTests compile
./mvnw.cmd -q '-Dspring.datasource.hikari.connection-timeout=1000' '-Dtest=ReturnAdministrationIntegrationTest,ReturnFoundationMigrationTest,ReturnStoreIntegrationTest,IdentityDatabaseMigrationTest,ArchitectureVerificationTest' test
./mvnw.cmd -q '-Dspring.datasource.hikari.connection-timeout=1000' '-Dtest=ReturnAdministrationServiceTest,ReturnAdministrationIntegrationTest,ReturnFoundationMigrationTest,ReturnStoreIntegrationTest,IdentityDatabaseMigrationTest,ArchitectureVerificationTest' test
./mvnw.cmd -q '-Dspring.datasource.hikari.connection-timeout=1000' '-Dtest=ReturnAdministrationServiceTest,ReturnAdministrationIntegrationTest,ReturnAdministrationMigrationTest,ReturnFoundationMigrationTest,ReturnStoreIntegrationTest,IdentityDatabaseMigrationTest,ArchitectureVerificationTest' test
./mvnw.cmd -q '-Dspring.datasource.hikari.connection-timeout=1000' clean test
```

| Execução | Resultado e correção |
| --- | --- |
| Compile inicial | Exit 1 por tipo local de metadados `Map<String,Object>` incompatível com `AuditCommand`. Corrigido para `Map<String,String>` sem alterar o contrato compartilhado. |
| Compile após ajuste | Exit 0. Logs locais `sprint-17-compile-initial.log` e `sprint-17-compile-final.log`. |
| Focal inicial sem banco | Exit 1, 12 resultados reportados, 3 erros de bootstrap e 8 skips legados. Zero falhas de asserção. `podman machine list --format json` confirmou a VM desligada e `podman machine start podman-machine-default` restabeleceu o endpoint Docker existente sem reconfiguração. Log local `sprint-17-focal-initial.log`. |
| Focal PostgreSQL inicial | Exit 1, 38 testes, 2 erros e zero falhas/skips. Dois testes alternavam MockMvc e chamadas diretas depois do filtro limpar o contexto. A fixture restabeleceu explicitamente OWNER antes das chamadas diretas. Guardas produtivas preservadas. Log local `sprint-17-focal-podman.log`. |
| Focal antes da correção do motivo | Exit 0, 41 testes em 7 suítes, zero failures, errors e skips. Resumo filtrado pelas sete suítes efetivas do comando, sem contar relatórios históricos presentes no target. [Resumo focal](sprint-17-focal-summary.json). |
| Primeira regressão backend, antes da correção do motivo | 715 testes em 175 suítes com zero failures, errors e skips nos XMLs, mas o exit do processo ficou indisponível após o runtime perder a sessão. Resultado preservado com `exit: null`, sem alegação de exit 0. [Resumo anterior](sprint-17-backend-before-reason-summary.json) · [Manifesto anterior](sprint-17-source-before-reason-manifest.json). |
| Primeiro focal pós-motivo | Exit persistido 1, 21 resultados reportados, 4 erros de bootstrap e 8 skips legados, zero falhas de asserção. A VM Podman estava novamente parada e foi iniciada sem reconfiguração. Log local `sprint-17-reason-focal.log`. |
| Focal pós-motivo com Podman | Exit persistido 0, 43 testes em 7 suítes, zero failures, errors e skips. [Resumo pós-correção](sprint-17-reason-focal-summary.json). |
| Regressão backend final | Exit 0 recebido pelo processo e persistido em JSON. Após `clean test` e correção do motivo, 717 testes em 175 suítes, zero failures, errors e skips. Os 20 hashes finais conferem com o manifesto. O bruto está em `code/back/spacefit/target/sprint-17-backend-final.log` e os XMLs em `target/surefire-reports`. [Resumo integral final](sprint-17-backend-summary.json). |

O timeout Hikari de 1000 ms foi passado apenas nos comandos de teste devido a BUG-TEST-001 OPEN. Nenhum parâmetro produtivo foi alterado. Os resultados não representam uma regressão sem esse ajuste efêmero. Logs brutos são arquivos locais ignorados. O resumo final referencia o log e os relatórios XML da integral.

A integral final preserva os avisos conhecidos de encerramento Registry/Hikari e de Surefire após `System.exit(0)`. O exit efetivo do Maven foi 0. A validação frontend segue o escopo das respectivas Tasks, e a entrega atual altera backend e documentação.

## DoD e autoria

1. Escopo administrativo implementado com resoluções locais delimitadas, sem reinterpretar o contrato do owner. O coordenador confirmou a fronteira `REFUND_DUE`/`HOLD_FOR_EVALUATION` para Return004, conservando Exchange e os efeitos nas Tasks próprias.
2. Critérios acima comprovados nos 43 focais pós-correção e na regressão integral de 717 testes, ambos exit 0. Entrega em REVIEW, aguardando reconciliação independente.
3. Upgrade real, constraints, segurança HTTP/aplicação, concorrência, replay e rollback cobertos. Pendência de cutoff/fuso de Return003 segue fora deste commitment.
4. Contrato administrativo, modelo de dados, API, requisitos, caso de uso, rastreabilidade, conflito parcial e segurança atualizados. Graphify final executado após a correção de fonte com exit persistido 0, 14.367 nós, 39.198 arestas, 583 comunidades e zero endpoints inválidos. O parser SQL está indisponível para 54 arquivos, portanto as duas migrations foram verificadas diretamente e com PostgreSQL real. Atualização semântica de documentos é separada. [Resumo Graphify](sprint-17-graphify-summary.json).
5. Tentativas anteriores, resultados e manifesto preservados. Estado de release permanece `RELEASE NOT READY`, GitHub `PENDING / NOT VERIFIED` e BUG-TEST-001 OPEN. Phase 17 fará a revisão independente após REVIEW.

O [manifesto da Sprint 17](sprint-17-source-manifest.json) lista 20 arquivos de fonte/teste/migration, com 12 novos e 8 modificados. Dos 37 arquivos identificados nos manifestos 13–16, 30 mantêm o hash e 7 são versionados com hash anterior, atual e motivo. A correção do motivo alterou seis fontes novas da Sprint 17 e tem comparação com o manifesto anterior preservado. As migrations de Sprints anteriores não foram reescritas. AGENT-16 implementou e executou os comandos. O subagente `return17_unit` escreveu a versão inicial de `ReturnAdministrationServiceTest`, sem rodar Maven. AGENT-16 acrescentou a cobertura de motivo nesse arquivo. Revisão e consolidação de decisões de outros agentes conservam seus registros próprios.

## Reconciliação independente — 2026-11-11

AGENT-17 concluiu Phase17 e aceitou os quatro AC/cinco DoD no recorte técnico local. Return004 DONE, sem alterar código ou repetir Maven. [Verificações, limites e dependências](phase-17-sprint-17-2026-11-11.md). Referências anteriores à review pendente descrevem a entrega Phase16. GitHub PENDING / NOT VERIFIED; RELEASE NOT READY.
