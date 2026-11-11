# Sprint 14 — Compensação causal de venda online cancelada

## Status e baseline

COMPLETED — PHASE17 RECONCILED LOCALLY em 2026-11-06; Phase15/16 executadas em 2026-11-05, histórico preservado. Reconciliação GitHub PENDING/NOT VERIFIED. Continuidade autorizada pelo owner, uma Sprint por vez, após [Phase17 da Sprint13](../../../support/evidence/testing/phase-17-sprint-13-2026-11-05.md). Sem commit, push, alteração remota ou deploy.

Worktree `.worktrees/sprint-12`, branch `feat/sprint-12`, HEAD histórico `3f0d8747a55eae7c9616ff463b9b204e41a6ef7b` **mais diff local revisado da Sprint13** e consolidação documental independente de recovery pelo AGENT-07. Não há novo SHA de entrega. [Manifesto da Sprint13](../../../support/evidence/testing/sprint-13-source-manifest.json) e review identificam a versão local examinada. Preservar todo o diff anterior, o checkout principal dirty e os documentos de recovery; nenhum reset ou reaplicação de baseline.

## Objetivo e commitment

| Task única | Issue existente | Entrega verificável |
| --- | --- | --- |
| [STOCK-COMPENSATION-002](../implementation/epics/EPIC-STOCK-COMPENSATION/tasks/TASK-STOCK-COMPENSATION-002-compensate-cancelled-online-sale.md) | [#171](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/171) | Boundary interno do Catalog que valida causa autoritativa de Cancellation e grava ONLINE_SALE_REVERSAL uma única vez, com resultado estável, estoque/ledger transacionais e prova concorrente. |

Backlog local reconciliado: 79 Tasks, 21 Done / 1 Ready / 9 Ready with open dependencies / 48 Blocked. Somente Stock002 está Ready e entra nesta Sprint; capacidade/duração não estimadas. Estado remoto PENDING / NOT VERIFIED; o commitment local não simula alteração de Issue/Project.

## Critérios de entrada e fontes

STOCK-COMPENSATION-001, ORDER-ALIGNMENT-001/002 e CANCELLATION-002 DONE no estado técnico local; PEND-TECH-009/010 DECIDED. Phase17 verificou os predecessores individualmente antes de promover Stock002. Não há decisão material aberta conhecida para este boundary de Cancellation; Return/Refund conservam seus próprios PENDs.

Fontes: [Task e AC/DoD](../implementation/epics/EPIC-STOCK-COMPENSATION/tasks/TASK-STOCK-COMPENSATION-002-compensate-cancelled-online-sale.md), [Epic](../implementation/epics/EPIC-STOCK-COMPENSATION/overview.md), FR-002/013, NFR-001/002/004/005/013, BR-005/006/027, UC-003/010, [ADR003](../../03-architecture/adr/ADR-003-return-exchange-and-stock-semantics.md), [ADR004](../../03-architecture/adr/ADR-004-durable-event-delivery-boundaries.md), [owner009](../decisions/owner-completion-lock-coordination-2026-10-27.md) e [matriz010](../../03-architecture/event-publication-decisions.md). Graphify consultado nesta Phase15 localiza movimentos, InventoryApplicationService, reservas, mapper e persistência; SQL/implementação exatos devem ser verificados diretamente na execução.

## Escopo, segurança e sequência para AGENT-16

1. Conferir diff acumulado e manifesto/review13; reler contratos de Cancellation, movimento causal, Task/Epic e decisões. Localizar como a venda original ONLINE_SALE e suas reservas se vinculam à Order; reutilizar a fundação Stock001 e seus índices/constraints, sem editar migrations aplicadas.
2. Expor somente comando/API interno do Catalog. Order continua authority de Cancellation; Catalog valida a causa efetivamente confirmada, não apenas UUID/intenção ou Order CANCELLED de outra origem. Quantidade, variante, venda original e referências causais derivam do servidor. Identificadores ou valores fornecidos por cliente/admin não autorizam compensação. Não criar endpoint público/genérico.
3. Coordenar locks Order antes de Stock, somente necessários; ordenar deterministicamente registros/SKUs e reler causa/invariantes após lock. Atualização de estoque, ledger, referências e resultado devem ser atômicos e idempotentes; replay retorna o mesmo resultado sem novo aumento nem causa paralela. Não chamar provider sob lock. Rejeitar causa ausente, alheia, incompatível, não confirmada ou vínculo de venda incorreto.
4. Registrar resultado/evento coerente com Task e convenções aprovadas. Se houver publicação interna durável, usar Registry; externo usa outbox em publicação distinta, um mecanismo por boundary. Não introduzir consumer/orquestração de CANCELLATION-003 nem migrar publicações alheias para completar esta Task. O boundary testável prepara seu consumidor futuro; não declara coordenação ponta a ponta concluída.
5. Atualizar contratos internos/dados/operação/rastreabilidade e evidência por AC/DoD; executar testes pertinentes e `graphify update .`; entregar a AGENT-17 para revisão separada antes de novo planning.

## Fora do escopo e gates

Não criar CancellationProcess novamente, executar Refund ou Notification, usar RETURN genérico, resolver Return/Exchange, implementar Completion ou consumer003. Não ampliar requisitos/arquitetura ou criar Tasks para preencher Sprint. SEC-WO-001/PEND-SEC-001 e demais gates continuam abertos. PEND-TECH-001 permanece em entrevista parcial pelo coordenador; PEND-TECH-002 já DECIDED com runtime pendente, ambos independentes desta entrega. RELEASE NOT READY; sem produção, staging externo ou provider real.

## Estratégia de validação e rollback

Quatro AC: uma causa gera uma reversão; retry retorna resultado estável; causa inválida/não autorizada é rejeitada; rollback preserva estoque/ledger. Provar com PostgreSQL real: duplicatas sequenciais/concorrentes, cancel×cancel/replay, atualização concorrente do mesmo estoque e múltiplos SKUs ordenados, vínculo de venda/quantidade server-side, causa somente intencionada versus confirmada, e injeção de falha que reverta estoque e movimento juntos. Preservar histórico original e constraints causais. Verificar isolamento contra tentativa de fabricar compensação por API genérica/admin ou referência alheia. Não substituir integração por mocks ou aceitar skips como prova.

Reutilizar infraestrutura local existente (Java24 target21, Maven local, Podman/DockerAPI e Testcontainers PostgreSQL18.6), verificando disponibilidade atual. Focais primeiro; regressão backend pelo impacto em estoque, locks, migrations e boundaries. Testes frontend somente se sua fonte mudar. Sprint13 passou658 testes/166 suítes e38 focais/6 suítes, zero failures/errors/skips/exit0; é evidência da entrega anterior, não valida Stock002. Registrar comandos, versão local/diff/manifesto, números, exit codes, falhas, limites e redaction. SQL exige inspeção direta pela limitação Graphify.

Rollback: manter ledger/venda original/causa e compatibilidade histórica; rollback transacional não deixa aumento sem movimento nem movimento sem aumento. Se houver migration aditiva indispensável, documentar upgrade/compatibilidade e rollback sem apagar dados. Falha permanente não recebe retry infinito; falha transitória exige rollback e revalidação conforme009.

## Critérios de saída e continuidade

Quatro AC/cinco DoD da Task integralmente demonstrados, fronteira de segurança/dados validada, documentação/rastreabilidade e Graphify atualizados, evidência preservada, nenhum blocker oculto e Phase17 concluída. Nenhuma outra Task é promovida por impressão ou execução parcial.

Phase15: entradas satisfeitas, plano e links locais validados; nenhum código ou teste de aplicação alterado/executado nesta fase. Phase16 e17 pendentes; resultados/carry-over/discovered work serão acrescentados sem reescrever este commitment. Próximo agente: **AGENT-16**, exclusivamente STOCK-COMPENSATION-002.


## Discovered work — BUG-TEST-001 (OPEN)

Defeito observado no ciclo de vida dos testes de integração: após relatórios funcionais, o shutdown do contexto Spring pode obter conexão Hikari de PostgreSQL cujo container já foi encerrado, atrasando ou prendendo o fork Surefire. [Dump da execução14](../../../support/evidence/testing/sprint-14-teardown-thread-dump.txt) comprova thread principal em ApplicationShutdownHooks e SpringApplicationShutdownHook em Hikari.getConnection durante fechamento do contexto. Warnings semelhantes já existiam nas Sprints12/13; a investigação não estabelece um defeito produtivo.

Impacto: gate de teste sem exit code tempestivo. Ação nesta execução: salvar evidência, encerrar somente fork verificado por PID/horário após XMLs completos, preservar execução como falha/interrompida e usar timeout de obtenção de conexão1s somente por parâmetro efêmero de teste. Isso não corrige o ciclo de vida e não altera asserts/locks, segurança ou configuração produtiva. Remediação PROPOSED: alinhar fechamento de contexto/Registry/pools antes da parada dos containers e reproduzir encerramento determinístico; prioridade/Task futura a definir. Não entrou no commitment14, sem novo Task ID/ADR ou refatoração. technical-debt.md não foi alterado, pois bug não é automaticamente dívida técnica.

A falha NoHttpResponseException da API Podman ao criar um container é limitação transitória de ambiente, distinta deste bug. Resultado e repetição focal são registrados na evidência da execução.


## Resultado da Phase16 — entrega para AGENT-17

Task única STOCK-COMPENSATION-002 em REVIEW local; quatro AC/cinco itens técnicos de DoD comprovados na [evidência](../../../support/evidence/testing/sprint-14-stock-compensation.md). Dez testes novos de compensação PASS e18 focais de suporte PASS em execuções distintas; NewArrivals8 e repetição de container4 PASS. Regressão final668 testes/167 suítes,zero failures/errors/skips,exit0 com `-Dspring.datasource.hikari.connection-timeout=1000` efêmero no comando de teste. Não afirmar execução vanilla verde; dois resultados integrais anteriores e seus erros permanecem registrados.

Oito arquivos14 identificados por manifesto separado dos onze da Sprint13, preservados. Sem migration nova, frontend, evento/consumer003 ou provider. Contrato/API interna/dados/FR002/CONF002006/Epic/Task/índice/estado atualizados. Graphify exit0,13813nós/37461arestas/577comunidades,zero endpoints inválidos,limitações de47self-loops/50SQL/semântica documental explícitas. BUG-TEST-001 permanece OPEN fora do commitment; sem refatoração/Task adicional ou dispensa de gate.

Sem carry-over de implementação conhecido, mas aceite final depende da review separada. Remoto PENDING/NOT VERIFIED,sem commit/push/deploy. Próximo AGENT-17 compara plano×AC/testes/hash/source/SQL/docs/Graphify e reavalia dependências; nenhuma sucessora é automaticamente Ready. RELEASE NOT READY.

## Phase17 — review separada, 2026-11-06

[Review formal local](../../../support/evidence/testing/phase-17-sprint-14-2026-11-06.md): uma committed/uma COMPLETED, zero partial/blocked/failed validation no commitment. Quatro AC/cinco DoD aceitos; oito hashes14/onze hashes13 e XMLs668/167 conferidos. Nenhum código alterado ou teste verde repetido na review. Comando final inclui timeout Hikari1s efêmero: não alegar vanilla verde ou BUG-TEST-001 corrigido.

Backlog79:22 Done/0 Ready/9 com dependências abertas/48 Blocked. Nenhuma sucessora promovida; CANCELLATION003 conserva Refund004, Notification001 e Messaging003. Sem carry-over do commitment; BUG-TEST-001 segue discovered work OPEN fora do escopo, sem Task nova. AGENT-15 recebe triagem de planejamento/bloqueios; não criar Sprint vazia. PEND001 teve aprovação parcial independente em 2026-11-06, sem encerrar emissão/reenvio/limites; decisão não implementa recovery. Remoto não verificado, sem commit/push/deploy; RELEASE NOT READY.
