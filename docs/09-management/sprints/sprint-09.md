# Sprint 09 — Consumidores canônicos de Order

## Status

COMPLETED — PHASE 17 RECONCILED, 2026-09-30. Autonomous loop autorizado pelo owner; jurídico não bloqueia engenharia/homologação. Próxima frontier sem Ready, checkpoint técnico material.

## Goal / Commitment

Alinhar leitura/apresentação de lifecycle, timestamps, total histórico e aceite, e comprovar checkout→Payment→preparação→envio→entrega integrado. Somente [ORDER-ALIGNMENT-005 / #140](../implementation/epics/EPIC-ORDER-ALIGNMENT/tasks/TASK-ORDER-ALIGNMENT-005-align-order-consumers-and-regression.md). Não absorver Cancellation/Return/Refund, backend administrativo novo, Notification/Reporting ou correção global de messaging.

## Baseline / Ready frontier

`feat/sprint-08`, HEAD/upstream `5997468d5530d6d43888c6ea6337dd5fb7f26e53`, Sprint 8 formalmente concluída, working tree limpa. [Review](../../../support/evidence/testing/phase-17-sprint-08-2026-09-30.md) e snapshot das 79 Tasks: 15 Done, somente 005 Ready, 13 com dependências abertas, 50 Blocked. 001–004 e MESSAGING-RELIABILITY-001 DONE, sem blocker próprio restante de 005. Não há escolha alternativa de commitment ou estimativa inventada.

## Contexto / implementação / risco / rollback

GET próprio de Order ainda não inclui snapshot de aceite, embora persistência/replay já o contenham; acrescentar projeção sem actor/PII adicional. Tipos/presentation precisam distinguir PAID legado de lifecycle canônico, sem converter histórico em fulfillment fictício. Timestamps e aviso histórico devem refletir fatos backend. Polling financeiro pode encerrar após confirmação, mas leitura manual precisa atualizar fulfillment. Dashboard admin usa mocks próprios PAID/AWAITING para resumo de pagamento, sem backend Order administrativo: tornar adapter/limitação explícitos, preservando essa fronteira.

Validar eventos existentes sem criar consumidor de produção novo; INTERNAL DURABLE continua Registry, externo outbox. Retrys de Payment/ship/delivery não alteram/duplicam efeitos. Conteúdo/total histórico não derivado da política corrente. Contratos HTTP aditivos, optional para respostas antigas; nenhuma migration adicional prevista. Rollback de aplicação mantém schema/evidência da Sprint 8 e contratos anteriores, sem apagar histórico.

## Validation / AC / DoD

Focal backend API/DTO/ownership, PostgreSQL integrado checkout DELIVERY→Fake Payment aprovado→ship→deliver com actor autorizado, audit, correlation, total/aceite e replay/event contratos. Primeiro focal; full backend porque o teste cobre comportamento transversal. Frontend focal de view/client/adapter e regressão de retry comercial; typecheck storefront/admin e lint arquivos alterados. UI local sintética para leitura e atualização de entrega, sem provider externo. Fixture de Customer no typecheck geral é limitação preexistente, não autorização para ocultar/corrigir capability alheia.

Quatro AC/cinco DoD da Task, evidência/API/events docs, Graphify, Issue/Project e Git. Sem Phase 18 ou RELEASE READY. CONF-011/RISK-ARCH-001 e gates de segurança/infra/PENDs próprios permanecem. Próxima frontier deve ser recalculada após review; ausência de Ready exige checkpoint lógico, não inventar trabalho.

## Branch / publicação

Publicar Sprint 9 no campo existente; somente #140 committed. Após planning, branch `feat/sprint-09` conforme padrão. Sem merge em main/force/deploy. Resultados entram nas Phases 16–17 sem apagar este planning.

## Phase 16 outcome

ORDER-ALIGNMENT-005 / #140 DONE: GET próprio com aceite histórico; contratos/consumidores canônicos, timestamps e refresh de fulfillment; adapters explícitos de PAID/histórico e resumo demonstrativo admin; documentação antiga classificada. Nenhuma migration/produção/novo consumer/decisão de negócio. [Evidência](../../../support/evidence/testing/task-order-alignment-005-2026-09-30.md): 12 focais backend, 633 integrais, 17 frontend PASS; typecheck storefront/admin, lint e UI local PASS. Limitação preexistente da fixture Customer no typecheck geral preservada.

Quatro AC/cinco DoD verificados; Epic Order com cinco Tasks DONE. #140 Closed/completed, Project Done/Sprint 9; #93 Epic Closed/completed, 5/5 filhos; #100 ainda Backlog/sem Sprint com predecessores técnicos atualizados. Todos os 79 IDs reconciliados: 16 Done, 0 Ready, 13 dependências abertas, 50 Blocked. Graphify atualizado; próximos checkpoints técnicos não foram transformados em decisões. Planning commit `371fd77d86e3f1d7d8714ff32b6052602596b0f8`; execução persistida em commit específico antes da Phase 17.

## Phase 17 review / result

**1 committed / 1 COMPLETED / 1 DONE**; Goal cumprido. AC/DoD revisados contra implementação, testes/evidência, documentação, migrations predecessoras, Issue/Project, Git e Graphify. Nenhuma Task parcial/failed/cancelled/carry-over, nenhum requisito/ADR novo. [Relatório independente e consolidado do loop](../../../support/evidence/testing/phase-17-sprint-09-2026-09-30.md).

Execução commit/upstream `b301965f410e516d8d773c02a227871aac70cc20`, limpo antes da revisão. Sprints 1–7 idênticas à baseline, Sprint 8 preservada. Validações pesadas não repetidas por ritual: nenhum código funcional alterado após resultados válidos. Graphify final atualizado após documentos de review; SQL diretamente validado pelos testes predecessores, parser continua limitado.

Frontier recalculada: 79 Tasks / 16 Done / 0 Ready / 13 dependências abertas / 50 Blocked. Epic Order predecessor de Cancellation satisfeito; PEND-TECH-008/009 e outros blockers reais permanecem. Sem Sprint 10/Task/Issue nova. Loop pausado para [checkpoint PEND-TECH-008](../../../support/assessments/audit/pend-tech-008-completion-checkpoint-2026-09-30.md), opções apenas PROPOSED. PENDs jurídicos não causam pausa; RELEASE NOT READY e Phase 18 fora da autorização.
