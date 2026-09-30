# Sprint 08 — Aceite versionado da entrega

## Status

COMPLETED — PHASE 17 RECONCILED, 2026-09-30. Execução automática autorizada; baseline de engenharia/homologação aprovada no [registro do owner](../decisions/owner-legal-engineering-decision-2026-09-30.md). Sem Phase 18/deploy/operação real.

## Goal / Scope / Tasks

Registrar, no checkout DELIVERY, aceite explícito da informação apresentada, com versão/conteúdo e instante controlados pelo backend, histórico imutável e replay consistente. Somente [ORDER-ALIGNMENT-004 / #139](../implementation/epics/EPIC-ORDER-ALIGNMENT/tasks/TASK-ORDER-ALIGNMENT-004-record-versioned-delivery-acceptance.md). Não absorver consumidores finais de 005, Cancellation/Return/Refund ou logística.

## Baseline / Frontier / Dependencies

`feat/sprint-07`, HEAD/upstream `ce83e8ea82eb3d416bf80e93610a70d81cfff3c9`, decisão/reconciliação publicada, worktree limpa. Sprints 1–7 preservadas. 79 IDs únicos: 14 Done, 1 Ready (004), 13 Ready com dependências abertas, 51 Blocked. SOFT 003 DONE. PEND-LEGAL-001/002 apenas release jurídico, não engenharia/AC/DoD; demais PENDs/gates preservados. Nenhuma outra Ready.

## Implementação planejada / rollback / riscos

Policy id/version e conteúdo provisório servidos pelo backend; UI apresenta aviso/checkbox explícito sem pré-seleção. Comando envia somente aceite/versão apresentada, nunca tempo/conteúdo autoritativo. Persistência aditiva preserva Orders antigos sem inventar aceites históricos; novos DELIVERY exigem aceite válido. Snapshot imutável conserva conteúdo/versão/actor/time/correlation. Retry de request já confirmado não reescreve evidência nem depende da política corrente. Mudança futura de versão substitui apresentação futura, não histórico. Rollback de aplicação mantém migration aditiva/evidência, sem apagar dados.

Riscos: versão obsoleta, mass assignment, replay contraditório, perda de evidência em rollback, alteração de contrato/consumidores. Decisões locais reversíveis: representação do snapshot, conteúdo provisório limitado à baseline e testes. Sem política jurídica final/renúncia de direitos, sem alteração de authority/financial boundary.

## Validation Strategy / Security / DoD

Focal service/API/SQL: aceite ausente/falso/versão incorreta, servidor determina instante/conteúdo, ownership, replay/concorrência/rollback e imutabilidade PostgreSQL. Checkout/Payment e migrations afetam boundary transversal: regressão backend integral após focal. Frontend: contratos/api-client/typecheck proporcional, testes do fluxo e verificação UI local com dados sintéticos. Falha preexistente da fixture geral deve ser classificada, sem ocultar ou corrigir fora do escopo.

DONE exige três AC e cinco DoD da Task, evidência, API/data docs pertinentes, Graphify atualizado, Issue/Project e Git reconciliados. Conteúdo provisório claramente homologação, versionável/substituível. RELEASE NOT READY e gates de segurança/mensageria/operação preservados.

## Results / Carry-over / Discovered Work

A preencher nas Phases 16–17 sem reescrever planning. Branch de execução `feat/sprint-08`, seguindo padrão estabelecido após publicação da Phase 15.

Execução: 1 committed / 1 DONE; [evidência](../../../support/evidence/testing/task-order-alignment-004-2026-09-30.md), 632 backend PASS, frontend focal/typecheck/UI PASS com limitação preexistente geral registrada. 005 promovida para Ready sem Sprint 8; backlog 15 Done / 1 Ready / 13 dependências abertas / 50 Blocked. [Phase 17 concluída](../../../support/evidence/testing/phase-17-sprint-08-2026-09-30.md); loop prossegue à Sprint 9, sem Phase 18.
