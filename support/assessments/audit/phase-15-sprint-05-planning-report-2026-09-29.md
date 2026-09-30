# Phase 15 — Sprint Planning da Sprint 5 (2026-09-29)

## Baseline e método

Antes de qualquer alteração: branch `feat/sprint-04`, upstream `origin/feat/sprint-04`, HEAD local e tracking remoto `227796741ab72a5a09d4b8e987b7ff3afc007d2c`, working tree limpa. `git log` mostra a Phase 17 da Sprint 4 em `0c88738`, seguida pela análise de desbloqueio `5469971`, preparação `95f487e` e decisão do owner sobre PEND-TECH-010 em `2277967`. A [Sprint 4](../../../docs/09-management/sprints/sprint-04.md) está `COMPLETED — PHASE 17 RECONCILED`. Sprints [1](../../../docs/09-management/sprints/sprint-01.md), [2](../../../docs/09-management/sprints/sprint-02.md), [3](../../../docs/09-management/sprints/sprint-03.md) e 4 conservam, respectivamente, 5/5, 3/3, 1/1 e 2/2 Tasks committed/Done; seus planos não foram editados.

O [task-index](../../../docs/09-management/implementation/task-index.md) contém 79 linhas de Tasks e 79 IDs únicos, reconciliados com as 79 especificações. Distribuição canônica e Project `Phase 13 — Execution`: **11 Done, 1 Ready, 15 Ready with open dependencies (Project Backlog), 52 Blocked**. Nenhuma Task está em progresso/review/testing. O Project exibiu somente `TASK-MESSAGING-RELIABILITY-001` / #121 em `Ready`, Open e vinculada ao Epic #90; não havia opção, atribuição ou view de Sprint 5 na baseline. As views históricas e planos das Sprints 1–4 permaneceram com seus itens concluídos. A [Phase 18 histórica](../../../docs/09-management/release-readiness.md) continua `RELEASE NOT READY`.

Investigação: `graphify query` focal para Messaging/PEND, `graphify explain` de Task e publishers, documentação canônica e código focal quando a matriz não bastou. O grafo local tinha 13.017 nodes e 34.989 edges na baseline; a ausência conhecida de parser SQL (`TD-003`) exige fonte direta de migrations em execução futura. Graphify é navegação, não prova de funcionamento. Não foram executados testes de aplicação nesta Phase documental.

## PEND-TECH-010 e avaliação da candidata

`PEND-TECH-010` é `DECIDED` pelo owner, sem reabrir `ADR-004`: Identity↔Customer internos usam Registry; Reporting/Notification internos usam Registry e integrações externas são efeitos separados/outbox; exclusão Catalog→Storefront Content requer obrigação interna durável via Registry; investigação/replay/recovery têm papel funcional Owner / Technical Operator. A [matriz decidida](../../../docs/03-architecture/event-publication-decisions.md) descreve current vs target e a compatibilidade de mensagens em trânsito. Ela não migrou o código nem executou a Task.

`TASK-MESSAGING-RELIABILITY-001` é a única Ready. Não possui predecessor HARD aberto: `QUALITY-GATE-002` está Done como foundation e PEND-TECH-010 foi decidido. Seu escopo canônico é **documental/arquitetural**: inventário de publicações atuais e reservadas, boundary, payload, mecanismo único, owner, idempotência, retry, DLQ aplicável, ordering e recovery, revisão de arquitetura/contratos e consistency checks. Seus AC exigem classificação e owner de toda publicação crítica, ausência de dupla entrega sem decisão, retry/DLQ/recovery explícitos e PEND atualizado sem suposição. DoD exige AC/validação/documentação/rastreabilidade/evidência próprios e nenhum blocker oculto. A existência prévia da matriz é entrada, não evidência de DoD; `READY` não significa `DONE`.

Tamanho qualitativo: revisão transversal de Identity, Customer, Catalog, Storefront Content, Payment, Order, Reporting, Notification e Messaging, com distinção entre implementado e planejado. É concluível sem editar código, sem conta AWS ou staging, desde que parâmetros ainda pendentes sejam explicitamente delimitados. Reduz ambiguidade estrutural para as migrações futuras; não demonstra confiabilidade de runtime nem release readiness. Não se inventou velocity ou duração.

## Retenção/cleanup do Registry: análise e proposta

