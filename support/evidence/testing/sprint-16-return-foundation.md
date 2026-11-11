# Sprint 16 — evidência de execução da fundação de Return

Commitment único `TASK-RETURN-002` / #159. Worktree `.worktrees/sprint-12`, HEAD `3f0d8747a55eae7c9616ff463b9b204e41a6ef7b` com entregas locais anteriores. O [manifesto](sprint-16-source-manifest.json) separa nove arquivos de código, migration, fixture e testes desta Sprint e verifica os 28 hashes das Sprints 13–15. [Plano](../../../docs/09-management/sprints/sprint-16.md) · [Task](../../../docs/09-management/implementation/epics/EPIC-RETURN/tasks/TASK-RETURN-002-persist-return-items-and-quantities.md).

## Critérios de aceite

| Critério | Evidência |
| --- | --- |
| AC1 — Return, ReturnItem e processos dependentes distintos | `ReturnProcess` modela o agregado e a projeção das linhas. A migration adiciona três tabelas no schema Order com FKs compostas ao processo e à compra. `sqlRejectsCrossOrderReferencesInvalidStateAndHistoryMutation`, `upgradesOrderAndLineSnapshotsWithoutBackfillingReturns`, testes de domínio e `ArchitectureVerificationTest`. |
| AC2 — Quantidades inválidas/sobrepostas rejeitadas | `ownershipDeliveryMembershipAndQuantitiesAreRevalidated` e teste de constraints rejeitam quantidades inválidas, linhas alheias, abertura sem autoridade de entrega e conflito de ID. `concurrentAuthorizationWaitsForOrderThenRecomputesCapacity` observa a segunda conexão PostgreSQL aguardando o lock real, recalcula após o commit e recusa excesso sem gravar histórico. `failureAfterMultipleItemChangesRollsBackStateAndHistory` comprova rollback transacional após mutação de duas linhas e do histórico. |
| AC3 — Transições aprovadas | `requestAndReviewDoNotReserveAndReviewReplayCannotReopenAfterAuthorization` e `concurrentReviewRereadsAfterAuthorizationAndPreservesCommitments` comprovam autorização e análise sem liberação. Os testes `withdrawalBeforeAuthorizationAndOnLastLineIsIdempotent`, `wholeWithdrawalNeedsEvidenceForEveryLineAndReleasesAtomically` e `lastLineWithdrawalCannotCloseWithKnownOrUncertainArrivalOfPreviouslyWithdrawnLine` cobrem retirada parcial por linha, desistência integral atômica e guarda da prova em linha já retirada. `mixedProjectionKeepsReceivedConsumedAndOtherLinesIndependent` usa fixture de um fato de recebimento para provar consumo/projeção e impedimento de retirada. |
| AC4 — Histórico causal | `return_transition` preserva ator, correlação, instante, escopo e prova aplicável com proteção append-only. Testes de histórico e constraints comprovam FK ao item da própria Return, recusa de UPDATE/DELETE, ausência de duplicação em replay e preservação da causa na retirada e revisão. |

## Validação executada

Java 24.0.2 com target 21, Maven wrapper e `postgres:18-alpine` efetivamente PostgreSQL 18.6 via Podman local. Os comandos foram executados a partir de `code/back/spacefit` no mesmo worktree.

```powershell
$env:JAVA_HOME='C:/Program Files/Java/jdk-24'
./mvnw.cmd -q '-Dspring.datasource.hikari.connection-timeout=1000' '-Dtest=ReturnStoreIntegrationTest,ReturnFoundationMigrationTest,OrderLifecycleMigrationTest,ArchitectureVerificationTest' test
./mvnw.cmd -q '-Dspring.datasource.hikari.connection-timeout=1000' '-Dtest=ReturnProcessTest,ReturnStoreIntegrationTest,ReturnFoundationMigrationTest,OrderLifecycleMigrationTest,ArchitectureVerificationTest' test
./mvnw.cmd -q '-Dspring.datasource.hikari.connection-timeout=1000' clean test
```

1. Primeira tentativa focal compilou e passou arquitetura. Exit 1, 4 resultados reportados, 0 falhas de asserção, 2 erros de bootstrap de Testcontainers e 1 skip legado. `podman machine list --format json` mostrou a VM existente desligada. `podman machine start podman-machine-default` restabeleceu `npipe:////./pipe/docker_engine`, sem reconfiguração. Log local `sprint-16-focal.log`. [Resumo inicial](sprint-16-focal-initial-summary.json).
2. Focais PostgreSQL passaram com exit 0, 15 testes, 5 suítes e zero failures, errors e skips. Os focais incluem dois testes unitários acrescentados após a primeira tentativa, sem alteração de fontes produtivas entre as tentativas. [Resumo focal](sprint-16-focal-summary.json). Log local `sprint-16-focal-podman.log`.
3. Regressão backend integral passou com exit 0 e 694 testes em 172 suítes nos XMLs gerados após `clean`, com zero failures, errors e skips. O log registrou um retry recuperável do transporte Podman e os avisos conhecidos de encerramento Registry/Hikari e Surefire após `System.exit(0)`. O log bruto ficou em `code/back/spacefit/target/sprint-16-backend.log` e os XMLs em `target/surefire-reports`. [Resumo integral](sprint-16-backend-summary.json).

O timeout Hikari de 1000 ms é efêmero nos comandos de teste devido ao BUG-TEST-001 OPEN. A migration foi conferida diretamente e com Flyway. O teste específico de upgrade aplica sete migrations de Order até `V202611051200` e depois somente a oitava, preservando o pedido e o item por comparação de todas as colunas. A suíte legada também começa antes da evolução do lifecycle de Order e prova a preservação dos pedidos históricos.

## Definição de Done e limites

1. Escopo técnico circunscrito à fundação de Return, com agregado interno a Order e transações no schema proprietário. A representação de análise quando todas as linhas já foram retiradas preserva a guarda de ausência física necessária ao encerramento.
2. Critérios, focais e regressão integral comprovados acima. O resultado fica em REVIEW até reconciliação independente pela Phase 17.
3. Migration aditiva e FKs/estados/constraints verificadas em PostgreSQL real. A fronteira interna verifica Customer/Order, entrega registrada, quantidade, vínculo de prova e guardas locais. A futura aplicação precisa verificar permissões, solicitação expressa e verdade atual da evidência sob a mesma coordenação. Provas sintéticas dos testes e referência UUID não equivalem a um fluxo operacional.
4. Contrato interno, modelo de dados e referências de requisito/API atualizados. `graphify update .` executado no worktree após o código com exit 0, 14.168 nós, 38.408 arestas, 581 comunidades e zero endpoints inválidos. A atualização AST indexou as classes de Return. O parser de SQL estava indisponível para 52 arquivos e a atualização semântica de documentos é separada. [Contrato interno](../../../docs/03-architecture/return-foundation-contract.md) · [Modelo de dados](../../../docs/03-architecture/data-model.md) · [Resumo Graphify](sprint-16-graphify-summary.json).
5. Manifesto, resultados, tentativa de bootstrap e limites preservados. Recebimento/inspeção e registro operacional de chegada excepcional continuam nos escopos próprios. Nenhum endpoint, efeito de Refund, Exchange, estoque, Notification ou Completion nesta entrega. Gates jurídicos e operacionais permanecem. Estado de release `RELEASE NOT READY` e GitHub `PENDING / NOT VERIFIED`.
