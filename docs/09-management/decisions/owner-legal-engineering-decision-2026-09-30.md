# Owner decision — engenharia, homologação e responsabilidades contratuais

## Estado, fonte e data

DECIDED pelo owner em 2026-09-30, por instrução explícita para registrar as decisões e retomar o Autonomous Development Loop. Baseline confirmada: Sprint 7 COMPLETED, `feat/sprint-07`, HEAD local/upstream/remoto `98b1eea9f05537795c977e126ff489fe693c963d`, worktree limpa; 79 Tasks: 14 Done, 0 Ready, 14 Ready with open dependencies, 51 Blocked. AGENTS.md integralmente relido, SHA256 `002670F0492091B49E792664992EE5FCE3BFA5FA4186CEEF67F3E53BDF8B76EC`.

## Owner Decisions Applied

A baseline funcional aprovada está pseudo-validada para desenvolvimento, implementação, testes, demonstração e homologação com o cliente. Conserva FR-002–008 e BR-002–024: cancelamento integral em IN_PREPARATION sem aprovação manual; pós-envio por Return/Exchange/Refund/exceção; arrependimento pelo sistema em sete dias corridos após entrega confirmada, com análise operacional se ausente/contestada; troca equivalente após recebimento/inspeção; valores históricos e recebimento→inspeção→refund nos fluxos definidos; entrega combinada com a loja fora da automação de custo; aviso/aceite versionado; exceções registradas/auditáveis. Não decidir cutoff/timezone, parâmetros técnicos ou estados ainda governados por outros PENDs.

Alterações futuras solicitadas pelo cliente, exigidas por revisão jurídica ou decididas pelo owner passam por análise de impacto e rastreabilidade. Nenhuma regra anterior não contradita foi substituída.

## PEND-LEGAL-001 Reconciliation

**PENDING / RELEASE GATE — NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION.** Não bloqueia Ready, planning, implementação integral, migrations/endpoints/UI, textos provisórios versionáveis, aceite, testes, AC/DoD, conclusão técnica ou homologação. Validação formal, conteúdo jurídico definitivo, operação comercial definitiva e Phase 18 permanecem separados. Não declarar conformidade jurídica.

## PEND-LEGAL-002 Reconciliation

**Business/Product Decision: DECIDED. Contractual Legal Validation: PENDING / RELEASE GATE.** Software fornecido/configurado para lojista, conta de pagamento do lojista, sem trânsito/custódia/recebimento para repasse/intermediação financeira dos valores por SpaceFit/VByte/desenvolvedor. Chargebacks/contestações das vendas pertencem à operação do lojista com participantes financeiros; suporte técnico não assume automaticamente prejuízo comercial. Entrega física é do lojista/operador logístico. Defeito atribuível ao software é responsabilidade separada a tratar no contrato. Redação final exige revisão profissional; nenhuma cláusula afasta direitos indisponíveis. Não bloqueia engenharia.

## Contract Responsibility Baseline / Owner Legal Attention Register

Fontes permanentes separadas, na área existente de documentos do cliente:

- [Baseline de cláusulas e responsabilidades decididas](../../10-client/legal/contract-responsibility-baseline.md).
- [Atenções e checklist para futura operação definitiva](../../10-client/legal/owner-legal-attention-register.md).

O primeiro registra decisões; o segundo conserva revisão/validação pendente. Não constituem contrato definitivo.

## Tasks Re-evaluated / Backlog After Reconciliation / Newly Ready Tasks

79 especificações individuais reavaliadas, inclusive HARDs, PENDs técnicos/segurança/infra/dados/operação; [snapshot rastreável](../../../support/evidence/management/legal-engineering-reconciliation-2026-09-30.json). Somente ORDER-ALIGNMENT-004 / #139 passa READY WITH OPEN DEPENDENCIES → READY: SOFT 003 DONE; mecanismo, conteúdo provisório e completion técnica autorizados; nenhum HARD/blocker não jurídico. Demais Tasks mantêm estados e blockers próprios. Sem novo ID/Task/Issue e sem Sprint assignment durante esta reconciliação.

Resultado: **79 IDs únicos: 14 Done, 1 Ready, 13 Ready with open dependencies, 51 Blocked.** ORDER-ALIGNMENT-005 mantém HARD 004; Cancellation/Return/Refund/Exchange/Stock e gates de segurança não são promovidos por afinidade temática.

## GitHub Project / Graphify / Git Status / Autonomous Loop Resume Status

CONFIRMED: Issue #139 Open, Project Ready e Sprint não atribuído; README do Project reconciliado e verificado após reload. Validação documental: git diff --check exit 0, diff/referências revisados (0 links relativos quebrados), 79 IDs únicos/uma promoção, demais status/PENDs preservados, sem alteração em code/infra ou Sprints 1–7. Conteúdo novo sem secrets. Graphify query/explain/path usados; path dirigido ambíguo não prova ausência de dependência, verificada nas Tasks. graphify update executado com sucesso (13349 nodes / 35944 edges); parser SQL continua limitação conhecida em 44 migrations. Nenhum teste funcional requerido para este delta documental.

Persistir decisão/reconciliação com push sem force, worktree limpa e tracking verificado; então retomar automaticamente Phase 15 com frontier completo. Não pausar por PEND-LEGAL-001/002. Não executar Phase 18, deploy, cobrança real, merge main, force push, fechamento jurídico ou RELEASE READY. RELEASE NOT READY permanece.

## Histórico preservado

A [Phase 17 da Sprint 7](../../../support/evidence/testing/phase-17-sprint-07-2026-09-30.md) descreve corretamente a pausa sob a autorização então disponível; sua leitura restritiva deixa de reger engenharia após esta decisão. A [Phase 6](phase-6-decision-register.md) permanece fonte das regras anteriores. [PEND register](../pending-decisions.md), [NFR-011](../../02-requirements/non-functional-requirements.md), [ADR-005](../../03-architecture/adr/ADR-005-delivery-cost-outside-spacefit-finance.md) e Tasks afetadas referenciam esta decisão sem apagar o histórico PENDING.
