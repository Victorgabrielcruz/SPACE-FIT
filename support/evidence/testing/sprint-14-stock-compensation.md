# Sprint 14 — compensação causal de venda online cancelada

2026-11-05; AGENT-16, Phase16. **Phase16 concluída — REVIEW local aguardando AGENT-17.** Worktree `.worktrees/sprint-12`, branch `feat/sprint-12`, HEAD histórico `3f0d8747a55eae7c9616ff463b9b204e41a6ef7b` + entrega local revisada da Sprint13 + diff14. Sem commit, push, alteração GitHub, provider real, deploy ou produção.

[Manifesto14](sprint-14-source-manifest.json) identifica oito arquivos fonte/teste: cinco de produção e três testes. [Manifesto13](sprint-13-source-manifest.json) identifica separadamente onze arquivos anteriores; seus hashes foram preservados. Não se apresenta o HEAD histórico como novo SHA de entrega.

## Escopo e arquitetura

Task única STOCK-COMPENSATION-002/#171. Novo `CatalogCancellationCompensationApi` aceita somente OrderId e CancellationId. Sempre consulta `CancellationStockAuthority`, implementado por adapter de Order que exige transação existente, bloqueia Order e consulta somente schema próprio. Catalog não importa internals de Order; inversão do port mantém dependência Order→Catalog sem ciclo. O chamador não fornece objeto autorizado, ator, variante, quantidade ou deltas. Authority exige processo/decisão confirmados da mesma Order, CANCELLED/APPROVED canônico, sem envio/entrega e timestamps/ator/correlation coerentes.

Catalog deriva reserva CONSUMED e ONLINE_SALE originais da referência ORDER/orderId, exige reserva/itens/quantidades exatos e bloqueia os estoques em ordem determinística. Atualização física e movimentos ONLINE_SALE_REVERSAL são atômicos; reservado não aumenta. Reutiliza constraints causais, original_movement_id e append-only existentes. Sem migration nova. Uma causa com vários SKUs cria uma reversão por venda original/SKU, todas na mesma transação.

Comprovantes `CatalogInventoryMovement` retornam IDs/snapshots/timestamps do ledger e são estáveis em replay. Sem consumer003, Refund, Return/Exchange, Notification ou Completion. Campo stockSatisfied de Cancellation permanece false até integração/reconciliação própria. Sem nova publicação: Task admite resultado/evento, e a matriz010 registra StockChanged atual em outbox sem handlers ativos e consumers incompletos; não foi encontrado requisito explícito de emissão em toda mutação. Publishers/caminhos existentes não foram alterados. Resultado local não prova entrega/projeção/orquestração. Ver [contrato](../../../docs/03-architecture/causal-stock-contract.md).

## Quatro AC — evidência executada

| AC | Evidência |
| --- | --- |
| One cause creates one reversal | `confirmedCauseDerivesExactOriginalSalesAndStableLedgerResult`: duas vendas reais consumidas, decisão real de Order e autoridade real, exatamente uma reversão por original; quantidade/ator/vínculos derivados. `twoOrdersSharingMultipleSkusCompensateWithoutDeadlockOrLostUpdate` e `compensationAndConcurrentReservationPreservePhysicalAndReservedBalances` provam invariantes concorrentes PostgreSQL |
| Retry returns stable outcome | Replay no primeiro teste e `concurrentDuplicateCommandsReturnSameResultWithoutDoubleIncrease`: comprovantes iguais, nenhum aumento ou ledger duplicado; timestamps normalizados à precisão PostgreSQL |
| Unauthorized/invalid cause rejected | `causeMustBeConfirmedMatchOrderAndHaveConsumedCanonicalReservation`, `orderQuantitiesCannotOverrideReservationAndOriginalSale`, `cancelledStatusWithoutConfirmedDecisionCannotAuthorizeReversal`: ausência/intenção/causa alheia/reserva incorreta/quantidade incompatível/CANCELLED sem decisão rejeitados sem efeito. `authorityRequiresCallerTransactionAndKeepsOrderLockedUntilOuterCommit` prova adapter real e lock retido. API genérica permanece negada em CatalogEndpointSecurityTest |
| Rollback preserves stock/ledger | `faultAfterPartialLedgerInsertRollsBackAllStockAndLedgerThenRetrySucceeds` injeta falha SQL após primeira reversão e saldos já alterados; reverte lote/saldos e permite retry. `outerRollbackDoesNotLeaveCompletedStockEffect` prova rollback do chamador |

