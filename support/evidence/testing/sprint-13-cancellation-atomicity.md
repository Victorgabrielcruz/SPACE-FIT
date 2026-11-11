# Sprint 13 — decisão local atômica de Cancellation

2026-11-05; AGENT-16, Phase 16. Baseline `3f0d8747a55eae7c9616ff463b9b204e41a6ef7b` + diff local no worktree `.worktrees/sprint-12`, branch `feat/sprint-12`. Sem commit, push, alteração GitHub, deploy, provider real ou produção. [Manifesto SHA256 dos 11 arquivos fonte/teste/migration](sprint-13-source-manifest.json) identifica a versão validada; nenhuma alteração funcional posterior aos testes finais.

## Entrega e AC

| AC original | Evidência de implementação e validação executada |
| --- | --- |
| Nunca CANCELLED e SHIPPED na mesma decisão | `CancellationService.confirm` e `OrderFulfillmentService` bloqueiam a mesma Order, releem estado/authority; SQL guardado mantém payment APPROVED e nega shipped/legacy. `cancellationCommitWinsAgainstWaitingRealShipment` e `shipmentCommitWinsAgainstConfirmationOfExistingIntention` usam os serviços reais, duas transações PostgreSQL e latches para provar ambos vencedores |
| Vencedor observável e resultado seguro | GET/POST refletem `localDecisionConfirmed`, audit ORDER_CANCELLED traz previous/new status, ator, causa/correlation/timestamp; concorrente recebe conflito sem decisão parcial. `confirmationIsLocallyDecidedAndRecoverableWithoutCompletingEffects`, testes das duas corridas e `confirmationRevalidatesAuthorityAfterWaitingForOrder` |
| Retry sem novo processo/causa | UNIQUE(order_id) na intenção e PK/FK cancellationId na decisão, ambos append-only; retorno da decisão existente sob lock. `concurrentConfirmationsCommitOneDecisionAndAudit` e replay no teste de confirmação; intenção antiga após SHIPPED continua não confirmada e confirm/retry é rejeitado |
| Rollback integral | Mesma transação altera Order, intenção/decisão e audit. `confirmationRollbackRestoresOrderAndRemovesNewProcessDecisionAndAudits` injeta falha após estado/audit; `decisionInsertFailureRollsBackAlreadyChangedOrderAndPreservesExistingIntention` injeta falha PostgreSQL na inserção de decisão após UPDATE Order e prova retry posterior |

Testes acima em `code/back/spacefit/src/test/java/com/spacefit/order/CancellationIntegrationTest.java` (17 casos, oito novos). API adicional exige sessão/CSRF/ORDER_CANCEL_OWN, ownership, corpo vazio e no-store; IDOR, autoridade, payload autoritativo e estado inelegível testados. Request original continua intenção; confirmação explícita `/cancellation/confirmation` retorna202 com decisão local, nunca Completion. Refund/estoque/notificação não executados, Payment continua APPROVED e não nasce mensagem outbound. Rejeição `PENDING_PAYMENT→CANCELLED/REJECTED` é causa distinta preservada, validada pela regressão `OrderPaymentEventIntegrationTest`.

## DoD e comandos

| Verificação | Resultado |
| --- | --- |
| Escopo aprovado | Somente CANCELLATION-002; sem consumidores003/Refund/stock/Notification ou nova política de negócio |
| Compile Java24.0.2 target21, `mvnw.cmd -q -DskipTests compile` | exit0 |
| Focais finais, seis suítes Cancellation/Fulfillment/security/lifecycle migration/payment event | 38 PASS, zero failures/errors/skips, exit0; [resumo](sprint-13-focal-summary.json) |
| Regressão `mvnw.cmd -q clean test` | **658 testes /166 suítes /0 failures /0 errors /0 skipped, exit0**; [resumo completo](sprint-13-backend-summary.json) |
| Migrations/segurança/API | Migration aditiva `order/V202611051200__order_cancellation_decision.sql`, FK/PK/NOT NULL/index/trigger imutável; bootstrap real e upgrade legado em `OrderLifecycleMigrationTest`. Migrations anteriores intactas; SQL revisado diretamente |
| Documentação/rastreabilidade | API, modelo, contrato Cancellation, FR002 parcial, CONF002, Epic/Task/Sprint e estado atualizados; [checks de links](sprint-13-document-checks.json) |
| Graphify `graphify update .` | exit0,13720 nós/37175 arestas/539 comunidades; zero endpoints inválidos. 50SQL sem tree_sitter_sql; não houve refresh semântico completo de documentos. 46 self-loops:45 anteriores + função recursiva preexistente `support/evidence/generated/sprint12_validate.py:visit` agora detectada. Não foi alterada por esta Task |
| Frontend | Não executado nesta Sprint: nenhum código/contrato frontend alterado |

