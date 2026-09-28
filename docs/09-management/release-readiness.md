# Phase 18 — Release Readiness do MVP (2026-09-24)

## Phase 18 Status

**CONCLUÍDA — avaliação documental e de evidências; nenhuma liberação autorizada.** A avaliação usa como snapshot `feat/sprint-01` em `34d6f040cfb36531a7efbb628a4709f8d8d33561`, igual a `origin/feat/sprint-01` na verificação inicial. O Git estava limpo antes desta Phase. Não há versão/tag, artefato ou manifesto de release candidate formal, nem ambiente de destino concretamente identificado. O alvo avaliado é a **produção do MVP com compras reais**, escopo definido em [mvp-scope](../01-product/mvp-scope.md). Este HEAD identifica apenas o código/documentação examinados; não constitui um release candidate nomeado.

**Continuação da Phase 18 em 2026-09-24:** o owner [decidiu](decisions/phase-18-mercado-pago-checkout.md) que o checkout do MVP deve usar Mercado Pago real em vez de `FAKE`. A decisão foi comparada com [código, configuração por presença e testes históricos](../../support/evidence/release/phase-18-mercado-pago-checkout-2026-09-24.md), sem ler/publicar valores sensíveis nem acionar o provedor. O resultado global e os demais gates são preservados, salvo esclarecimentos de evidência abaixo.

