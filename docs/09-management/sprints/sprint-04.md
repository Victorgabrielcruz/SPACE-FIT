# Sprint 04 — Alinhamento canônico de Order

## Status

`COMPLETED — PHASE 17 RECONCILED`. A [view Sprint 4 — Execution](https://github.com/users/Victorgabrielcruz/projects/5/views/14) contém somente as duas Tasks abaixo, ambas Done. Na Phase 15, ambas estavam Ready e nenhuma havia sido executada; a Phase 16 concluiu cada uma e a [Phase 17](../../../support/evidence/testing/phase-17-sprint-04-2026-09-29.md) revisou implementação, validação e dependências. A fonte canônica de escopo, Acceptance Criteria e Definition of Done permanece cada Task. Não há duração, assignee, estimativa ou velocity decidida.

## Goal

Estabelecer a base persistente e compatível do lifecycle de Order e retirar o custo externo de entrega da autoridade financeira de novos checkouts, preservando a interpretação do legado e a segurança do valor cobrado. Isso prepara fulfillment e pós-venda, mas não os conclui.

## Scope e Tasks committed

| Ordem recomendada | Task / Issue | Resultado verificável |
| --- | --- | --- |
| 1 | [TASK-ORDER-ALIGNMENT-001](../implementation/epics/EPIC-ORDER-ALIGNMENT/tasks/TASK-ORDER-ALIGNMENT-001-evolve-canonical-order-lifecycle.md) / [#136](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/136) | `IN_PREPARATION`, `SHIPPED`, `DELIVERED`, timestamps e ator representáveis e persistidos; aprovação de Payment inicia o estado correto; transições inválidas rejeitadas; estratégia compatível para dados anteriores. |
| 2 | [TASK-ORDER-ALIGNMENT-003](../implementation/epics/EPIC-ORDER-ALIGNMENT/tasks/TASK-ORDER-ALIGNMENT-003-remove-delivery-fee-financial-authority.md) / [#138](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/138) | Novos totais/Payment excluem custo externo de entrega; valor é derivado no servidor; legado permanece interpretável; API/frontend e migração têm compatibilidade testada. |

## Candidate analysis e seleção

O backlog atual possui 79 Tasks: 9 DONE, 2 READY, 16 READY WITH OPEN DEPENDENCIES e 52 BLOCKED. As duas READY são as duas Tasks committed. Nenhuma READY foi adiada. QG-004 concluiu o backend quality gate integral antes deste planejamento, mas não tornou outra Task Ready por si só.

`ORDER-ALIGNMENT-001` não possui predecessor HARD ou PEND técnico aberto. Seu SOFT é o evento Payment aprovado e a foundation de qualidade; a migração, persistência, transições e compatibilidade dão tamanho qualitativo alto. Resolve parte de CONF-001, fornece estado base para `ORDER-ALIGNMENT-002`, Cancellation e Return, e permite evidência de domínio, PostgreSQL e compatibilidade. Inventário SQL direto é obrigatório por TD-003; dados não mapeáveis devem ser registrados sem inventar policy.

`ORDER-ALIGNMENT-003` também não possui predecessor HARD. `ORDER-ALIGNMENT-001` é SOFT: a ordem 001 → 003 é recomendação técnica para coordenar modelo, migrations e projeções, não nova dependência HARD. PEND-LEGAL-001/002 são gates externos de release, não bloqueiam o alinhamento técnico local. A Task é transversal e de tamanho qualitativo alto: checkout, Payment, API, frontend e dados legados. Resolve parte de CONF-003 e reduz divergência financeira/risco de tampering, com testes de cálculo, migração, API, frontend e compatibilidade.

Ambas compartilham Order, checkout e migrações; a sequência reduz retrabalho e permite revisão focada dos contratos. Não se presume capacidade numérica a partir das três Sprints anteriores. O compromisso de duas Tasks é qualitativo e condicionado ao DoD de cada uma; descoberta de blocker ou falha não autoriza fechamento parcial como DONE.

## Dependencies e ordem de execução

- **HARD:** nenhuma predecessora aberta para as duas committed. Nenhuma dependência HARD foi criada entre elas.
- **SOFT / execução:** concluir a base e estratégia de compatibilidade de 001 antes de aplicar as mudanças financeiras de 003; coordenar migrations e consumidores. O evento Payment aprovado e QG-004 são referências técnicas já existentes, não autorização para alterar Payment fora do escopo.
- **Externas / release:** PEND-LEGAL-001/002 e RISK-LEGAL-001 continuam abertos. A Sprint não valida política jurídica, staging, conta Mercado Pago, checkout E2E nem produção.
- **Dependentes:** 001 sustenta 002 e estados exigidos por Cancellation/Return; 003 sustenta a autoridade financeira e consumidores de Order. `ORDER-ALIGNMENT-005` ainda depende de 001–004 e de MESSAGING-RELIABILITY-001; não fica Ready por esta Sprint isoladamente.

## Pending Decisions e riscos

Nenhum PEND atual impede iniciar ou completar o escopo técnico aprovado das duas Tasks. PEND-LEGAL-001/002, PEND-DATA-001 e os demais PENDs de release permanecem abertos. Confirmar diretamente SQL e dados antes de definir backfill/rollback; eventual caso legado não mapeável deve ser classificado e encaminhado, sem escolher política por inferência. Preservar RISK-FIN-004, RISK-LEGAL-001 e riscos de alteração de valor, concorrência e compatibilidade. SEC-WO-001, SEC-IDENT-001 e PEND-SEC-001 não são fechados por este trabalho.

## Security considerations

Estados e atores são autoridade do servidor, com ownership e auditoria. O cliente não determina valor da cobrança. Preservar idempotência de retry, transições concorrentes e interpretação do histórico. Não usar secret ou chamada real ao Mercado Pago para validar estas Tasks.

## Validation strategy e evidência esperada

Na Phase 16, executar as Tasks separadamente. Para 001: testes de domínio, transição, persistência PostgreSQL/migration e compatibilidade de dados, incluindo aprovação de Payment e rejeição de transições inválidas. Para 003: cálculo autoritativo, API, Payment command, frontend, tampering, migration/backfill e regressão de legado. Registrar SHA, comandos, contagens, falhas, limites e evidência por Task; atualizar contratos e documentação afetados; Graphify após código. O gate backend integral de 595/0/0/0 da Sprint 3 é baseline histórica, não prova destas mudanças e não substitui seus testes.

## Definition of Done da Sprint

As duas Tasks satisfazem individualmente todos os Acceptance Criteria e Definition of Done, com migrations/contratos/segurança e testes aplicáveis verificados, evidência preservada, documentação/rastreabilidade atualizadas e review da Phase 17. Trabalho parcial ou blocker descoberto permanece visível. A Sprint não declara `RELEASE READY`.

## Results, carry-over e discovered work

Na Phase 16, `ORDER-ALIGNMENT-001` foi concluída com [evidência canônica](../../../support/evidence/testing/task-order-alignment-001-2026-09-28.md): 598 testes backend e 70 frontend verdes, além de typecheck. `ORDER-ALIGNMENT-003` foi concluída com [evidência canônica](../../../support/evidence/testing/task-order-alignment-003-2026-09-28.md): 600 testes backend e 70 frontend verdes, além de typechecks. A dependência HARD de 001 foi satisfeita para `ORDER-ALIGNMENT-002`, mas sua dependência arquitetural de `MESSAGING-RELIABILITY-001` e `PEND-TECH-010` continuam abertas. A relação SOFT de 003 com 004 foi satisfeita, mas os gates legais permanecem. Nenhuma Task adicional entrou na Sprint ou ficou plenamente READY.

## Phase 17 — Sprint Review & Reconciliation

A [revisão canônica](../../../support/evidence/testing/phase-17-sprint-04-2026-09-29.md) reconciliou Git, Project, especificações, migrations, código, evidências, 156 XML Surefire finais, frontend, documentação e Graphify. Resultado: **2 committed, 2 COMPLETED/DONE, 0 PARTIAL, 0 BLOCKED** no escopo committed; o Sprint Goal foi cumprido e a Sprint 4 está concluída. O último gate backend integral registrado para esta Sprint foi 600/0/0/0, `BUILD SUCCESS`; não houve nova execução de testes nesta review.

O backlog permanece com 79 Tasks: 11 Done, 0 Ready, 16 Ready with open dependencies e 52 Blocked, em acordo com o Project. `ORDER-ALIGNMENT-002/004/005`, Messaging, infraestrutura/staging, PAYMENT-CHECKOUT-002/003, Refund, segurança, operação e gates legais conservam seus requisitos próprios. A especificação futura de PAYMENT-CHECKOUT-003 foi alinhada ao estado `IN_PREPARATION` de novos Orders; `PAID` continua histórico. Nenhum PEND ou risco foi fechado, nenhuma Task foi adicionada à Sprint e a Phase 18 histórica permanece `RELEASE NOT READY`.

## Scope control

`ORDER-ALIGNMENT-002/004/005`, Cancellation, Return, Refund, staging, `PAYMENT-CHECKOUT-002/003` e gates de produção ficam fora da Sprint 4. Sprints 1–3 e suas Issues/históricos permanecem intactos. A Phase 18 histórica continua `RELEASE NOT READY`.

## Fontes

[Task index](../implementation/task-index.md), [Epic Order Alignment](../implementation/epics/EPIC-ORDER-ALIGNMENT/overview.md), [Sprint 3](sprint-03.md), [Phase 17 da Sprint 3](../../../support/evidence/testing/phase-17-sprint-03-2026-09-28.md), [PENDs](../pending-decisions.md), [riscos](../risks.md) e [release readiness histórico](../release-readiness.md).