Os dez testes novos estão em `code/back/spacefit/src/test/java/com/spacefit/catalog/CancellationStockCompensationIntegrationTest.java`, usando PostgreSQL18.6 real via Testcontainers/Podman. A porta de autoridade não é mockada nessa suíte; apenas contexto de ator/cliente usa fixtures. `ArchitectureVerificationTest` verifica Spring Modulith sem ciclos/violação de boundaries; testes isolados de Catalog mockam a porta externa conforme composição já existente.

## Validação e cinco itens de DoD

| Verificação | Resultado |
| --- | --- |
| Escopo aprovado | Boundary interno e efeito local somente; nenhuma decisão de negócio/tecnologia nova ou consumidor antecipado |
| Compile Java24.0.2 target21 | exit0 |
| Focais de compensação/arquitetura/módulo/domínio/migration/API | Dez novos PASS na reexecução/exit0 +18 de suporte PASS na primeira execução; [resumo consolidado](sprint-14-focal-summary.json). Total28/6suítes, zero failures/errors/skips nas respectivas execuções verdes; não é um único comando28 exit0 |
| NewArrivals focal corrigido | 8 PASS/zero failures/errors/skips/exit0; [resumo separado](sprint-14-new-arrivals-summary.json) |
| Regressão final `mvnw.cmd -q -Dspring.datasource.hikari.connection-timeout=1000 clean test` | **668 testes /167 suítes /0 failures /0 errors /0 skipped, exit0**; [resumo final](sprint-14-backend-summary.json). Propriedade efêmera restrita ao teste; não é alegação de comando vanilla verde. |
| Dados/API/segurança | Sem migration nova; revisão direta das SQLs/constraints existentes, bootstrap e testes reais; API interna sem endpoint público e validação server-side da causa |
| Documentação/rastreabilidade | Contrato interno, dados, API, Epic/Task/índice/Sprint/estado atualizados; [checks documentais](sprint-14-document-checks.json) |
| Graphify `graphify update .` | exit0,13813 nós/37461 arestas/577 comunidades; [resumo](sprint-14-graphify-summary.json). Zero endpoints inválidos. 50SQL sem parser; sem refresh semântico integral de documentos. 47self-loops:45baseline, visita recursiva preexistente já registrada na13 e chamada entre overloads fixture do teste novo representada como self-loop pelo AST |
| Frontend | Não executado: nenhuma fonte frontend alterada |

A evidência está versionada por manifestos dos diffs; logs locais preservam comandos. Arquitetura e SQL não são validadas apenas por Graphify. Sem skips como substituto de integração. Podman existente foi reutilizado sem reset/reconfiguração; containers de teste geridos por Testcontainers.

## Falhas e limites preservados

Uma chamada elevada foi rejeitada antes de executar por limite do serviço de revisão automática; não foi falha de teste nem determinação de insegurança. Após Continue, criação de arquivos e execução elevada foram separadas e a aprovação funcionou.

Primeiros focais:28 testes,0 failures,10 errors,0 skips,exit1; todos os erros na fixture SKU em minúsculas, rejeitada pela constraint canônica. Corrigida somente a fixture para uppercase. A suíte nova depois passou10/exit0; os18 de suporte já haviam passado. Sem relaxar constraint ou remover cenário.

Primeira regressão completa:661 testes/167 suítes,0 failures,1 error,0 skips,exit1; [resumo](sprint-14-backend-initial-summary.json). Único erro: bootstrap NewArrivals isolado não fornecia mock da nova porta externa. Adicionado ao lado dos mocks existentes somente nos dois testes @ApplicationModuleTest de Catalog; produção continua exigindo porta real, sem fallback. NewArrivals corrigido executou seus oito casos, enquanto a inicialização falha reportara apenas um erro de classe. Resultado final deve ser contado dos XMLs, sem presumir total.