A resposta Q3 do owner exige que publicações concluídas não permaneçam indefinidamente, sem remover registros necessários para retry/recovery, com prazo e frequência configuráveis por ambiente e preferência por API nativa da versão adotada. Prazo concreto depende de `PEND-DATA-001`; frequência/alertas dependem de `PEND-OPS-001`; backup/restore deve ser alinhado a `PEND-OPS-002`. Spring Modulith 2.1.1 é declarado no `pom.xml`, e a [matriz](../../../docs/03-architecture/event-publication-decisions.md#retenção-e-limpeza-de-publicações-concluídas) aponta para a API oficial de exclusão temporal das concluídas.

Releitura de `MESSAGING-RELIABILITY-001–005` confirma que nenhuma Task cobre integralmente implementação, configuração, testes, validação e runbook desse cleanup: 001 não altera código; 002 migra registration; 003 trata transporte externo; 004 trata DLQ/recovery/observabilidade, sem AC de retenção/remoção temporal do Registry; 005 valida os mecanismos anteriores. Produzida a [proposta formal](../../drafts/messaging/completed-registry-publications-cleanup-task-proposal.md), sem ID, Issue, Project ou Sprint. Seu escopo e AC ficam **PROPOSED** e exigem aprovação do owner antes de Task canônica. Não altera o total de 79 Tasks.

## Decisão da Sprint e Project

**Sprint 5 pode existir: SIM.** Uma Task canônica está plenamente Ready e forma um objetivo coeso de foundation documental. O [Sprint Plan 05](../../../docs/09-management/sprints/sprint-05.md) contém **somente `TASK-MESSAGING-RELIABILITY-001` / Issue #121**. A ordem técnica é única; nenhuma Task bloqueada, com dependências abertas ou proposta foi incluída. O [roadmap](../../../docs/09-management/sprints/sprint-roadmap.md) foi atualizado. O Project recebeu a opção `Sprint 5`, atribuição somente de #121 e [view Sprint 5 — Execution](https://github.com/users/Victorgabrielcruz/projects/5/views/15) filtrada por `plan-item:TASK sprint:"Sprint 5"`, com um item `Ready`. Status, Epic, Priority e Plan Item de #121 permanecem inalterados. Não se atribuiu Sprint futura a mais ninguém.

## Dependências e limites

Após **futura conclusão** da 001: `MESSAGING-RELIABILITY-002/003` perdem predecessor HARD, mas devem ser reavaliadas junto da compatibilidade de mensagens e `PEND-TECH-006` de Refund; `004` ainda exige 003, infraestrutura e operação; `005` ainda exige 002/003/004 e validação de mecanismos. `ORDER-ALIGNMENT-002` tem Order 001 Done, mas aguarda a matriz/evidência de evento; `NOTIFICATION-001` ainda depende de `PEND-TECH-003`. Nenhuma foi promovida agora: planned ≠ Done. O backlog após o planejamento permanece 79/11/1/15/52.

`CONF-011` fica `PARCIALMENTE ALINHADO / OPEN`: 001 pode comprovar a matriz e localizar drift, mas fechamento requer migrações compatíveis e implementação. `RISK-ARCH-001` fica `OPEN`: 001 pode fornecer identidade/mecanismo único e plano de testes; prova de idempotência, concorrência, redelivery, restart, recovery e ausência de perda/duplicação exige 002–005 e capacidades afetadas. `PEND-OPS-001/002`, `PEND-DATA-001`, `PEND-TECH-006`, `PEND-INFRA-001`, segurança financeira, Refund, staging, checkout real E2E, observabilidade, backup/restore, operação e legal preservam suas fontes e gates. Nenhum PEND, conflito ou risco foi fechado nesta Phase. A Phase 18 histórica não foi reexecutada.

## Preparação da Phase 16, sem execução

Ler integralmente Task 001/ADR/matriz; confrontar Graphify com fontes atuais e SQL direto; revisar publishers/consumers/Registry/outbox/inbox, tratar efeitos internos e externos separadamente, registrar owners e recovery, revisar contrato/payload e verificar consistency checks. Nenhuma migration é prevista pela Task documental; migrations, código, testes focais/integrados de runtime e regressão serão trabalho das 002–005 ou das capabilities conforme seus escopos. Preservar evidência de revisão com SHA e limitações; não marcar DONE por existência prévia da decisão.

## Reconciliação final

Validar diff completo, `git diff --check`, `git diff --stat`, ausência de secrets e ausência de alteração das Sprints 1–4, código e migrations. Atualizar Graphify por mudança documental. Persistir somente este plano, roadmap, proposta e evidência de planejamento mediante commit/push autorizado; confirmar HEAD local/remoto e working tree limpa. **Phase 16 não foi iniciada.**