Ambiente autorizado: PostgreSQL18.6 isolado via Testcontainers e máquina Podman existente iniciada sem reset/reconfiguração. Docker API via named pipe; sem target externo. Não se aceita skip como prova. Os containers de teste têm ciclo de vida Testcontainers; a máquina Podman existente permanece disponível para continuidade.

## Falhas e limites preservados

Primeira tentativa de redirecionamento apontou pasta inexistente, portanto Maven não executou; não é PASS. Primeira execução focal real:31 testes,2 failures,0 errors/skips,exit1. Ambas respostas403 foram causadas pela rota nova ainda ausente no matcher HTTP exato; corrigido acrescentando somente essa rota à mesma authority ORDER_CANCEL_OWN, sem relaxar segurança. Focais ampliados e regressão final passaram depois. Logs locais `sprint-13-focal.log`, `sprint-13-focal-final.log`, `sprint-13-backend.log` preservam execução; resumos JSON são os artefatos concisos.

Hikari reportou conexões fechadas durante teardown; Surefire reportou timeout de saída do fork após System.exit(0). Comandos finais retornaram0 e todos XML contêm zero failures/errors/skips; isso não comprova prontidão operacional. Graphify não substitui revisão SQL/testes nem atualiza semântica documental integralmente.

Rollback: não apagar intenção/decisão/audit nem Orders cancelados. Migration aditiva deve permanecer com dados. Binário anterior lê intenção, mas não representa confirmação; usar versão compatível ou pausar comando e reconciliar antes de downgrade. A decisão persistida é causa recuperável, sem comprovar publicação Registry ou consumidor implementado. Sem retry automático infinito; conflito permanente é409, qualquer nova tentativa segura relê estado sob lock.

## Handoff e escopos de autoria

Phase16 atende quatro AC e cinco itens técnicos de DoD; Task local em REVIEW aguardando AGENT-17. GitHub permanece sem sincronização nova e não se afirma Issue/Project Done. AGENT-17 deve revisar plano×diff×AC/testes/migration/docs/Graphify, reconciliar localmente e reavaliar STOCK-COMPENSATION-002; não a promove por inferência. CANCELLATION-003 mantém HARDs próprios.

Arquivos AGENT-16: 11 fontes/testes/migration no manifesto; docs/04-api/api.md,03-architecture/{cancellation-contract,data-model}.md,02-requirements/functional-requirements.md,09-management/conflicts.md (somente CONF002), Epic/Task Cancellation002, linha Cancellation002 do task-index, resultados Sprint13 e execution-state; evidências `sprint-13-*` e gerados Graphify. Plano Sprint13/roadmap foi preparado por AGENT-15. AGENT-07 editou separadamente decisão owner-recovery-session-policy-2026-11-05, PEND002, ADR006, requisitos/segurança/evidência/Task/Epic Password Recovery e suas duas linhas no task-index; não é implementação desta Sprint. PEND002 DECIDED, runtime pendente. Entrevista001 não bloqueia Cancellation.

SEC-WO-001/PEND-SEC-001, gates legais/infra/operação e demais PENDs continuam em seus âmbitos. FR002 é parcial; RELEASE NOT READY. Nenhuma Phase18 executada.

## Limite de autorização explicitado pela review AGENT-17

O teste de alteração de authority durante a espera substitui CurrentActor por mock e comprova rechecagem da porta/contexto pós-lock. O adaptador real lê o SecurityContext da requisição: não demonstra releitura de roles no banco ou revogação de requisição já em andamento. RISK-SEC-002 permanece OPEN. Ver [review](phase-17-sprint-13-2026-11-05.md); não se fecha esse risco com os testes desta Task.
