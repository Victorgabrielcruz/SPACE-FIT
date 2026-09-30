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
| [Sprint 07](sprint-07.md) | `PLANNED — PHASE 15` | Somente `ORDER-ALIGNMENT-002` / #137: fulfillment autorizado, audit, concorrência e publicação única. Autonomous loop autorizado; sem Phase 18. |
| Ciclos seguintes | `PROPOSED`, sem Tasks committed | Reavaliar frontier após Sprint 7; demais fluxos conservam HARD/PEND/gates. Cleanup continua proposta; staging/deploy/Phase 18 exigem autorização específica. |

Fonte de escopo e status: [task index](../implementation/task-index.md) e planos das [Sprints 01](sprint-01.md), [02](sprint-02.md), [03](sprint-03.md), [04](sprint-04.md), [05](sprint-05.md) e [06](sprint-06.md). O [GitHub Project](https://github.com/users/Victorgabrielcruz/projects/5) projeta execução; não substitui as Tasks locais.