Hikari/teardown de containers e timeout de encerramento do fork Surefire aparecem nos logs, como na Sprint13. O comando final retornou0 e todos os XMLs finais passaram; os avisos permanecem como limite, não prova operacional. Falha sintética SQL no teste de rollback é esperada e capturada pelo teste; não é erro final da suíte.

Rollback de aplicação preserva ledger e causas committed; não apagar reversões para repetir operação. Versão anterior não contém novo boundary; usar versão compatível ou pausar invocações/reconciliar, mantendo histórico e enums causais. Falhas transitórias exigem rollback/revalidação, sem retry infinito; erro de domínio inválido não aumenta estoque.

## Autoria, gates e próximo agente

AGENT-16 altera somente oito arquivos do manifesto14, contratos/API/dados, estado técnico de Stock002/Epic/índice, resultados Sprint14, execution-state e evidências/gerados Graphify. Sprint13 e seus onze hashes permanecem preservados. Plano14/roadmap foram preparados por AGENT-15. Consolidação Recovery002 do AGENT-07 é entrega independente. Pesquisa MercadoPago/Refund, proposta PEND-TECH-001 e atualização focal de PEND-TECH-005 pelo AGENT-05 são apoio fora do commitment; PEND005 continua PENDING e proposta001 não foi aprovada. Nenhuma Task Refund/recovery executada nesta Sprint.

Quatro AC/cinco itens técnicos de DoD demonstrados; Task em REVIEW, não DONE. Próxima passagem AGENT-17 para review separada de plano×AC/diff/testes/SQL/docs/Graphify e reavaliação de dependências, sem promoção automática. Sem sincronização nova de Issue/Project. SEC-WO-001/PEND-SEC-001, demais PENDs e gates permanecem em seus âmbitos. RELEASE NOT READY; nenhuma Phase18 executada.


## Complemento de ambiente e discovered work

Segunda integral:665 testes/167 suítes,0 failures,1 error,0 skipped; [resumo preservado](sprint-14-backend-second-summary.json). Único erro: StorefrontContentPersistenceIntegrationTest não criou PostgreSQL por NoHttpResponseException na API Podman. Podman respondeu depois com ~6,8GB livres de7,8GB, sem containers PostgreSQL remanescentes; não há evidência de falta de memória ou defeito do boundary. Repetição focal passou4/exit0, [resumo](sprint-14-container-retry-summary.json). Nenhuma fonte dessa suíte foi alterada.

O fork dessa integral ficou no shutdown após todos os XMLs: [dump](sprint-14-teardown-thread-dump.txt) confirmou espera Spring/Hikari por banco de container já parado. Encerrado somente PID13296 com horário de criação verificado; comando exit1 preservado, nunca classificado verde. BUG-TEST-001 OPEN foi registrado no discovered work da Sprint14, sem virar TD ou Task nova. Sem refatoração fora do commitment.

Nova integral usa `-Dspring.datasource.hikari.connection-timeout=1000` somente no comando Maven. Esse parâmetro efêmero limita espera por conexão do pool/teardown; não desabilita teste, relaxa assert/timeout de lock ou altera arquivo/configuração produtiva. Não é correção do bug de lifecycle. Gate desta execução: 668/167 e exit0, com propriedade de teste explicitada; BUG-TEST-001 permanece OPEN.


## Resultado final e passagem

Regressão final observada:668 testes/167 suítes,zero failures/errors/skips,Maven exit0 com timeout efêmero de conexão1s. Diferenças de contagem são explícitas: primeira integral reportou NewArrivals como um erro de classe em vez dos oito casos; segunda reportou StorefrontContentPersistence como um erro de container em vez de quatro casos. Nenhuma falha anterior foi apagada. Focais, arquitetura e autoridade real passaram; nenhuma fonte mudou depois do manifesto final. Sem nova execução de testes após esse resultado verde.

AGENT-17 deve verificar plano×quatro AC/cinco DoD×oito hashes14/onze hashes13×XMLs/SQL/contratos/Graphify, avaliar os limites de ambiente e reconciliar somente o estado local. Stock002 pode ser tecnicamente aceito após review; consumidores/Refund/Return/Exchange/recovery/gates não são promovidos. Nenhuma nova Ready é presumida; CANCELLATION003 ainda depende de Refund004/Notification001/mensageria e integração própria. Não publicar status GitHub sem autorização aplicável/readback.
