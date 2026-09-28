# Sprint 03 — Baseline integral de qualidade backend

## Status

`COMPLETED — PHASE 17 RECONCILED`. A [view Sprint 3 — Execution](https://github.com/users/Victorgabrielcruz/projects/5/views/13) contém somente a Task committed abaixo, em `Done`. O gate integral passou na Phase 16 e foi revisado na [Phase 17](../../../support/evidence/testing/phase-17-sprint-03-2026-09-28.md). O resultado não altera `RELEASE NOT READY`. Não há data, duração, assignee, estimativa ou velocity decidida.

## Goal

Estabelecer uma baseline backend integral, reproduzível e classificável sobre o código posterior às Sprints 1 e 2, para que trabalho funcional, segurança e futuros gates de release usem evidência confiável em vez dos resultados históricos ou dos testes focais da Phase 17.

## Scope e Task committed

| Ordem | Task / Issue | Resultado verificável esperado |
| --- | --- | --- |
| 1 | [TASK-QUALITY-GATE-004](../implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-004-execute-backend-quality-gate.md) / [#150](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/150) | Executar a suíte Maven backend integral, preservar Surefire, ambiente e SHA, classificar cada failure/error/skip e reconciliar as matrizes de qualidade. |

A especificação local é a fonte canônica de escopo, Acceptance Criteria, Definition of Done e evidência. QG-004 foi concluída na Phase 16, sem falhas novas de teste. Esta Sprint não converte testes locais em validação de produção.

## Candidate analysis e adiamentos

| Task atualmente READY | HARD, SOFT, blocker e esforço qualitativo | Decisão |
| --- | --- | --- |
| `TASK-QUALITY-GATE-004` | HARD QG-001/002/003/005, todos DONE e persistidos. Docker/Testcontainers é dependência de ambiente da execução; nenhum PEND impede o escopo local. Requer suíte Maven completa, coleta Surefire, SHA/ambiente, classificação sem resultados ocultos e atualização das matrizes. Não exige migration ou mudança funcional. O resultado pode revelar novos failures que serão registrados separadamente. É gate transversal depois das duas Sprints, sustenta NFR-013/ADR-007 e desbloqueia evidência de segurança/staging, sem fechar esses gates. | **Committed**, isolada para preservar um objetivo pequeno e verificável. |
| `TASK-ORDER-ALIGNMENT-001` | Nenhum HARD ou PEND técnico aberto. SOFT: evento Payment aprovado e quality gate. CRITICAL para `CONF-001`, fulfillment e pós-venda; desbloqueia ORDER-ALIGNMENT-002 e a cadeia de Cancellation/Return. Exige modelo, migration aditiva, estratégia de dados/rollback, transições, auditabilidade e testes PostgreSQL. A inspeção SQL direta é necessária por `TD-003`. Escopo amplo e independente, porém seu teste integrado se beneficiará da baseline QG-004. | **Adiada, permanece READY/CRITICAL** para próximo planejamento; não depende HARD de QG-004. |
| `TASK-ORDER-ALIGNMENT-003` | Nenhum HARD; ORDER-ALIGNMENT-001 é SOFT, não bloqueio. CRITICAL para `CONF-003`, autoridade financeira e caminho do MVP. PEND-LEGAL-001/002 são gates de release, não impedem engenharia local. Exige estratégia de migração/legado, cálculo, Payment, API, frontend e regressão contra tampering; risco financeiro e compatibilidade tornam o escopo transversal. Beneficia-se da baseline QG-004 e de coordenação futura com Order 001. | **Adiada, permanece READY/CRITICAL**; não rebaixar nem tratar como satisfeita pela seleção do provider. |

O único compromisso evita misturar uma execução diagnóstica integral com mudanças simultâneas de schema e valor financeiro. As Sprints anteriores demonstram conclusão de Tasks focalizadas, mas não fornecem capacidade quantitativa; não foi inferida velocity ou tamanho temporal da Sprint. ORDER-ALIGNMENT-001/003 continuam prioritárias para reavaliação após o resultado, inclusive se a suíte revelar interação com seus contratos.

## Dependencies

- **HARD da committed:** `TASK-QUALITY-GATE-001/002/003/005` estão DONE no Git, nas especificações e no Project. Nenhum predecessor HARD aberto ou blocker incompatível foi identificado.
- **SOFT:** QG-004 fornece feedback para ORDER-ALIGNMENT-001/003 e demais Epics. Não foi criada dependência HARD nova para essas Tasks.
- **Environment:** Maven/JDK e Docker/Testcontainers para a suíte local; registrar ambiente real e qualquer impossibilidade. A Phase 17 da Sprint 2 executou 32 testes focais com PostgreSQL efêmero, mas não substitui a suíte integral.
- **Desbloqueio condicionado ao resultado:** evidência backend para `INFRASTRUCTURE-READINESS-005` e `SECURITY-VALIDATION-002/004/007` e demais gates que referenciam QG-004. Uma execução com falhas classificadas não aprova automaticamente esses dependentes nem o release.
- **Checkout posterior:** `PAYMENT-CHECKOUT-002` continua `BLOCKED`: PAYMENT-CHECKOUT-001 DONE não concluiu `INFRASTRUCTURE-READINESS-004/005`, `PEND-INFRA-001` nem staging/conta sandbox/webhook autorizados. `PAYMENT-CHECKOUT-003` continua bloqueada por 002.

## Pending Decisions e riscos

Nenhum PEND aberto impede iniciar QG-004 em ambiente local. Se a execução revelar necessidade de decisão sobre contrato ou cobertura, registrar PEND/conflito e interromper apenas a parte dependente, sem reinterpretar requisitos. `PEND-SEC-001`, `PEND-SEC-002`, `PEND-INFRA-001`, `PEND-OPS-001/002`, `PEND-LEGAL-001/002`, `PEND-DATA-001` e os PENDs técnicos permanecem em seus escopos. `RISK-SEC-007`, `RISK-OPS-001`, `RISK-ARCH-001` e os riscos financeiros/de dados continuam abertos. O gate pode revelar outros problemas; não se presume seu resultado.

## Security considerations

Executar testes de segurança sem relaxar autorização, CSRF ou validação; não ocultar failures/skips. Proteger logs e evidência de secrets, cookies e dados pessoais. O gate prova somente o ambiente e SHA executados; `SEC-WO-001` e `SEC-IDENT-001` exigem controles e validações próprios.

## Validation strategy e evidência esperada

Na Phase 16, executar o comando Maven backend completo definido pela Task, sem filtros de classes, preservar relatório Surefire e registrar JDK, Maven, Docker/PostgreSQL, SHA, comando, contagens de passed/failures/errors/skips e exit code. Classificar resultados sem omissões; rerun de estabilidade apenas se necessário, com resultados separados. Atualizar matrizes/documentação de qualidade e Graphify se houver código. Evidência focal das Sprints 1/2 e os 32 testes da Phase 17 da Sprint 2 são históricos e insuficientes para o aceite desta Task. **Nenhum teste foi executado nesta Phase 15.**

## Definition of Done da Sprint

QG-004 satisfaz individualmente seus Acceptance Criteria e DoD, com execução integral, evidência versionável, todos os resultados classificados, limitações/skips explícitos, documentação/rastreabilidade e revisão na Phase 17. Nenhuma falha nova de teste foi encontrada. A Sprint foi classificada `COMPLETED` após review; isso não autoriza release nem nova Phase 18 automaticamente.

## Results, carry-over e discovered work

Phase 16 concluiu a única Task committed: [QG-004](../../../support/evidence/testing/task-quality-gate-004-2026-09-28.md), `mvn test` no SHA `bc2f660`, 595 testes, 0 failures, 0 errors, 0 skipped, `BUILD SUCCESS`. A primeira tentativa não iniciou testes por restrição de rede do sandbox; a repetição integral com acesso a Maven Central e Docker passou. Avisos de encerramento de conexões Testcontainers/fork Surefire e os limites de release estão classificados na evidência. Nenhuma Task foi adicionada retroativamente; nenhum carry-over funcional foi criado pelo gate.

## Phase 17 — Sprint Review & Reconciliation

A [review canônica](../../../support/evidence/testing/phase-17-sprint-03-2026-09-28.md) cruzou Git, Project, Task, evidência, 153 XML Surefire locais e versionados, documentação e Graphify. O SHA testado `bc2f660` é ancestral do HEAD reconciliado `70b4178`; entre eles não há alteração de backend, POM ou testes. Resultado: **1 committed, 1 COMPLETED/DONE, 0 PARTIAL/BLOCKED**, sem failed validation. Sprints 1/2 e seus Project views seguem intactos.

QG-004 removeu apenas sua parcela das dependências de infraestrutura, staging, segurança e mensageria; nenhuma Task adicional ficou Ready por sua conclusão isolada. `ORDER-ALIGNMENT-001/003` já estavam Ready e continuam sem Sprint atribuída. As 16 Tasks `READY WITH OPEN DEPENDENCIES` e as 52 `BLOCKED` mantêm seus demais predecessores e PENDs. `INFRASTRUCTURE-READINESS-004/005`, `PAYMENT-CHECKOUT-002/003`, controles de segurança, operação, backup/restore, Refund e gates legais seguem abertos. Nenhum bug, débito, risco ou PEND novo foi confirmado nesta revisão; o aviso de shutdown do Surefire permanece uma limitação observada. O resultado histórico da Phase 18 continua `RELEASE NOT READY`.

## Scope control

Somente QG-004/#150 recebeu `Sprint 3`. ORDER-ALIGNMENT-001/#136 e 003/#138 permanecem READY sem Sprint 3; QG-004 não foi executada no planejamento e foi executada somente na Phase 16. Sprint 1 e Sprint 2, suas Issues, evidências e views históricas permanecem intactas. Não há staging, checkout E2E, Refund, deploy, cobrança real ou release candidate nesta Sprint.

## Fontes

[Task index](../implementation/task-index.md), [Epic Quality Gate](../implementation/epics/EPIC-QUALITY-GATE/overview.md), [Epic Order Alignment](../implementation/epics/EPIC-ORDER-ALIGNMENT/overview.md), [Sprint 2 e Phase 17](sprint-02.md), [evidência Phase 17](../../../support/evidence/testing/phase-17-sprint-02-2026-09-27.md), [PENDs](../pending-decisions.md), [riscos](../risks.md), [release readiness histórico](../release-readiness.md).
