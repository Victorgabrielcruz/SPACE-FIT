# Phase 15 — reentrada e planejamento da Sprint 04 (2026-09-28)

## Baseline

`AGENTS.md` lido integralmente; Graphify consultado antes da inspeção direta. Antes das alterações, `feat/sprint-03` tinha upstream `origin/feat/sprint-03`, working tree limpa e `HEAD`, referência remota e `git ls-remote` iguais em `0ae56624428b62b7a76365748cc99ce5e5d5c875`. Esse commit persiste a Phase 17 da Sprint 3. Sprint 1 contém cinco Tasks Done, Sprint 2 três e Sprint 3 exatamente QG-004 Done, todos os planos/views concluídos e preservados. O [gate QG-004](../../evidence/testing/task-quality-gate-004-2026-09-28.md) executou `mvn test` integral no SHA `bc2f660`: 595 testes, 0 failures/errors/skips, exit 0, BUILD SUCCESS; a [Phase 17](../../evidence/testing/phase-17-sprint-03-2026-09-28.md) reconciliou a evidência. A [Phase 18 histórica](../../../docs/09-management/release-readiness.md) permanece **RELEASE NOT READY**; não foi reexecutada.

## Inventário reconstruído

As 79 especificações de Task foram lidas quanto a identificador e Status: 79 IDs únicos; 79 linhas do [task-index](../../../docs/09-management/implementation/task-index.md) sem divergência de Status. A view [Phase 13 — Execution](https://github.com/users/Victorgabrielcruz/projects/5/views/7), filtrada por `plan-item:TASK`, confirmou **9 Done, 2 Ready, 16 Backlog** (mapeamento canônico de `READY WITH OPEN DEPENDENCIES`) e **52 Blocked**. O Project possui 16 Epics. Nenhum trabalho novo ficou Ready apenas por QG-004; a mudança desde o planejamento anterior é a própria QG-004 de Ready para Done.

- **DONE (9):** IDENTITY-HARDENING-001/004; PAYMENT-CHECKOUT-001; QUALITY-GATE-001/002/003/004/005; SECURITY-VALIDATION-001.
- **READY (2):** ORDER-ALIGNMENT-001/003.
- **READY WITH OPEN DEPENDENCIES (16):** CANCELLATION-001; COMPLETION-001; IDENTITY-HARDENING-003/005; INFRASTRUCTURE-READINESS-001; MESSAGING-RELIABILITY-001; NOTIFICATION-001; OPERATIONS-READINESS-001/003; ORDER-ALIGNMENT-002/004; PASSWORD-RECOVERY-001; REFUND-001/002; RETURN-001; STOCK-COMPENSATION-001.
- **BLOCKED (52):** CANCELLATION-002/003/004; COMPLETION-002/003; EXCHANGE-001/002/003/004; IDENTITY-HARDENING-002; INFRASTRUCTURE-READINESS-002/003/004/005; MESSAGING-RELIABILITY-002/003/004/005; NOTIFICATION-002/003/004/005; OPERATIONS-READINESS-002/004/005; ORDER-ALIGNMENT-005; PASSWORD-RECOVERY-002/003/004/005/006/007; PAYMENT-CHECKOUT-002/003; REFUND-003/004/005/006/007; RETURN-002/003/004/005; SECURITY-VALIDATION-002/003/004/005/006/007; STOCK-COMPENSATION-002/003/004.

IDs nessas listas omitem somente o prefixo comum `TASK-`. As especificações e o task-index conservam os detalhes de predecessores HARD/SOFT, PENDs, riscos, Acceptance Criteria e DoD. O Project concorda no estado executivo de todas as categorias; `Backlog` é a projeção operacional das 16 Tasks que podem iniciar somente sua parte independente.

## Reconciliação do EPIC-QUALITY-GATE

A [definição canônica](../../../docs/09-management/implementation/epics/EPIC-QUALITY-GATE/overview.md) exige infraestrutura de testes representativa, contrato Catalog estabelecido, suíte obrigatória reproduzível e resultados com ambiente/comando/falhas/skips/limites. Sua Completion Outcome é gate executável e confiável, sem bootstrap ambíguo. QG-001/002 resolveram os bootstraps históricos; QG-003 formalizou o contrato; QG-005 corrigiu a fixture CSRF; QG-004 preservou a execução integral verde e Surefire. A Phase 17 verificou as cinco Tasks e não encontrou blocker residual próprio do Epic. CI/CD, staging, segurança adversarial futura e release constam explicitamente fora do escopo e continuam gates independentes. Assim, o Epic satisfaz objetivamente sua conclusão no escopo definido, sem inferir `RELEASE READY`.

A Issue [#95](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/95), antes Open/Backlog apesar de 5/5 subissues completas, foi reconciliada para Closed/Done. O overview e o epic-roadmap foram atualizados para o estado corrente; a tabela histórica de entrada da Phase 13 foi preservada como snapshot.

## Avaliação das candidatas Ready

| Task | HARD e SOFT | Escopo, AC/DoD, evidência, risco e desbloqueio | Decisão |
| --- | --- | --- | --- |
| `ORDER-ALIGNMENT-001` / #136 | Nenhum HARD ou PEND técnico aberto. SOFT: evento Payment aprovado e foundation de qualidade já estabelecida. | Lifecycle persistente, timestamps/ator, migration aditiva, compatibilidade/backfill, transições válidas e Payment → IN_PREPARATION. Tamanho alto; exige testes de domínio/PostgreSQL/migração e plano de legado. Risco de dados/concorrência; fundamenta ORDER-ALIGNMENT-002 e estados de Cancellation/Return. | **Committed**, primeira execução. |
| `ORDER-ALIGNMENT-003` / #138 | Nenhum HARD. 001 é SOFT; PEND-LEGAL-001/002 são gates de release, não bloqueio técnico local. | Excluir `delivery_fee` de novo valor Order/Payment, manter histórico, impedir tampering, compatibilidade de API/frontend, migração e testes integrados. Tamanho alto e transversal; reduz CONF-003/RISK-FIN-004 e prepara checkout financeiramente correto. | **Committed**, após estabilizar a base de 001. |

As duas Tasks pertencem ao mesmo Epic e compartilham modelo Order, migrations, checkout e consumidores. A ordem 001 → 003 evita escolher duas estratégias de persistência incompatíveis; não foi criada uma dependência HARD. A Sprint 3 teve uma única Task pelo gate diagnóstico integral. Isso não define capacidade quantitativa para a Sprint 4; o compromisso de duas Tasks é qualitativo, coerente e sujeito ao DoD integral de cada uma. Nenhuma READY foi adiada.

## Dependências e trabalho bloqueado

`INFRASTRUCTURE-READINESS-004` depende HARD de 002 e de contas/provedores autorizados. `005` depende HARD de 002–004 e QG-004; só QG-004 está Done, sem staging provisionado/configurado. `PEND-INFRA-001` continua pendente. `PAYMENT-CHECKOUT-002` depende HARD de 001 de Checkout (Done), INFRA-004/005 (Blocked), sandbox/staging/webhook autorizados; permanece Blocked. `PAYMENT-CHECKOUT-003` depende de 002 e de Order estável; permanece Blocked. Nenhuma dessas Tasks foi atribuída à Sprint 4. `ORDER-ALIGNMENT-002/004` permanecem Ready with open dependencies; `005` permanece Blocked. O trabalho de segurança, observabilidade, backup/restore, Refund e demais fluxos mantém seus próprios predecessores.

## Segurança, riscos e release

Preservados `SEC-WO-001`, `SEC-IDENT-001`, `PEND-SEC-001`, `PEND-INFRA-001`, `PEND-LEGAL-001/002`, `PEND-DATA-001`, `PEND-OPS-001/002`, riscos financeiros/Identity/operacionais/legais, staging, observabilidade, backup/restore, Refund e PAYMENT-CHECKOUT-002/003. Order 001/003 devem testar ownership, autoridade server-side, idempotência, migração e compatibilidade sem usar provider externo real. Nenhum PEND/risco foi fechado ou aceito por inferência. O backend 595/595 não é evidência de staging ou release.

## Publicação operacional

O owner autorizou esta reentrada Phase 15, opção e view Sprint 4, atribuição das Tasks committed. O campo `Sprint` recebeu a opção `Sprint 4`, sem alterar `Sprint 1/2/3`. Somente #136 e #138 receberam `Sprint 4`; ambas permaneceram `Ready` e abertas. A [view Sprint 4 — Execution](https://github.com/users/Victorgabrielcruz/projects/5/views/14) foi publicada por duplicação do padrão de tabela, com filtro persistido `plan-item:TASK sprint:"Sprint 4"`, colunas Title/Status/Sprint/Priority/Epic/Plan Item e exatamente dois matching items após recarga. O Epic #95 ficou Closed/Done. [Sprint Plan 04](../../../docs/09-management/sprints/sprint-04.md) e sprint-roadmap refletem esse compromisso; nenhuma Sprint futura foi atribuída.

## Validação e limites

Esta Phase 15 não executou Task, teste de aplicação, Phase 16 ou Phase 18, não implementou código e não configurou staging. Graphify `query`, `explain` e `path` foram usados para navegação; o caminho direto entre 001 e 003 foi ambíguo/ausente no grafo, e a relação SOFT foi confirmada nas especificações canônicas. Graphify foi atualizado após a documentação. `git diff --check`, `git diff --stat`, diff completo, ausência de secrets, links, Project × Sprint Plan, integridade das Sprints 1–3 e unicidade das 79 Tasks foram revisados ao fim desta Phase. Nenhum commit ou push foi feito.
