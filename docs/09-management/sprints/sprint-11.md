# Sprint 11 — Catálogo operacional verificável

## Status

ACTIVE — Phase 15 concluída em 2026-11-04; Phase 16 autorizada no mesmo run. Executar uma única Sprint e parar após Phase 17. RELEASE NOT READY; Phase 18 fora do escopo.

## Starting baseline

Última Sprint concluída: 10 / COMPLETED / PHASE 17 RECONCILED, `feat/sprint-10`, `0ad69a89cb0126176e3db0254d51be7d4704db6c`. Base de trabalho: reconciliação publicada `chore/pending-backlog-reconciliation-20261027`, `69f9c9f55dfdae38cd770def83559e728a18abe7`. Fetch confirmou ambas; `origin/main` avançou para `23f6f6f9dfa82ac16ca09d97bd676f14b8798146` por merge da Sprint 3, sem substituir a baseline posterior. Branch isolada `feat/sprint-11`, worktree `.worktrees/sprint-11`; checkout principal `feat/sprint-04` e alterações preexistentes preservados.

79 especificações: 17 DONE / 3 READY / 9 READY WITH OPEN DEPENDENCIES / 50 BLOCKED. [Leitura remota inicial](../../../support/evidence/management/sprint-11-remote-inspect.json): 79 Issues e 140 HARDs nativos; Ready sem HARD aberto. Project #5 inicialmente 17 Done / 0 Ready / 12 Backlog / 50 Blocked na visão TASK: faltava aplicar a promoção documental anterior de #100/#131/#170. Conector GitHub retornou 404; REST com credencial Git existente e UI autenticada utilizados, sem ampliar permissões.

## Goal / Commitment

Entregar catálogo rastreável de sinais operacionais dos fluxos críticos, com fontes existentes, lacunas explícitas, responsabilidade funcional e técnica, escalonamento e processo de seleção/validação de thresholds sem valores inventados.

Única Task committed: [TASK-OPERATIONS-READINESS-001](../implementation/epics/EPIC-OPERATIONS-READINESS/tasks/TASK-OPERATIONS-READINESS-001-define-operational-signals-and-ownership.md), [Issue #131](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/131). Seleção pequena e coerente, integralmente documental, reduz lacunas de operação sem misturar alterações de persistência/API críticas. Cancellation001/#100 e Stock001/#170 permanecem Ready, sem Sprint; não são compromisso obrigatório. Nenhuma estimativa de capacidade inventada.

## Dependencies / engineering gates

Phase 6 §8, FR-007/009/011/013, NFR-004/006–010/013, ADR-002/004/006/007, matriz canônica de publicações e threat models. Owner funcional **Owner / Technical Operator** já aprovado; pessoas, canais e prazos operacionais concretos são lacunas, não decisões desta Task. PEND-OPS-001 mantém valores e configuração finais; ambiente/provider, retenção e RPO/RTO permanecem nas Tasks próprias. Os HARDs de infraestrutura do Epic completo não são pré-condição do inventário documental de 001, conforme sua especificação canônica. Nenhum predecessor HARD nativo de 001 aberto.

## Scope / security / risks / rollback

Atualizar `docs/08-operations/monitoring.md` como catálogo canônico e referências no runbook/pendências; registrar AC/DoD, evidência e backlog completo. Sem aplicação, migration, API, dashboard, alerta ou infraestrutura alterados. Diferenciar sinal emitido, estado consultável, template e capacidade ausente. Dados autoritativos permanecem nos módulos; métrica não autoriza transição, retry ou liberação financeira. Risco principal: confundir desenho com operação validada ou configurar thresholds por cópia de defaults. Redaction, autorização, cardinalidade e acesso ao diagnóstico explicitados.

008/009/010 permanecem DECIDED; Completion exige efeitos obrigatórios e intenção de notificação durável/recuperável, sem entrega pelo provider. Locks necessários seguem Order → Return → Payment → Refund → RefundAttempt → Stock, com revalidação e sem chamada externa sob locks. CONF-011/RISK-ARCH-001 e SEC-WO-001/SEC-IDENT-001/PEND-SEC-001 não são fechados. Cleanup Registry permanece PROPOSED como implementação sem Task aprovada; política histórica de retenção não autoriza job. Jurídico é gate de release, sem bloqueio genérico de engenharia.

Rollback por revert de commits documentais e retorno dos campos de execução ao estado verificado, sem reset destrutivo, force push ou reescrita de história. Não há dados/migrations para reverter.

## Validation strategy / DoD

Revisar fontes e quatro AC/cinco DoD; conferir cada fonte de sinal diretamente; validar cobertura de Identity/recovery, Order/Payment/webhook, Cancellation/Return/Exchange/Refund/Stock/Completion, Registry/outbox/inbox/DLQ/leases, Notification/providers e infraestrutura/backup. Verificar links, 79 IDs/status, 140 HARDs acíclicos, todos os Ready sem HARD aberto e gates preservados; diff sem aplicação/infra/migrations. Executar `graphify update .`, `git diff --check`, checks documentais reproduzíveis e Phase 17 em passe separado após entrega publicada. Testes backend/PostgreSQL/Testcontainers/concorrência não aplicáveis à mudança exclusivamente documental; nenhum runtime será declarado validado.

## Results / Phase 17

PENDING — não formalizar sucesso antes da execução e review independente.
