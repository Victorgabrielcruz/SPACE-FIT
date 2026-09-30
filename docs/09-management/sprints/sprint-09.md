# Sprint 09 — Consumidores canônicos de Order

## Status

PLANNED — PHASE 15, 2026-09-30. Autonomous loop autorizado pelo owner; jurídico não bloqueia engenharia/homologação.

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
