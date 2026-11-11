# Roadmap de Sprints

Este roadmap registra sequência e condições de entrada; não define datas, duração, capacidade ou autorização de execução.

| Ciclo | Estado | Objetivo e limite |
| --- | --- | --- |
| [Sprint 01](sprint-01.md) | `COMPLETED — PHASE 17 RECONCILED` | Cinco Tasks históricas de qualidade e segurança concluídas; a Phase 18 ainda resultou `RELEASE NOT READY`. |
| [Sprint 02](sprint-02.md) | `COMPLETED — PHASE 17 RECONCILED` | Três Tasks committed e três Done: contrato Catalog, fixture CSRF e seleção controlada de Mercado Pago para novos Payments de Order. Sem staging ou cobrança real. |
| [Sprint 03](sprint-03.md) | `COMPLETED — PHASE 17 RECONCILED` | Uma Task committed e Done: `TASK-QUALITY-GATE-004`. Suíte backend integral verde no SHA testado, sem staging ou release validado. |
| [Sprint 04](sprint-04.md) | `COMPLETED — PHASE 17 RECONCILED` | Duas Tasks committed e Done: `ORDER-ALIGNMENT-001` e `ORDER-ALIGNMENT-003`. Lifecycle persistente e autoridade financeira dos novos checkouts, com compatibilidade e testes próprios; 0 Tasks Ready após a revisão, sem alterar `RELEASE NOT READY`. |
| [Sprint 05](sprint-05.md) | `COMPLETED — PHASE 17 RECONCILED` | Uma Task committed e Done: `MESSAGING-RELIABILITY-001`. Goal documental cumprido com matriz crítica revisada e evidência própria; migrações e validação operacional permanecem futuras. |
| [Sprint 06](sprint-06.md) | `COMPLETED — PHASE 17 RECONCILED` | Uma Task committed e Done: `MESSAGING-RELIABILITY-002` / #122. Goal cumprido: três publicações internas Identity↔Customer no Registry, com legado reconciliável e idempotência de negócio. Review formal concluída; limites operacionais e release gates preservados. |
| [Sprint 07](sprint-07.md) | `COMPLETED — PHASE 17 RECONCILED` | Uma Task committed / Done: `ORDER-ALIGNMENT-002` / #137. Fulfillment backend autorizado, audit, concorrência PostgreSQL e publicação única; 623 testes backend PASS. Frontier sem Ready; loop pausado no checkpoint de dependências abertas. |
| [Sprint 08](sprint-08.md) | `COMPLETED — PHASE 17 RECONCILED` | ORDER-ALIGNMENT-004 / #139 committed e DONE; aceite versionado, histórico imutável e 632 testes backend PASS. 005 Ready, próxima Sprint automática; jurídico somente release gate. |
| [Sprint 09](sprint-09.md) | `COMPLETED — PHASE 17 RECONCILED` | ORDER-ALIGNMENT-005 / #140 committed e DONE; consumidores/contratos canônicos e regressão Payment-to-delivery, 633 backend e 17 frontend PASS. Epic Order 5/5; 0 Ready, checkpoint PEND-TECH-008/009. |
| [Sprint 10](sprint-10.md) | `COMPLETED — PHASE 17 RECONCILED` | COMPLETION-001/#104, checklist documental após owner008/009; runtime permanece nas Tasks próprias. |
| [Sprint 11](sprint-11.md) | `COMPLETED — PHASE 17 RECONCILED` | OPS001/#131 DONE documental; 37 checks de execução e 41 de review PASS. Catálogo operacional, owner/lacunas, redaction e processo de thresholds; sem valores finais ou monitoramento implantado. |
| [Sprint 12](sprint-12.md) | `COMPLETED — PHASE 17 RECONCILED` | Duas fundações entregues: CANCELLATION-001/#100 e STOCK-COMPENSATION-001/#170; 650 testes backend e 75 frontend PASS. |
| [Sprint 13](sprint-13.md) | `COMPLETED — PHASE 17 LOCAL; REMOTE PENDING` | CANCELLATION-002/#101 aceita tecnicamente; backend658/166 PASS, causa durável e concorrência/rollback. Stock002 Ready, sem Sprint futura; GitHub não verificado. |
| [Sprint 14](sprint-14.md) | `COMPLETED — PHASE17 LOCAL; REMOTE PENDING` | Stock002/#171 aceita tecnicamente;668/167 PASS com timeout Hikari efêmero explícito. BUG-TEST-001 OPEN;0 Ready após review, sem nova Sprint ou sincronização remota. |
| [Sprint 15](sprint-15.md) | `COMPLETED — PHASE17 LOCAL; REMOTE PENDING` | Recovery002/#142 aceita no lifecycle isolado;681/169 PASS com Hikari efêmero.0 Ready após review, sem fluxo público/email/reset/gate fechado; BUG-TEST-001 OPEN. |
| [Sprint 16](sprint-16.md) | `COMPLETED — PHASE 17 LOCAL` | Return002/#159 aceita. Regressão de 694 testes com timeout Hikari efêmero. Return004 pronta para planejamento. GitHub PENDING / NOT VERIFIED. |
| [Sprint 17](sprint-17.md) | `REVIEW — PHASE 16 LOCAL CONCLUÍDA` | Return004/#161, comandos administrativos autorizados, chegada excepcional e fatos por linha com auditoria. |
| Ciclos seguintes | Sem Tasks committed | Reavaliar backlog após a revisão da Sprint 17. Return003 aguarda cutoff e fuso. |

Fonte de escopo e status: [task index](../implementation/task-index.md) e planos das [Sprints 01](sprint-01.md), [02](sprint-02.md), [03](sprint-03.md), [04](sprint-04.md), [05](sprint-05.md), [06](sprint-06.md) e [07](sprint-07.md). O [GitHub Project](https://github.com/users/Victorgabrielcruz/projects/5) projeta execução; não substitui as Tasks locais.

## Sprint 10 — checklist de Completion

Somente COMPLETION-001 / #104: consolidar predicados/authorities aprovados após decisões 008/009. [Planning e resultado](sprint-10.md). Não planejar Sprint 11 neste run; nenhuma nova Task criada.

## Sprint 11 — novo run em 2026-11-04

Somente OPS001/#131 committed neste novo run autorizado; [plano e resultado](sprint-11.md). A regra de parada da Sprint 10 é histórica. Nenhuma Sprint 12 planejada; parar após Phase 17.

## Sprint 12 — novo run em 2026-11-04

Duas Tasks committed neste run autorizado; [plano e resultado](sprint-12.md). A parada da Sprint 11 é histórica. Parar após Phase 17, sem Sprint 13 ou Phase 18.

## Continuidade por agentes — 2026-11-05

Novo pedido explícito do owner autoriza ciclo contínuo com uma Sprint por vez, passando por planning/execution/review e decisões relevantes quando necessárias. As regras de parada dos runs anteriores permanecem históricas. AGENT-01 confirmou Sprint12 como baseline; AGENT-15 preparou [Sprint13](sprint-13.md), exclusivamente CANCELLATION-002. [Estado persistente](../implementation/execution-state.md). Sem alteração remota, commit ou deploy nesta Phase15.

Após review local da Sprint13, AGENT-15 preparou [Sprint14](sprint-14.md), exclusivamente STOCK-COMPENSATION-002. Baseline inclui diff local revisado sobre o mesmo HEAD histórico; não há commit novo. Decisões de recovery independentes preservadas.