As pré-condições foram comprovadas: a [Sprint 1](sprints/sprint-01.md) registra Phase 16 executada e Phase 17 reconciliada, cinco Tasks committed em `DONE`, com commits e evidências individuais. A view [Sprint 1 — Execution](https://github.com/users/Victorgabrielcruz/projects/5/views/11), consultada em 2026-09-24, mostrou exatamente cinco itens `Done`, Issues #147, #148, #111, #114 e #163 fechadas. O commit `34d6f04` persistiu o resultado da Phase 17 no Git e estava em `origin/feat/sprint-01` antes desta avaliação. A conclusão das cinco Tasks não fecha os gates de release.

Classificações por gate: **READY** = requisito do gate demonstrado; **PARTIAL** = implementação ou evidência parcial, insuficiente para liberação; **NOT READY** = requisito obrigatório comprovadamente não atendido ou blocker aberto; **NOT VERIFIED** = evidência indispensável indisponível; **NOT APPLICABLE** = fora do escopo aprovado. Uma ausência de evidência nunca vira READY. O resultado global segue o vocabulário binário solicitado; corresponde ao `NOT READY` do [AGENTS.md](../../AGENTS.md), §67.

## Release Readiness Result

**RELEASE NOT READY.** O MVP decidido ainda contém requisitos não implementados e conflitos materiais, o backend gate integral permanece vermelho, `SEC-WO-001`/`PEND-SEC-001` bloqueiam Refund produtivo, `SEC-IDENT-001` não foi satisfeito para recovery, e faltam evidências obrigatórias de staging, operação, backup/restore, integração e validação legal. Nenhuma limitação bloqueante foi aceita ou dispensada pelo owner.

## Quality Gates

| Gate | Estado | Evidência e limite |
|---|---|---|
| Cinco Tasks committed da Sprint 1 | READY **para o DoD dessas Tasks** | QG-001, QG-002, IDENTITY-HARDENING-001, IDENTITY-HARDENING-004 e SECURITY-VALIDATION-001: `DONE` canônico, Project `Done`, Issues fechadas, commits e evidências na [Sprint 1](sprints/sprint-01.md), §23. Não é aceite do MVP. |
| Requisitos e regras de negócio do MVP | NOT READY | [FR-001–013](../02-requirements/functional-requirements.md) continuam marcados `NOT IMPLEMENTED` ou `CONFLICTING`; [conflitos](conflicts.md) incluem delivery fee, Refund ledger, cancelamento, Return/Exchange e recovery. Os [NFRs](../02-requirements/non-functional-requirements.md) exigem idempotência, segurança, operação e recuperação adicionais. |
| Backend, suíte integral | NOT READY | [Execução histórica da Phase 17](../../support/evidence/testing/phase-17-sprint-01-2026-09-24.md): 150 XML, 576 testes, 1 failure, 0 errors, 0 skipped; `CatalogEndpointSecurityTest.customerCannotCreateProducts` esperou 403 e recebeu 400. O Maven foi interrompido no encerramento do fork, sem exit code 0. Depois da avaliação inicial, houve [correção focal local](../../support/evidence/testing/catalog-403-400-followup-2026-09-24.md), com 9 testes dirigidos verdes e um failure distinto de CSRF em execução mais ampla. A suíte integral não foi reexecutada sobre o código local; o gate segue vermelho/não verificado. |
| QG-001 e QG-002 dirigidos | READY **no escopo dirigido** | QG-001: 34 casos dirigidos na Phase 17; QG-002: 24 modulares mais 4 de publicação, sem failures/errors; ver [evidência Phase 17](../../support/evidence/testing/phase-17-sprint-01-2026-09-24.md). Os grupos se sobrepõem à suíte integral. |
| QG-003 / QG-004 | NOT READY | [QG-003](implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-003-establish-catalog-security-contract.md) segue candidata condicional fora da Sprint, sem contrato 403 × 400 resolvido; [QG-004](implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-004-execute-backend-quality-gate.md) permanece `BLOCKED`. Nenhuma das duas foi executada nesta Phase. |
| Frontend | NOT VERIFIED **no HEAD atual** | 70/70 verde é [evidência histórica](sprints/sprint-01.md), §23; não houve execução atual, build de release ou E2E de staging comprovados. |
| Testes adversariais, concorrência, fault injection e jornadas MVP | NOT READY | A [estratégia de testes](../06-quality/testing-strategy.md) marca testes de Cancellation/Return/Refund e recovery como exigidos e ainda não implementados. Existência de testes de cobrança não valida Refund. |

## Security Gates

| Gate | Estado | Evidência e limite |
|---|---|---|
| `SEC-WO-001` / `PEND-SEC-001` | NOT READY | [Work order](../05-security/security-requirements.md) `OPEN / RELEASE BLOCKER` para fluxos capazes de Refund; [PEND](pending-decisions.md) aberto. Threat model, controles, testes adversariais/concorrentes/falha, reconciliação e risco residual ainda exigidos. A [matriz](../06-quality/security-evidence-matrix.md) especifica 42 critérios, mas não demonstra implementação/teste/validação integral. |
| `SEC-IDENT-001` / password recovery | NOT READY | [Threat model](../05-security/identity-public-endpoint-threat-model.md) concluído como artefato da Task 001; [security requirements](../05-security/security-requirements.md) exigem implementação e evidência antes de produção. `FR-011` não implementado; `PEND-TECH-001–003` permanecem. `IDENT-A12` segue sem Task específica de implementação do procedimento suporte/admin. |
| Revogação após redução de roles | PARTIAL **no gate transversal** | A Task IDENTITY-HARDENING-004 está DONE, testes dirigidos passaram e o owner revisou o comportamento. [RISK-SEC-002](risks.md) continua OPEN; requisições já em andamento não são canceladas e a validação transversal não foi concluída. |
| Demais controles de exposição pública e financeira | NOT VERIFIED / NOT READY conforme controle | [RISK-SEC-003–008](risks.md) e [RISK-FIN-001–006](risks.md) continuam abertos; edge/IP, CORS/CSP efetivos, redaction operacional, permissões admin e webhooks reais carecem de validação apropriada. Falta de evidência de ambiente é NOT VERIFIED; controles exigidos ainda não implementados são NOT READY. Nenhum risco foi aceito. |

## Data and Migration Readiness

| Gate | Estado | Evidência e limite |
|---|---|---|
| Migrations existentes em testes locais | PARTIAL | Existem 41 arquivos SQL de migration; a execução backend da Phase 17 iniciou PostgreSQL via Testcontainers e aplicou migrations. QG-001/QG-002 usam migrations reais. Isso demonstra bootstrap de teste, não aplicação ou rollback em staging/produção. |
| Modelo/migrations necessários para o MVP | NOT READY | [CONF-003–007](conflicts.md) registram incompatibilidades de delivery fee, `PaymentStatus.REFUNDED`, ledger Refund, estoque e Return/Exchange. `FR-007` e demais capacidades permanecem não implementadas. Não se modificou migration nesta Phase. |
| Dados reais, compatibilidade e migração de ambiente | NOT VERIFIED | Não há evidência de estado de banco alvo, ensaio de upgrade/rollback, volume real ou reconciliação após restore. A ausência de evidência não aprova integridade produtiva. |

## Infrastructure and Staging

| Gate | Estado | Evidência e limite |
|---|---|---|
| Arquitetura alvo | PARTIAL | [Production architecture](../07-infrastructure/production-architecture.md) e [ADR-007](../03-architecture/adr/ADR-007-production-readiness-and-financial-recovery.md) descrevem desenho e checklist; desenho aprovado não demonstra recursos provisionados. |
| Staging isolado, deploy, smoke, rollback | NOT READY | `PEND-INFRA-001` aberto; [EPIC-INFRASTRUCTURE-READINESS](implementation/epics/EPIC-INFRASTRUCTURE-READINESS/overview.md) registra provisionamento/validação de staging `BLOCKED`. Não há evidência de ensaio end-to-end, rollout ou rollback. |
| TLS/edge, rede, secrets e configuração | NOT VERIFIED | Checklist de produção da [arquitetura](../07-infrastructure/production-architecture.md) permanece sem validação; as Tasks de edge e secrets/provider estão `BLOCKED`. Não foram inspecionados segredos de produção nem executado deploy. Configuração efetiva e isolamento de contas não estão demonstrados. |

## Observability

**PARTIAL no código e NOT READY na operação.** [Monitoring](../08-operations/monitoring.md) documenta métricas pontuais e um template de alarme DLQ, sem comprovação de exportação, alertas acionáveis, owners, thresholds ou exercício de incidente. `NFR-007`, `PEND-OPS-001`, `RISK-OPS-001` e [EPIC-OPERATIONS-READINESS](implementation/epics/EPIC-OPERATIONS-READINESS/overview.md) deixam o gate produtivo aberto. Logs/headers sensíveis na cadeia implantada também permanecem NOT VERIFIED.

## Backup and Recovery

**NOT READY.** [Backup/restore](../08-operations/backup-restore.md) está desenhado, sem provisionamento/restore validado. `PEND-OPS-002` mantém tecnologia final, retenção, RPO e RTO pendentes; [CONF-012](conflicts.md) proíbe tratar números do desenho como compromisso. Falta restore drill com pausa dos workers e reconciliação financeira antes da retomada (`RISK-DATA-001`), além de evidência de rollback/recovery do ambiente.

## Mercado Pago / External Integrations

| Gate | Estado | Evidência e limite |
|---|---|---|
| Checkout Mercado Pago | NOT READY | [Decisão do owner](decisions/phase-18-mercado-pago-checkout.md): o MVP deve usar a integração real, não `FAKE`. [Evidência focal](../../support/evidence/release/phase-18-mercado-pago-checkout-2026-09-24.md): clientes/worker/webhook e UI têm implementação parcial, mas o resolvedor exige configuração completa e um bean `MercadoPagoCheckoutAvailability` que não está implementado; por isso o runtime atual seleciona `FAKE`. O `.env` local ignorado pelo Git e o processo inspecionado não demonstram configuração efetiva completa; validade e ambiente das credenciais não foram verificados. Não há smoke E2E em sandbox/staging. |
| Refund, webhooks e reconciliação do provedor | NOT READY | [EPIC-REFUND](implementation/epics/EPIC-REFUND/overview.md) ainda depende de `PEND-TECH-004–006` e `SEC-WO-001`. Contrato de refund, autenticidade e eventos reais, resultados ambíguos, idempotência e reconciliação não estão validados. |
| E-mail de recuperação, mensageria e demais providers | NOT VERIFIED / NOT READY | `PEND-TECH-003/010` e `PEND-INFRA-001` abertos; configuração, credenciais, webhooks, DLQ e delivery em ambiente alvo não comprovados. Recovery por e-mail ainda não implementado. |
| Automação de frete e cancelamento parcial | NOT APPLICABLE | Excluídos expressamente do [escopo MVP](../01-product/mvp-scope.md); esta classificação não dispensa aceite de delivery nem requisitos legais aplicáveis. |

## Legal and Operational Readiness

**NOT READY para compras reais.** `PEND-LEGAL-001/002` são release gates; `PEND-DATA-001` exige validação jurídica/fiscal/contábil de retenção. `RISK-LEGAL-001` segue aberto. O [runbook](../08-operations/runbook.md) é mínimo e desenhado, sem operação, contatos, alertas e exercícios comprovados. A [ADR-007](../03-architecture/adr/ADR-007-production-readiness-and-financial-recovery.md) exige validação jurídica anterior à compra real. Não houve aceite de risco jurídico.

## Open PENDs

Permanecem **17** na [fonte canônica](pending-decisions.md): `PEND-TECH-001–010`, `PEND-OPS-001/002`, `PEND-DATA-001`, `PEND-LEGAL-001/002`, `PEND-INFRA-001`, `PEND-SEC-001`. A aplicação ao release varia: Identity (`TECH-001–003`), Refund/provider/confiabilidade (`TECH-004–010`, `SEC-001`), operação/backup (`OPS-001/002`), dados e legal (`DATA-001`, `LEGAL-001/002`), staging (`INFRA-001`). Esta Phase não resolveu nenhum PEND por inferência.

## Open Risks

Permanecem **18** no [registro canônico](risks.md): `RISK-FIN-001–006` (todos `OPEN / RELEASE BLOCKER` de Refund), `RISK-SEC-001–008` (incluindo recovery e o residual da revogação), `RISK-OPS-001`, `RISK-DATA-001`, `RISK-ARCH-001`, `RISK-LEGAL-001`. A severidade e o alcance exatos seguem as linhas canônicas; riscos de deployment ainda sem validação não são automaticamente vulnerabilidades confirmadas. Nenhum risco foi fechado ou aceito.

## Release Blockers

1. Requisitos MVP não implementados/conflitantes, inclusive Cancellation, Return, Refund, recovery e aceite de delivery; ver [FRs](../02-requirements/functional-requirements.md) e [conflitos](conflicts.md).
2. Backend gate integral historicamente vermelho (Catalog 403 × 400), com correção focal local ainda sem suíte integral verde e um failure distinto de CSRF; QG-004 bloqueada.
3. `SEC-WO-001`/`PEND-SEC-001` e `RISK-FIN-001–006` para fluxos capazes de Refund; `SEC-IDENT-001` para password recovery.
   `IDENT-A12` permanece sem Task específica de implementação do procedimento suporte/admin exigido para esse gate; o DONE da Task documental não o fecha.
4. Staging isolado e integrações reais não validados; Mercado Pago checkout real é **DECIDED como alvo / NOT READY como implementação e gate**. `FAKE` não satisfaz o checkout do MVP para release.
5. Observabilidade/alertas, backup/restore/RPO/RTO e reconciliação pós-restore sem validação operacional.
6. `PEND-LEGAL-001/002` e `PEND-DATA-001` sem validação para compras reais.
7. Release candidate formal e respectiva evidência versionada de build, migração, smoke e rollback ausentes.

## Non-Blocking Remaining Work

- `TASK-QUALITY-GATE-003` permanece **candidata condicional**, fora da Sprint 1. O próximo planejamento pode avaliar a evidência normativa 403 × 400 ou solicitar decisão do owner; esta Phase não a executou.
- `RISK-SEC-002` permanece aberto após mitigação revisada, sem novo release gate formal específico; exige avaliação residual e validação transversal. Ele não autoriza ignorar os outros gates de segurança.
- Graphify foi atualizado na Phase 17; a análise SQL do grafo continua limitada por `TD-003` (41 SQL sem `tree_sitter_sql`). Migrations foram verificadas por fonte e testes locais, não pelo grafo SQL. Nenhum código mudou nesta Phase, portanto não houve `graphify update .` adicional.

## Required Actions Before Release

1. Definir release candidate, ambiente e inventário de Epics/Tasks/requisitos, migrations, configuração, riscos, limitações, evidências e rollback conforme §63 do [AGENTS.md](../../AGENTS.md).
2. Em trabalho futuro autorizado, satisfazer os requisitos MVP e conflitos materiais, resolver a precedência 403 × 400 e obter gates backend/frontend e testes de jornada, segurança e falha realmente verdes.
3. Completar e validar `SEC-WO-001` e `SEC-IDENT-001` com controles, testes adversariais autorizados, resultados e risco residual; manter `PEND-SEC-001` até evidência objetiva.
4. Implementar e validar em ciclo próprio a ativação segura do checkout Mercado Pago real, conforme [decisão do owner](decisions/phase-18-mercado-pago-checkout.md) e [gate do runbook](../08-operations/payment-rollout.md). `TASK-INFRASTRUCTURE-READINESS-004/005` cobrem configuração e staging; a ativação integral requer Task formal ainda não especificada. Manter separadas as decisões/validações de Refund, webhooks, secrets, observabilidade, backup/restore, RPO/RTO, privacidade e questões legais.
5. Provisionar e exercitar staging isolado, migrations, integrações, deploy/rollback, monitoramento, incidentes e restore/reconciliação; registrar versão, ambiente, comandos, resultados e limites.
6. Reavaliar formalmente cada gate contra o release candidate concreto. Somente um novo resultado sustentado por evidências pode alterar `RELEASE NOT READY`.

## Evidence

Fontes de resultado: [Sprint 1, §23](sprints/sprint-01.md), [testes Phase 17](../../support/evidence/testing/phase-17-sprint-01-2026-09-24.md), [QG-001](../../support/evidence/testing/task-quality-gate-001-2026-09-22.md), [QG-002](../../support/evidence/testing/task-quality-gate-002-2026-09-22.md), [Identity threat model](../../support/evidence/security/task-identity-hardening-001-2026-09-22.md), [Identity role revocation](../../support/evidence/security/task-identity-hardening-004-2026-09-23.md), [Security matrix](../../support/evidence/security/task-security-validation-001-2026-09-24.md). Fontes de gates: [AGENTS.md §§62–68](../../AGENTS.md), [MVP](../01-product/mvp-scope.md), [security requirements](../05-security/security-requirements.md), [ADR-007](../03-architecture/adr/ADR-007-production-readiness-and-financial-recovery.md), [pending decisions](pending-decisions.md), [risks](risks.md), [task index](implementation/task-index.md), [production architecture](../07-infrastructure/production-architecture.md), [monitoring](../08-operations/monitoring.md), [backup/restore](../08-operations/backup-restore.md), [payment rollout](../08-operations/payment-rollout.md). O grafo `graphify-out/graph.json` foi consultado primeiro e usado para navegação; achados de precisão foram verificados nas fontes canônicas.

A continuação sobre Mercado Pago usa também o [registro de decisão](decisions/phase-18-mercado-pago-checkout.md) e a [evidência focal sem secrets](../../support/evidence/release/phase-18-mercado-pago-checkout-2026-09-24.md). O GitHub Project foi relido: cinco itens da Sprint 1 seguem `Done`. Nenhum teste do provedor, pagamento real ou deploy foi executado nesta continuação.

Esta Phase usou a execução de testes **histórica da Phase 17** e não reexecutou Maven/Vitest, pois falhas e blockers ainda registrados bastam para um resultado negativo. Nenhuma prova histórica foi promovida a aprovação atual de produção. Não se fez deploy, transação real, teste adversarial externo ou inspeção de secrets.

## GitHub / Documentation Reconciliation

Project/Issues/Sprint Plan/Tasks canônicas concordam em 5/5 committed DONE. O Project não possui evidência de transição adicional permitida por esta avaliação; nenhuma Issue ou campo remoto foi alterado. `TASK-QUALITY-GATE-003` continua fora da Sprint e `TASK-QUALITY-GATE-004` bloqueada. Este documento é a fonte canônica da decisão de release conforme §68 do AGENTS.md; a [matriz de segurança](../06-quality/security-evidence-matrix.md) foi corrigida apenas para refletir a revisão já confirmada da mitigação `RISK-SEC-002`, sem mudar o risco OPEN. O Sprint Plan permanece histórico.

## Git Status

Antes da Phase 18: working tree limpo, HEAD local igual ao remote-tracking `origin/feat/sprint-01` em `34d6f04`. A correção focal de Catalog ocorreu **depois** da avaliação inicial e deixou código/testes, documentação, evidência e Graphify locais não commitados. Esta continuação Mercado Pago modifica apenas documentação e evidência, preservando esse trabalho. Ao final, validar `git status`, `git diff --check` e `git diff --stat`; não houve commit ou push.

## Recommended Lifecycle Next Step

**Reentrar no nível apropriado do lifecycle de implementação (§75 do AGENTS.md)** para decisões pendentes, Tasks e planejamento futuro autorizado que removam os blockers, seguidos de execução, review e nova avaliação de release sobre um candidato concreto. Não há Phase 19 definida nem autorização de produção. Esta recomendação não inicia Sprint 2, QG-003, deploy ou nova Phase.

## Atualização posterior à Phase 18 — Catalog (2026-09-24)

Por solicitação posterior do owner, o failure Catalog 403 × 400 recebeu uma [correção focal local](../../support/evidence/testing/catalog-403-400-followup-2026-09-24.md): `initialQuantity` omitido passa a valer zero e a filter chain exige `PRODUCT_CREATE` antes de ler o corpo de `POST /api/v1/admin/products`. **9 testes dirigidos passaram**, inclusive o caso que falhava na Phase 17, e `graphify update .` foi executado após o código. Esta atualização não altera o snapshot da Phase 18 acima. Uma execução mais ampla encontrou um failure separado no teste de cookie CSRF; a suíte backend integral ainda não foi reexecutada e o gate de release permanece vermelho/não verificado. `TASK-QUALITY-GATE-003/004` não foram marcadas DONE, a Sprint 1 não recebeu Task retroativa e o resultado global permanece **RELEASE NOT READY**.

## Referência posterior — reentrada focal das Phases 12–13 (2026-09-25)

O [roadmap de Epics](implementation/epic-roadmap.md) e o [task-index](implementation/task-index.md) formalizam os gaps encontrados acima, inclusive checkout Mercado Pago, CSRF e `IDENT-A12`. O snapshot de 17 PENDs desta avaliação é histórico; o registro canônico atual inclui também `PEND-SEC-002`, identificado na reentrada para a decisão de suporte/admin do recovery. A reentrada das Phases 12–13 não executou nem atribuiu Tasks a Sprint; sua reconciliação focal da Phase 14 publicou apenas o delta no [GitHub Project](https://github.com/users/Victorgabrielcruz/projects/5). Esta referência não modifica o resultado da Phase 18: **RELEASE NOT READY**.

## Referência posterior — Phase 16, QG-003 (2026-09-25)

O [Sprint Plan 02](sprints/sprint-02.md) publicou QG-003, QG-005 e PAYMENT-CHECKOUT-001. QG-003 foi executada e tem [evidência própria](../../support/evidence/testing/task-quality-gate-003-2026-09-25.md): contrato Catalog 403 × 400 validado por 24 testes dirigidos/adjacentes verdes. A execução completa de `IdentitySecurityConfigurationTest` ainda falha apenas no teste do cookie CSRF (15/16), em escopo QG-005. `TASK-QUALITY-GATE-004` continua BLOCKED e a suíte backend integral não foi reexecutada. Este registro posterior não altera o resultado histórico da Phase 18: **RELEASE NOT READY**.

## Referência posterior — Phase 16, QG-005 (2026-09-27)

QG-005 foi concluída com [evidência focal](../../support/evidence/testing/task-quality-gate-005-2026-09-27.md). A ausência de `Set-Cookie` foi atribuída à fixture MockMvc que substituía o repositório CSRF compartilhado; a classe de segurança passou a usar cookie/header reais, com 17/17 testes dirigidos e 33/33 adjacentes verdes, inclusive o contrato Catalog da QG-003. QG-004 tem os predecessores HARD concluídos e passa a READY, fora da Sprint 2. A suíte backend integral continua **não executada**; nenhuma conclusão de quality gate global ou release foi inferida. O resultado histórico da Phase 18 permanece **RELEASE NOT READY**.

## Referência posterior — Phase 16, PAYMENT-CHECKOUT-001 (2026-09-27)

A seleção local de `MERCADO_PAGO` para novos Payments de Order foi implementada com ativação explícita e fail closed, conforme a [evidência da Task](../../support/evidence/testing/task-payment-checkout-001-2026-09-27.md). Testes locais com doubles e PostgreSQL efêmero validaram seleção, persistência e recuperação após desligamento. `PAYMENT-CHECKOUT-002` permanece BLOCKED por infraestrutura/staging; `003` e os gates transversais permanecem abertos. Nenhuma cobrança, chamada ao provider ou validação de staging foi executada. O resultado da Phase 18 permanece **RELEASE NOT READY**.
