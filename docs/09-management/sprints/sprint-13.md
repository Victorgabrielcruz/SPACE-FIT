# Sprint 13 — Decisão atômica Cancellation × Shipment

## Status e autorização

COMPLETED — PHASE 17 RECONCILED LOCALLY em 2026-11-05; reconciliação GitHub PENDING / NOT VERIFIED. O pedido atual do owner autoriza coordenação por agentes reais e continuidade de uma Sprint por vez até o escopo aprovado ou bloqueio efetivo. Substitui somente a regra histórica de parada após uma Sprint; preserva decisões de produto, segurança, arquitetura e limites de publicação. Nenhum commit, push, alteração remota ou deploy está autorizado por este plano.

## Baseline e objetivo

Baseline confirmada pelo AGENT-01: worktree `.worktrees/sprint-12`, branch `feat/sprint-12`, HEAD `3f0d8747a55eae7c9616ff463b9b204e41a6ef7b`, inicialmente limpo, descendente do checkout principal e Sprint 11. [Sprint 12](sprint-12.md) COMPLETED / PHASE 17 RECONCILED. Checkout principal com alterações preexistentes permanece preservado. A continuação local usa este worktree, distinguindo o SHA histórico do diff não committed.

Objetivo: tornar mutuamente exclusivas a confirmação local de Cancellation e a transição para SHIPPED, com revalidação após lock, causalidade persistente, idempotência e rollback integral. Não confundir confirmação local com conclusão dos efeitos pós-venda.

## Escopo committed

