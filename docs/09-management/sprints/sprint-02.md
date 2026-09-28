# Sprint 02 — Contratos do quality gate e seleção controlada de checkout

## Status

`COMPLETED — PHASE 17 RECONCILED`. O [GitHub Project](https://github.com/users/Victorgabrielcruz/projects/5) projeta somente as três Tasks committed na [view Sprint 2 — Execution](https://github.com/users/Victorgabrielcruz/projects/5/views/12). QG-003, QG-005 e PAYMENT-CHECKOUT-001 estão Done; o resultado da revisão está na seção Phase 17 abaixo. Nenhuma data, duração, assignee, estimativa ou velocity foi decidida.

## Goal

Formalizar o contrato de autorização Catalog e resolver a regressão de cookie CSRF com evidência dirigida, enquanto se habilita de forma controlada a seleção de Mercado Pago para **novos** Payments de Order em implantação autorizada. O resultado deve abrir o caminho para `TASK-QUALITY-GATE-004` e para a validação futura do checkout real do MVP, sem declarar o backend gate integral verde ou o release pronto.

## Scope e Tasks committed

Somente as três Tasks abaixo estão comprometidas. As especificações locais vinculadas são a fonte canônica de escopo, aceite e Definition of Done; `READY` continua sendo o status de planejamento até a Phase 16.

| Ordem técnica | Task / Issue | Resultado verificável nesta Sprint |
| --- | --- | --- |
| 1A | [TASK-QUALITY-GATE-003](../implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-003-establish-catalog-security-contract.md) / [#149](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/149) | Revisão formal do contrato Catalog 403 × 400, da correção focal e da regressão dirigida; sem promover os nove testes históricos automaticamente a aceite da Task. |
| 1B | [TASK-QUALITY-GATE-005](../implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-005-triage-csrf-cookie-regression.md) / [#180](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/180) | Causa da ausência de `Set-Cookie` demonstrada e correção mínima validada, mantendo a proteção CSRF. |
| 2 | [TASK-PAYMENT-CHECKOUT-001](../implementation/epics/EPIC-PAYMENT-CHECKOUT/tasks/TASK-PAYMENT-CHECKOUT-001-enable-real-order-provider.md) / [#177](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/177) | Seleção segura e reversível de `MERCADO_PAGO` para novos Payments de Order, provada somente com configuração não sensível e testes locais simulados. |

`1A` e `1B` são independentes e podem avançar separadamente. A ordem `2` é uma preferência de integração e revisão: a Task de Payment não tem dependência HARD de `1A` ou `1B`, mas seus testes precisam de feedback confiável e os dois problemas do gate devem ser conhecidos antes de interpretar falhas transversais. Não criar aresta HARD artificial. O resultado atual da ordem 1A está em [evidência própria](../../../support/evidence/testing/task-quality-gate-003-2026-09-25.md); o compromisso de Sprint permanece de três Tasks.

## Candidate analysis e adiamentos

| Candidata READY | Análise de readiness, dependências, blocker, risco e capacidade de evidência | Decisão |
| --- | --- | --- |
| `TASK-QUALITY-GATE-003` | Sem HARD ou PEND normativo conhecido. A arquitetura de segurança estabelece 403 para CUSTOMER sem `PRODUCT_CREATE`; a correção focal persistida obteve 9 testes dirigidos verdes. Falta revisão formal do contrato, ausência de escrita, compatibilidade entre código/teste/docs e evidência da Task. Escopo focal e verificável; remove predecessor HARD de QG-004. | **Committed**. |
| `TASK-QUALITY-GATE-005` | Sem HARD ou PEND atual. O failure de `GET /api/v1/auth/csrf` foi reproduzido, mas a causa ainda não foi classificada; há risco de escopo crescer. A Task exige prova de emissão para navegador legítimo e negação de mutação sem token. Não remover CSRF, trocar apenas assert ou ocultar falha. Remove outro predecessor HARD de QG-004 se concluída. | **Committed**, com change control se surgir conflito normativo. |
| `TASK-PAYMENT-CHECKOUT-001` | Sem predecessor HARD. A interface de disponibilidade e os componentes do provider existem, mas o runtime seleciona `FAKE`. Há aceite local reproduzível com configuração controlada, simulação e teste de reversão que preserva webhook/worker/consulta/reconciliação anteriores. `PEND-INFRA-001` bloqueia staging, não este escopo; `PEND-TECH-005` pertence a Refund. Risco de ativação involuntária e divergência entre instâncias requer fail closed. Desbloqueia a cadeia 002/003, sem satisfazer seus gates. | **Committed** após a frente focal de segurança/qualidade para integração, sem cobrança externa. |
| `TASK-ORDER-ALIGNMENT-001` | Sem HARD/PEND técnico conhecido e prioridade CRITICAL. Exige modelo persistente, migration aditiva, compatibilidade/backfill, transições, auditoria, testes PostgreSQL e inspeção direta do SQL por `TD-003`. Desbloqueia fulfillment e pós-venda, mas é uma frente de dados ampla enquanto o gate backend ainda não foi integralmente validado. | **Adiada**, permanece READY e prioritária para planejamento seguinte. |
| `TASK-ORDER-ALIGNMENT-003` | Sem HARD; `ORDER-ALIGNMENT-001` é SOFT. Corrige `CONF-003` e autoridade financeira de delivery fee, com migration/legado, API, frontend, Payment, cálculo, tampering e testes de compatibilidade. `PEND-LEGAL-001/002` bloqueiam compras reais, não análise técnica. A superfície transversal e a coordenação com Order 001 tornam sua conclusão conjunta com os dois gaps de segurança e Payment 001 pouco defensável sem capacidade/velocity evidenciada. | **Adiada**, permanece READY e CRITICAL; não é rebaixada. |

Não há capacidade quantitativa ou timebox decidido. Três Tasks sem HARD aberto e com evidência local possível formam o menor conjunto que ataca simultaneamente os dois blockers focais do backend e o primeiro elo do checkout real. A incerteza do CSRF e a amplitude de Payment 001 são explicitadas; se qualquer DoD não puder ser cumprido, registrar resultado parcial na Phase 17, sem reduzir critérios.

## Dependencies e blockers

- **HARD interno:** nenhum entre as três Tasks committed.
- **HARD já satisfeito para a cadeia de qualidade:** `QUALITY-GATE-001/002/003/005` estão DONE. `QUALITY-GATE-004` passa a `READY` apenas por dependência; continua fora desta Sprint e sem execução/evidência integral.
- **Checkout posterior:** `PAYMENT-CHECKOUT-001` está DONE; `PAYMENT-CHECKOUT-002` ainda depende de `INFRASTRUCTURE-READINESS-004/005` e staging/conta sandbox/webhook autorizados. `PAYMENT-CHECKOUT-003` depende de `002`. Ambas continuam `BLOCKED`, sem Sprint 2.
- **Dependência de release, não de implementação local:** `PEND-INFRA-001`, quality gate integral, segurança, operação, validação jurídica e staging impedem checkout real produtivo. Não impedem implementação/testes locais simulados de `PAYMENT-CHECKOUT-001`.
- **Order:** `ORDER-ALIGNMENT-001/003` continuam no caminho do MVP e devem preceder validação final de comportamento Order/valor. O adiamento preserva `CONF-001/003` e não permite tratar `PAYMENT-CHECKOUT-001` como checkout MVP completo.

## Pending Decisions e riscos

Nenhum PEND aberto conhecido impede iniciar ou concluir as três Tasks dentro de seus limites canônicos. Se QG-005 revelar conflito sobre política/contrato CSRF, ou Payment 001 não puder isolar a disponibilidade por implantação mantendo recovery, registrar PEND e interromper a mudança comportamental dependente. Não inferir resolução.

`PEND-INFRA-001`, `PEND-OPS-001`, `PEND-LEGAL-001/002`, `PEND-SEC-001` e os demais PENDs conservam seus escopos e gates. `PEND-TECH-005` é específico de Refund. `RISK-SEC-005/007`, `RISK-OPS-001`, `RISK-ARCH-001` e `RISK-LEGAL-001` permanecem abertos; os riscos financeiros e `SEC-WO-001` não são fechados por seleção de provider ou testes locais.

## Security considerations

Preservar deny-by-default em Catalog, precedência de autorização antes de parsing não autorizado, proteção CSRF em mutações, política segura de cookies, idempotência e autoridade server-side de referência/valor/moeda. Payment 001 não autoriza cobrança real arbitrária, deploy, uso de contas externas, leitura ou versionamento de secrets. CounterSale conserva seu contrato. Desligar **novas** seleções de Mercado Pago não pode abandonar tentativas antigas.

## Validation strategy e capacidade de evidência

Na Phase 16, cada Task deverá gerar evidência com SHA, ambiente, comando, contagem e resultados, incluindo falhas/limites:

- QG-003: referência normativa 403, revisão da correção focal, teste dirigido com payload válido/inválido e prova de ausência de side effect.
- QG-005: reprodução antes/depois, causa classificada, emissão de cookie para navegador legítimo, mutação sem token negada e regressão Identity/CSRF sem skip ou relaxamento.
- PAYMENT-CHECKOUT-001: seleção desabilitada/incompleta/inválida, habilitação controlada para novos Orders, CounterSale, reversão e continuidade da reconciliação de tentativas antigas, com doubles locais e sem chamadas ao provider.

QG-004 é a Task separada para a suíte backend integral; esta Sprint não executa nem presume seu resultado. Testes de implementação não foram executados no planejamento.

## Definition of Done da Sprint

As três Tasks satisfazem individualmente seus critérios de aceite e DoD, com revisão, testes, segurança, documentação, Graphify após eventual código e evidências versionáveis. Project, Issues e especificações locais são reconciliados na Phase 17. A Sprint só será `COMPLETED` após essa revisão; conclusão das três Tasks não altera por si só `RELEASE NOT READY`.

## Controle de escopo e handoff

`Sprint 2` foi atribuído apenas aos itens #149, #180 e #177; a [view publicada](https://github.com/users/Victorgabrielcruz/projects/5/views/12) usa `plan-item:TASK sprint:"Sprint 2"` e, após recarga, mostrou exatamente três itens `Ready`. Status, Sprint 1, Epics, prioridades, dependências, Issues e demais Tasks permaneceram inalterados nesta Phase. Não promover QG-004, PAYMENT-CHECKOUT-002/003 ou ORDER-ALIGNMENT-001/003 sem nova análise de dependências e atualização prévia do plano/Project.

## Results, carry-over e discovered work

O planejamento da Phase 15 não executou Tasks. Na Phase 16, `TASK-QUALITY-GATE-003` foi concluída com contrato canônico 403 × 400 confirmado, correção focal preservada, teste integrado adicional, 24 testes dirigidos/adjacentes verdes e [evidência](../../../support/evidence/testing/task-quality-gate-003-2026-09-25.md). `TASK-QUALITY-GATE-005` identificou a alteração persistente do repositório CSRF pela fixture `with(csrf())`, substituiu seu uso nessa classe por cookie/header reais e obteve 17/17 testes dirigidos e 33/33 adjacentes verdes, com [evidência](../../../support/evidence/testing/task-quality-gate-005-2026-09-27.md). `TASK-PAYMENT-CHECKOUT-001` habilitou a seleção local controlada de Mercado Pago e passou 14 testes dirigidos/arquiteturais mais 24 adjacentes, com [evidência](../../../support/evidence/testing/task-payment-checkout-001-2026-09-27.md). QG-004 está READY fora da Sprint 2; sua suíte backend integral não foi executada. Phase 17 e release readiness não foram reavaliadas; **RELEASE NOT READY** permanece.

## Phase 17 — Sprint Review & Reconciliation (2026-09-27)

### Resultado frente ao compromisso

O objetivo e as três Tasks committed acima permanecem o escopo histórico. As implementações/evidências estão persistidas, respectivamente, nos commits `247d7ea` (QG-003), `d41d1fb` (QG-005) e `a90624e` (PAYMENT-CHECKOUT-001). Antes desta revisão, `HEAD` e `origin/feat/sprint-02` coincidiam em `a90624e` e a working tree estava limpa. A [view Sprint 2](https://github.com/users/Victorgabrielcruz/projects/5/views/12) continha exatamente três itens, todos `Done`, com Issues #149, #180 e #177 fechadas como completed. A [view Sprint 1](https://github.com/users/Victorgabrielcruz/projects/5/views/11) permanecia com seus cinco itens `Done`; seu documento não foi alterado.

| Task committed | Resultado Phase 17 | Evidência e limite |
| --- | --- | --- |
| [QG-003](../implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-003-establish-catalog-security-contract.md) | COMPLETED / DONE | [Evidência individual](../../../support/evidence/testing/task-quality-gate-003-2026-09-25.md): contrato Catalog 401/403/400, precedência de autorização, ausência de chamada ao serviço sem autoridade e 24 testes dirigidos/adjacentes verdes. O failure CSRF posterior pertenceu a QG-005. |
| [QG-005](../implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-005-triage-csrf-cookie-regression.md) | COMPLETED / DONE | [Evidência individual](../../../support/evidence/testing/task-quality-gate-005-2026-09-27.md): causa na fixture MockMvc compartilhada; nenhum código CSRF de produção foi alterado. Testes finais 17/17 dirigidos e 33/33 adjacentes verdes. |
| [PAYMENT-CHECKOUT-001](../implementation/epics/EPIC-PAYMENT-CHECKOUT/tasks/TASK-PAYMENT-CHECKOUT-001-enable-real-order-provider.md) | COMPLETED / DONE | [Evidência individual](../../../support/evidence/testing/task-payment-checkout-001-2026-09-27.md): admissão explícita e desligada por padrão, falha segura de inicialização, persistência/recovery e CounterSale preservados. 14/14 testes dirigidos/arquiteturais e 24/24 adjacentes verdes, sem credencial, chamada ou cobrança externa. |

**Resultado:** 3 committed, 3 COMPLETED/DONE, 0 PARTIAL, 0 NOT STARTED, 0 BLOCKED, 0 FAILED VALIDATION e 0 CANCELLED dentro da Sprint. Critérios de aceite e Definition of Done individuais estão sustentados pelas especificações, código, testes e evidências. Não há blocker residual pertencente a uma das três Tasks. A Sprint 2 pode ser considerada concluída no seu escopo committed; isso não conclui o quality gate backend nem altera o release.

### Testes e reconciliação

A [evidência da Phase 17](../../../support/evidence/testing/phase-17-sprint-02-2026-09-27.md) registra um rerun focal no HEAD reconciliado: `CatalogProductCreateContractTest`, `IdentitySecurityConfigurationTest`, `MercadoPagoCheckoutConfigurationTest` e `MercadoPagoCheckoutSelectionIntegrationTest`: **32 testes, 0 failures, 0 errors, 0 skipped; BUILD SUCCESS**. O teste de integração usou PostgreSQL efêmero e clients Mercado Pago substituídos por doubles. O conjunto cruza as três mudanças da Sprint, sem executar a suíte integral de QG-004. Resultados individuais da Phase 16 continuam evidência válida; suas falhas intermediárias e limites permanecem registrados nos respectivos relatórios.

### Dependências, segurança e carry-over

`QUALITY-GATE-004` tem QG-001/002/003/005 DONE e continua `READY`, fora da Sprint 2, sem suíte integral executada. `PAYMENT-CHECKOUT-002` teve apenas o predecessor 001 concluído; permanece `BLOCKED` por `INFRASTRUCTURE-READINESS-004/005`, `PEND-INFRA-001` e ausência de staging/sandbox autorizado. `PAYMENT-CHECKOUT-003` continua `BLOCKED` por 002. `ORDER-ALIGNMENT-001/003` foram adiadas e não receberam Sprint retroativa. Nenhuma Task adicional foi executada ou atribuída.

`SEC-WO-001`, `SEC-IDENT-001`, `PEND-SEC-001`, `PEND-INFRA-001`, os gates legais, observabilidade, backup/restore, staging, Refund e os demais riscos/PENDs canônicos permanecem abertos nos seus escopos. Não surgiu bug, risco, PEND ou dívida nova que exija ID nesta revisão. Não houve mudança arquitetural, de API, migration ou código na Phase 17. O registro histórico da Phase 18 continua **RELEASE NOT READY**; esta revisão não é uma nova Phase 18.

As referências da Phase 16 acima permanecem como fotografia da execução, inclusive sua frase de que Phase 17 ainda não havia ocorrido naquele momento. Esta seção é a reconciliação posterior. O próximo passo do lifecycle, quando autorizado, é reentrar em planejamento da próxima Sprint (Phase 15) para selecionar trabalho READY conforme dependências; nenhum planejamento foi iniciado aqui.

## Fontes

[Task index](../implementation/task-index.md); [roadmap de Epics](../implementation/epic-roadmap.md); [release readiness](../release-readiness.md); [PENDs](../pending-decisions.md); [riscos](../risks.md); [decisão do checkout](../decisions/phase-18-mercado-pago-checkout.md); [runbook Payment](../../08-operations/payment-rollout.md); [evidência Catalog](../../../support/evidence/testing/catalog-403-400-followup-2026-09-24.md).
