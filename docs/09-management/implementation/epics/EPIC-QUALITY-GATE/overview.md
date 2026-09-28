# EPIC-QUALITY-GATE — Backend Test Health and Release Evidence

## Epic ID

`EPIC-QUALITY-GATE`

## Title

Backend Test Health and Release Evidence

## Status

`COMPLETED — BACKEND QUALITY FOUNDATION`

## Priority

`CRITICAL`

## Task Breakdown Readiness

`TASK BREAKDOWN COMPLETE`

## Objective

Restabelecer uma suíte backend confiável e uma cadeia de evidência de execução capaz de sustentar desenvolvimento, CI, staging e futuros gates de release, sem reinterpretar comportamento funcional para tornar testes verdes.

## Why This Epic Exists

A execução da Phase 10 terminou com 553 testes: 514 passed, 1 failed e 38 errors. A Phase 11 agrupou os errors em duas causas de bootstrap/configuração e manteve a divergência `403` esperado versus `400` observado como causa `UNVERIFIED`. NFR-013 e o quality gate estão abertos.

## Current State

As cinco Tasks deste Epic estão DONE. Os 33 errors de slices JPA e cinco errors de contextos modulares são históricos e foram tratados em QG-001/002. O contrato Catalog foi formalizado em QG-003 e a regressão de cookie CSRF foi corrigida na fixture de teste em QG-005. Na Sprint 3 / Phase 16, [QG-004](../../../../../support/evidence/testing/task-quality-gate-004-2026-09-28.md) executou a suíte backend integral no SHA `bc2f660`: 595 testes, 0 failures/errors/skips. A [Phase 17 da Sprint 3](../../../../../support/evidence/testing/phase-17-sprint-03-2026-09-28.md) reconciliou esse resultado. Nesta reentrada da Phase 15, o critério de conclusão abaixo foi conferido contra as cinco Tasks e a evidência; CI, staging, testes futuros de capacidades e release são explicitamente fora do escopo deste Epic e permanecem gates próprios. O frontend green permanece evidência histórica no escopo então executado; gate local não valida release.

## Target State

A infraestrutura de testes representa corretamente os contexts que pretende validar; a divergência Catalog é resolvida com base no contrato autorizado; suítes obrigatórias executam de forma reproduzível; resultados preservam comando, versão, ambiente, failures, skips e limitações.

## In Scope

- bootstrap e isolamento coerentes de testes JPA/Flyway e Spring Modulith;
- investigação baseada em evidência do contrato `403 × 400`;
- execução/reprodutibilidade de suites backend e preservação de evidências;
- qualidade do feedback usado pelos demais Epics e pelos gates de release.

## Out of Scope

- alterar regra de negócio para satisfazer expectativa de teste;
- testes detalhados das capacidades futuras, que pertencem aos respectivos Epics e ao Security Validation;
- CI/CD, staging ou provisionamento de produção;
- criação das Tasks desta capacidade nesta fase.

## Requirements

- NFR-005 — autorização e minimização, pela divergência Catalog;
- NFR-013 — testes e evidências rastreáveis.

## Business Rules

Nenhuma BR cria diretamente este Epic. Os testes futuros devem preservar todas as BRs relacionadas às capacidades que validarem.

## Use Cases

Transversal a UC-001–UC-010 como evidence foundation; não implementa um UC de negócio.

## ADRs

- ADR-007 — gates e evidência para production readiness.

## Security Requirements

- SEC-WO-001 e SEC-IDENT-001 dependem de execução confiável, mas seus testes adversariais não são substituídos por este Epic.

## Pending Decisions

Nenhum PEND canônico bloqueia as Tasks concluídas deste Epic. O contrato `401/403/400` do Catalog foi formalizado em QG-003; não permanece `UNVERIFIED` nesse escopo.

## Conflicts

- CONF-011 é afetado pelos cinco contexts modulares, mas sua resolução arquitetural pertence a EPIC-MESSAGING-RELIABILITY.

## Risks

- RISK-SEC-007 — cobertura de autorização administrativa;
- riscos de falso sinal de qualidade quando testes focais verdes são confundidos com o gate backend integral ou não cobrem invariantes futuras.

## Technical Debt

