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
| Ciclos seguintes | Sem Tasks committed | Cancellation002 Ready; nenhuma Sprint futura atribuída. Cleanup permanece proposta; RELEASE NOT READY. |

Fonte de escopo e status: [task index](../implementation/task-index.md) e planos das [Sprints 01](sprint-01.md), [02](sprint-02.md), [03](sprint-03.md), [04](sprint-04.md), [05](sprint-05.md), [06](sprint-06.md) e [07](sprint-07.md). O [GitHub Project](https://github.com/users/Victorgabrielcruz/projects/5) projeta execução; não substitui as Tasks locais.

## Sprint 10 — checklist de Completion

Somente COMPLETION-001 / #104: consolidar predicados/authorities aprovados após decisões 008/009. [Planning e resultado](sprint-10.md). Não planejar Sprint 11 neste run; nenhuma nova Task criada.

## Sprint 11 — novo run em 2026-11-04

Somente OPS001/#131 committed neste novo run autorizado; [plano e resultado](sprint-11.md). A regra de parada da Sprint 10 é histórica. Nenhuma Sprint 12 planejada; parar após Phase 17.

## Sprint 12 — novo run em 2026-11-04

Duas Tasks committed neste run autorizado; [plano e resultado](sprint-12.md). A parada da Sprint 11 é histórica. Parar após Phase 17, sem Sprint 13 ou Phase 18.