| Task | Issue existente | Entrega e limite |
| --- | --- | --- |
| [TASK-CANCELLATION-002](../implementation/epics/EPIC-CANCELLATION/tasks/TASK-CANCELLATION-002-enforce-atomic-cancel-ship-decision.md) | [#101](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/101) | Guards, transação atômica, processo/causa duráveis, auditoria, retry seguro e testes cancel×ship/cancel×cancel/rollback. Sem execução de Refund, estoque ou Notification. |

79 Tasks na baseline: 20 Done, 1 Ready, 9 Ready with open dependencies, 49 Blocked. Somente a única Ready entra nesta Sprint. Não se inventam duração, capacidade ou estimativas. GitHub continua fonte da execução remota; este plano não afirma sincronização ou readback atual.

## Entradas verificadas e decisões preservadas

CANCELLATION-001 e ORDER-ALIGNMENT-002 estão DONE nos registros canônicos e Sprint 12 reconciliada; PEND-TECH-009 está DECIDED. O [contrato derivado de Cancellation](../../03-architecture/cancellation-contract.md), FR-002/013, BR-002–007/027, UC-003, NFR-002/004/006/013 e ADR-001/004 fundamentam o escopo. A [decisão owner008/009](../decisions/owner-completion-lock-coordination-2026-10-27.md) exige Order primeiro, releitura e autorização/invariantes após lock; primeiro commit válido vence. Rejeição não cria cancelamento de negócio ou obrigação financeira. Intenção, estado e causa da decisão devem permanecer atomicamente recuperáveis.

BR-002 permite somente cliente proprietário, pedido inteiro e IN_PREPARATION. BR-003/004 proíbem cancelamento pré-envio após SHIPPED. Reutilizar o mecanismo aprovado PostgreSQL/JPA equivalente, locks somente necessários, IDs determinísticos, sem provider sob lock. A intenção da Sprint 12 não concede reserva de elegibilidade nem impede envio antes da decisão válida.

## Sequência para AGENT-16

1. Confirmar Git/diff e ler Task, Epic, contrato, decisões e fontes de traceability; usar Graphify e verificar implementação exata de CancellationService/Store, OrderFulfillmentService/Store, lifecycle, audit, API e migrations. A consulta Graphify desta Phase 15 encontrou OrderFulfillmentService.ship/transition e o lock existente; a fonte confirma lock e revalidação de fulfillment. Cancellation está no módulo Order, não em módulo novo.
2. Implementar somente a unidade local aprovada, preservando identidade canônica e protocolo de lock compartilhado entre os dois caminhos. Persistir causa/intenção da decisão sem executar consumidores futuros. Documentar contrato HTTP e representação de confirmação local conforme implementação; não apresentar Completion antecipado.
3. Provar os quatro AC e cinco itens DoD com testes reproduzíveis e fontes diretas, atualizando documentação afetada e evidência por critério. Após código, executar `graphify update .` e registrar limitações.
4. Entregar ao coordenador para AGENT-17 em passe separado; não promover outra Sprint antes da revisão. Se surgir decisão material, registrar tarefa, causa/evidência, dependência, ação de desbloqueio e responsável; não inventar comportamento.

## Segurança, dados e validação

Sessão, CSRF, authorities e ownership existentes permanecem obrigatórios. Revalidar autorização sob lock; recurso alheio mantém ocultação uniforme. Não aceitar actor/customer/estado/valor/efeitos autoritativos do cliente. Auditar estado anterior/resultante, causa e correlation sem segredo/PII desnecessária.

Testes em PostgreSQL isolado real: cancel×ship com ambos os vencedores possíveis, cancel×cancel, replay/retry sem novo processo/causa, estado inelegível, ownership/IDOR e falha transacional após alteração parcial. Demonstrar vencedor observável, rejeição segura e rollback sem estado/audit/causa parcial. Verificar ausência de chamadas financeiras/estoque/notificação fora do escopo. Testes unitários não substituem a prova concorrente de persistência.

Reutilizar infraestrutura de integração existente. Sprint 12 usou Java24 target21 e Maven local, Podman existente/Docker API e Testcontainers PostgreSQL18.6; conferir disponibilidade hoje antes de executar. Seus 650 testes backend/166 suítes e 75 frontend são evidência histórica, não validação atual. Executar focais e regressão backend adequada ao impacto; frontend/typecheck somente conforme mudanças. Não aceitar integração skipped como prova. Registrar comandos, versão, contagens, exit codes, falhas e limites. Migrations novas somente se necessárias e aditivas; não editar aplicadas. Inspeção SQL direta obrigatória devido à limitação do parser Graphify.

## Riscos, gates e rollback

Principais riscos: inversão de locks, autorização obsoleta, duplicação de causa, CANCELLED sem intenção recuperável e resposta confundida com efeitos concluídos. SEC-WO-001/PEND-SEC-001 e demais gates permanecem; 004–007 não são resolvidos por esta Task. Sem provider real, produção ou staging externo. RELEASE NOT READY.

Rollback deve preservar processo, causas e histórico; não apagar ledger para downgrade. Se houver migration, registrar compatibilidade e plano concreto na evidência. Conflitos permanentes não recebem retry infinito; falhas transitórias exigem rollback e revalidação completos conforme decisão009.

## Definition of Done, resultado e continuidade

Task implementada no escopo aprovado; 4 AC/5 DoD comprovados; testes pertinentes realmente executados; API/dados/segurança/documentação/rastreabilidade atualizados; Graphify executado; bloqueios explícitos e review AGENT-17 concluída. Eventual impossibilidade de publicação remota é reportada separadamente, sem simular status GitHub.

Resultado da Phase 15: critérios de entrada atendidos; zero testes de aplicação executados nesta Phase documental. Phase 16/17 pendentes. Carry-over e discovered work serão registrados após execução, preservando este commitment. Próximo agente: AGENT-16, exclusivamente CANCELLATION-002.


## Resultado da Phase 16 — aguardando review AGENT-17

Uma Task committed implementada e em REVIEW local; quatro AC e cinco itens técnicos de DoD comprovados na [evidência](../../../support/evidence/testing/sprint-13-cancellation-atomicity.md). Focais finais38/6suítes e regressão658/166 PASS, zero failures/errors/skips, exit0. Primeiros dois failures HTTP403 foram corrigidos incluindo a rota na authority existente; histórico preservado. Graphify exit0,13720nós/37175arestas/539comunidades com limitações SQL/semântica documentadas. Fonte identificada por SHA baseline+manifesto de hashes do diff; nenhum commit ou status GitHub alterado.

Causa local durável e decisão confirmada não significam efeitos completos ou FR002 integral. Nenhuma Task adicionada ao commitment. Próximo agente17 deve revisar/reconciliar e somente então reavaliar Stock002/planejamento seguinte. RELEASE NOT READY; gates não dispensados.

## Phase 17 — review separada e continuidade

[Review formal local](../../../support/evidence/testing/phase-17-sprint-13-2026-11-05.md): 1 committed / 1 COMPLETED, zero partial/blocked/failed validation no commitment. 4 AC/5 DoD atendidos, 11 hashes e relatórios658/166 conferidos; nenhum código alterado nem teste verde repetido nesta review. Sem carry-over ou Task nova. Dados, API, segurança, compatibilidade e limites de Graphify conferidos. Rechecagem do contexto não prova revogação de requisição em andamento; RISK-SEC-002 OPEN.

Backlog técnico local: 79 Tasks, 21 Done/1 Ready/9 com dependências abertas/48 Blocked. Somente Stock002 passa Ready; ainda sem Sprint futura. AGENT-15 recebe o próximo planejamento. GitHub não consultado nem atualizado; publicação/reconciliação remota requer ação autorizada e readback, sem impedir a continuidade local prevista no plano. Gates permanecem: RELEASE NOT READY.
