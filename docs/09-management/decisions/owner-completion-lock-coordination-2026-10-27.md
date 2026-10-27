# Owner decision — Completion e coordenação multiagregado

## Estado, fonte e baseline

DECIDED pelo owner em 2026-10-27 no prompt “Sprint-by-Sprint Autonomous Development”. PEND-TECH-008 e PEND-TECH-009 passam PENDING → DECIDED antes do planning. Baseline: Sprint 9 COMPLETED / Phase 17 RECONCILED, `feat/sprint-09`, HEAD/upstream/origin `3a57985492298cc05cdd282e7530a4c2d91703db`; 79 Tasks únicas, 16 Done, 0 Ready, 13 Ready with open dependencies, 50 Blocked; Order Alignment 5/5 Done. Checkout inicial `feat/sprint-04` com alterações preexistentes preservadas. Worktree temporário limpo criado na baseline; o worktree preexistente em `.codex/worktrees/sprint-10` é protegido pelo sandbox. AGENTS.md lido integralmente, SHA256 `002670F0492091B49E792664992EE5FCE3BFA5FA4186CEEF67F3E53BDF8B76EC`.

## PEND-TECH-008 — Completion e notificação obrigatória

Business completion != external delivery confirmation. COMPLETED exige efeitos obrigatórios de negócio consistentemente concluídos e intenção de notificação obrigatória duravelmente persistida e recuperável após falha/restart. Aceitação/entrega por e-mail, WhatsApp, SMS ou outro provider não é requisito do selo. Indisponibilidade externa não mantém o negócio artificialmente aberto.

Fluxo: efeitos de negócio concluídos → obrigação durável de notificação → COMMIT → processo COMPLETED → entrega assíncrona → sucesso/retry/falha/reconciliação. Intenção e selo podem integrar a mesma transação local atômica; um selo committed nunca depende só de evento em memória ou de futura gravação sem garantia.

Mensageria assume formalmente não perder silenciosamente a obrigação: persistência, identidade causal/correlation, idempotência, proteção contra efeitos duplicados, retry, recovery, estado observável, reconciliação, preservação das tentativas necessárias, tratamento operacional de falhas persistentes e recuperação manual/automática aplicável. Estados equivalentes a PENDING/PROCESSING/SENT ou DELIVERED/FAILED são permitidos, sem fixar enums. `sendEmail()` síncrono isolado não basta. Falha posterior não reverte negócio nem apaga obrigação; permanece observável/recuperável. Retry de notificação não autoriza retry financeiro automático de Refund.

PEND-TECH-010 preservado: INTERNAL DURABLE usa Spring Modulith Registry; EXTERNAL usa Transactional Outbox e transporte/provider apropriado. Um mecanismo primário por boundary. Evento sem consumer/obrigação recuperável não comprova registro durável. Nenhuma chamada externa é requisito de commit do domínio.

## PEND-TECH-009 — Coordenação multiagregado

Order é raiz canônica de coordenação para processos multiagregado vinculados a pedido. Quando uma unidade transacional alterar Order e recursos relacionados, adquira Order primeiro. Após lock: releia estado, revalide state machine, autorização/IDOR/BOLA, invariantes e precondições, só então altere.

Ordem global, somente para recursos necessários à mesma transação:

`Order → Return → Payment → Refund → RefundAttempt → Stock / Inventory / StockMovement`

Nunca inverter em outro módulo. Shipment que só altera Order bloqueia somente Order. Payment+Refund+RefundAttempt usa essa subsequência; com Order/Return inclua-os antes. Stock fica por último; múltiplos SKUs/registros do mesmo tipo seguem identificadores canônicos ordenados. Para múltiplas Orders, determine e ordene todos os IDs, adquira todas nessa ordem antes dos recursos subordinados.

Cancel×ship: primeiro commit válido vence. Concorrente espera, relê e rejeita transição incompatível; nunca CANCELLED→SHIPPED por race. Lock complementa state machine, autorização, idempotência, unique constraints, optimistic version, auditoria e invariantes financeiras. Compensação de estoque permanece idempotente.

Preferir PostgreSQL row locks/SELECT FOR UPDATE/equivalente JPA; optimistic locking quando suficiente; advisory lock só com justificativa específica. Não introduzir Redis/distributed locking sem necessidade. Transações locais curtas: lock → reler → validar → alterar → persistir evento/intenção durável → COMMIT → liberar → processamento externo assíncrono. Nunca manter lock durante Mercado Pago, e-mail, WhatsApp, transportadora ou outro provider. Nenhuma transação distribuída banco+provider; usar intenção durável, idempotência, retry, reconciliação e compensação aplicável.

Mesma política para HTTP, webhook, consumer, retry, reconciliation e scheduled worker. Deadlock/conflito transitório exige rollback integral, nenhum estado parcial, retry limitado somente se seguro, releitura/revalidação completas. Nunca retry infinito nem mascarar conflito permanente. Auditoria permite reconstruir previous/resulting state, actor, timestamp, correlation ID, causa/comando/evento e rejeição relevante por conflito.

## Limites e histórico

Não decide PEND-TECH-004–007, provider, claim/lease/retenção ou enums/resoluções de Return. O [checkpoint anterior](../../../support/assessments/audit/pend-tech-008-completion-checkpoint-2026-09-30.md) permanece PROPOSED histórico; alternativa A escolhida explicitamente. Formulação anterior de notificação terminal externa deixa de reger Completion. Consolidação dos demais predicados já aprovados pertence a COMPLETION-001; runtime/provas pertencem às Tasks seguintes.

PEND-LEGAL-001/002 preservam a [decisão de engenharia/homologação](owner-legal-engineering-decision-2026-09-30.md), a [baseline contratual](../../10-client/legal/contract-responsibility-baseline.md) e o [registro de atenção](../../10-client/legal/owner-legal-attention-register.md). CONF-011, RISK-ARCH-001, SEC-WO-001, SEC-IDENT-001 e PEND-SEC-001 não são fechados. Cleanup Registry permanece PROPOSED, sem Task nova. RELEASE NOT READY; sem Phase 18, deploy, pagamento/refund real ou merge main.

No máximo UMA nova Sprint por run, Phases 15→16→17; parar após Phase 17 mesmo com novas Ready. Histórico anterior preservado.

## Reconciliação antes do planning

79 especificações reavaliadas individualmente por HARDs, blockers reais e AC/DoD no [snapshot](../../../support/evidence/management/decisions-008-009-backlog-2026-10-27.json). COMPLETION-001 passa a READY para consolidação documental sem exigir runtime dos consumidores. Cancellation-001 conserva contrato completo de estados/resultados ainda não aprovado: notificação e locks não inventam esse contrato. Stock001 conserva PEND-TECH-007. Demais Tasks conservam predecessores/gates próprios. Nenhuma Task Done pela mera decisão.

## Correção administrativa posterior — 2026-10-27

A classificação anterior de Cancellation-001 no parágrafo de reconciliação acima é histórica e foi reavaliada por autorização explícita do owner no prompt “Pending Decisions Resolution & Backlog Unlock”. [Contrato derivado](../../03-architecture/cancellation-contract.md) e [checkpoint](../../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md): Phase 6/FR/BR/ADRs já aprovam as transições de negócio necessárias a 001; representação de progresso é detalhe técnico, não pendência de aprovação de enums. 001 passa a READY, permanece NOT IMPLEMENTED. Nenhuma cláusula das decisões 008/009/010 foi alterada e nenhum novo comportamento de negócio foi aprovado.