- TD-002 deve ser considerado quando testes de contrato de erro forem definidos, sem transformar este Epic em redesign da API;
- TD-003 não é resolvido aqui e exige inspeção SQL direta.

## Dependencies

- nenhuma HARD DEPENDENCY para iniciar decomposição;
- Docker/Testcontainers e o estado real das migrations são ENVIRONMENT DEPENDENCIES;
- os capability Epics fornecem os testes funcionais futuros; este Epic fornece a foundation comum.

## Dependents

Todos os Epics dependem desta capacidade como `SOFT IMPLEMENTATION DEPENDENCY` e `HARD RELEASE DEPENDENCY` para feedback e evidência confiáveis.

## Release Impact

- Development: melhora feedback e evita falsos failures/errors;
- Staging: necessário para um gate CI verde;
- Production: necessário, mas não suficiente;
- Security: suporta evidência, não fecha work orders;
- Financial Flow e Identity Exposure: dependency de validação.

## Validation Expectations

Execução reproduzível das suites afetadas e da suíte obrigatória; zero failure/error não explicado; evidência preservada com escopo e ambiente; confirmação de que a solução não ocultou testes nem alterou contratos sem decisão.

Na reentrada focal de 2026-09-25, a correção Catalog posterior à Phase 18 foi persistida e teve 9 testes dirigidos verdes; QG-003 ainda requeria aceite formal naquele snapshot. A execução mais ampla identificou failure distinto de cookie CSRF, posteriormente tratado por QG-005. Após a Sprint 2, QG-003/005 ficaram DONE e QG-004 foi committed na Sprint 3. Sua execução integral na Phase 16 passou, com evidência preservada, e a Phase 17 da Sprint 3 reconciliou a Sprint no escopo committed.

## Tasks

| Task | Title | Status | Main dependencies | Main blocker |
| --- | --- | --- | --- | --- |
| [TASK-QUALITY-GATE-001](tasks/TASK-QUALITY-GATE-001-align-payment-slice-bootstrap.md) | Alinhar bootstrap de Payment nos JPA test slices | DONE | ENVIRONMENT: Docker/Testcontainers. | Nenhum blocker decisório; a solução não pode ocultar mappings. |
| [TASK-QUALITY-GATE-002](tasks/TASK-QUALITY-GATE-002-align-modulith-event-registry-bootstrap.md) | Alinhar event registry nos contextos modulares | DONE | SOFT: TASK-MESSAGING-RELIABILITY-001 para boundary futura. | Nenhum blocker para reparar o bootstrap atual. |
| [TASK-QUALITY-GATE-003](tasks/TASK-QUALITY-GATE-003-establish-catalog-security-contract.md) | Estabelecer e alinhar o contrato Catalog 403 versus 400 | DONE | Sprint 2 / Phase 16: contrato e correção focal revisados; 24 testes dirigidos/adjacentes verdes com prova da filter chain real. | Gate integral posterior de QG-004 verde na Sprint 3. |
| [TASK-QUALITY-GATE-004](tasks/TASK-QUALITY-GATE-004-execute-backend-quality-gate.md) | Executar e preservar o gate backend completo | DONE | HARD: TASK-QUALITY-GATE-001/002/003/005, todos DONE. | [Gate integral](../../../../../support/evidence/testing/task-quality-gate-004-2026-09-28.md) verde no SHA `bc2f660`; release continua não validado. |
| [TASK-QUALITY-GATE-005](tasks/TASK-QUALITY-GATE-005-triage-csrf-cookie-regression.md) | Investigar e resolver failure do cookie CSRF | DONE | Sprint 2 / Phase 16: causa na fixture MockMvc, fluxo real de cookie/header e 33 testes dirigidos/adjacentes verdes. | [Evidência focal](../../../../../support/evidence/testing/task-quality-gate-005-2026-09-27.md); gate integral posterior de QG-004 verde na Sprint 3. |

## Completion Outcome

O backend possui um gate executável e confiável, e qualquer resultado não aprovado remanescente está ligado a um defeito ou blocker explícito, não a bootstrap ambíguo. Este outcome foi satisfeito pela execução integral, rastreabilidade e classificação da QG-004; o Epic pode ser concluído sem inferir prontidão de CI, staging, segurança ou release.
