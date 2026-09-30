# Roadmap de Sprints

Este roadmap registra sequência e condições de entrada; não define datas, duração, capacidade ou autorização de execução.

| Ciclo | Estado | Objetivo e limite |
| --- | --- | --- |
| [Sprint 01](sprint-01.md) | `COMPLETED — PHASE 17 RECONCILED` | Cinco Tasks históricas de qualidade e segurança concluídas; a Phase 18 ainda resultou `RELEASE NOT READY`. |
| [Sprint 02](sprint-02.md) | `COMPLETED — PHASE 17 RECONCILED` | Três Tasks committed e três Done: contrato Catalog, fixture CSRF e seleção controlada de Mercado Pago para novos Payments de Order. Sem staging ou cobrança real. |
| [Sprint 03](sprint-03.md) | `COMPLETED — PHASE 17 RECONCILED` | Uma Task committed e Done: `TASK-QUALITY-GATE-004`. Suíte backend integral verde no SHA testado, sem staging ou release validado. |
| [Sprint 04](sprint-04.md) | `COMPLETED — PHASE 17 RECONCILED` | Duas Tasks committed e Done: `ORDER-ALIGNMENT-001` e `ORDER-ALIGNMENT-003`. Lifecycle persistente e autoridade financeira dos novos checkouts, com compatibilidade e testes próprios; 0 Tasks Ready após a revisão, sem alterar `RELEASE NOT READY`. |
| [Sprint 05](sprint-05.md) | `COMPLETED — PHASE 17 RECONCILED` | Uma Task committed e Done: `MESSAGING-RELIABILITY-001`. Goal documental cumprido com matriz crítica revisada e evidência própria; migrações e validação operacional permanecem futuras. |
| [Sprint 06](sprint-06.md) | `PHASE 16 EXECUTED — PENDING PHASE 17 REVIEW` | Uma Task committed: `MESSAGING-RELIABILITY-002` / #122. Goal: migrar com segurança as três publicações internas Identity↔Customer ao Registry, conciliando mensagens legadas em trânsito. A evidência de execução está na Task; a Sprint ainda requer revisão formal. |
| Ciclos seguintes | `PROPOSED`, sem Tasks committed | `ORDER-ALIGNMENT-002` permanece Ready sem Sprint; `MESSAGING-RELIABILITY-003–005` e demais fluxos exigem suas dependências. `PAYMENT-CHECKOUT-002/003` aguardam infraestrutura/staging. A proposta de cleanup do Registry ainda requer aprovação canônica. A ordem futura exige novo planejamento. |

Fonte de escopo e status: [task index](../implementation/task-index.md) e planos das [Sprints 01](sprint-01.md), [02](sprint-02.md), [03](sprint-03.md), [04](sprint-04.md), [05](sprint-05.md) e [06](sprint-06.md). O [GitHub Project](https://github.com/users/Victorgabrielcruz/projects/5) projeta execução; não substitui as Tasks locais.
