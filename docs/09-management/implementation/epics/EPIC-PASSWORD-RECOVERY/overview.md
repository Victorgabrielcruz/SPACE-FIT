# EPIC-PASSWORD-RECOVERY — Secure Password Recovery by Email Code

## Epic ID

`EPIC-PASSWORD-RECOVERY`

## Title

Secure Password Recovery by Email Code

## Status

`PARTIALLY IMPLEMENTED — isolated lifecycle; public/integration flow pending`

## Priority

`HIGH`

## Task Breakdown Readiness

`READY WITH OPEN DEPENDENCIES`

## Objective

Entregar recuperação de senha por código temporário enviado ao e-mail cadastrado, com processo server-side, resposta neutra, uso único, consumo atômico, política de senha, sessão e auditoria seguras.

## Why This Epic Exists

FR-011/ADR-006 decidiram a capacidade para o MVP, mas a Phase 11 não encontrou endpoint, modelo, persistence ou entrega. SEC-IDENT-001 permanece aberto; PEND-TECH-001 está parcialmente decidido, PEND-TECH-002 DECIDED e PEND-TECH-003 mantém integração pendente, sem implementação de recovery.

## Current State

`NOT IMPLEMENTED`: Identity já possui hashing de senha, sessão JDBC e porta capaz de invalidar sessões por principal. Não existem processo/código de recovery, endpoints, contadores, envio, testes ou evidência de execução.

## Target State

Usuário solicita recovery sem revelar existência da conta; conta elegível recebe código seguro; backend valida expiração/tentativas/uso único e troca senha atomicamente; processos substituídos seguem a política aprovada; sessão e auditoria seguem decisões; abuso distribuído é limitado e observável.

## In Scope

- lifecycle persistente de recovery e representação segura do segredo;
- solicitação, emissão/reemissão, validação e reset server-authoritative;
- resposta neutra, password policy, auditoria sanitizada e session handling;
- integração com Notification para entrega e Identity Hardening para abuse protection;
- fronteira de suporte somente orientativo referente a `IDENT-A12`, conforme [decisão explícita do owner](../../../decisions/owner-recovery-support-policy-2026-11-06.md); procedimento/evidência efetivos ainda exigidos;
- comportamento concorrente e idempotente.

## Out of Scope

- inventar dígitos/alfabeto, TTL, attempts, cooldown ou thresholds;
- escolher provider de e-mail sem PEND-TECH-003;
- CAPTCHA obrigatório;
- gestão geral de contas/sessões não relacionada ao recovery.

## Requirements

- FR-011;
- NFR-001, NFR-002, NFR-004, NFR-005, NFR-007, NFR-008, NFR-012 e NFR-013.

## Business Rules

- BR-029–BR-031.

## Use Cases

- UC-009.

## ADRs

- ADR-006;
- ADR-004 para entrega durável quando aplicável;
- ADR-007 para gate de produção.

## Security Requirements

- SEC-IDENT-001 integralmente;
- controles de EPIC-IDENTITY-HARDENING;
- validação/evidência por EPIC-SECURITY-VALIDATION.

## Pending Decisions

- PEND-TECH-001 — [formato/validade/orçamento e processo único/substituição aprovados parcialmente em 2026-11-06](../../../decisions/owner-recovery-code-policy-2026-11-06.md); quota/intervalo por identidade, substituição após expiração/esgotamento e falha segura também aprovados; edge/IP ainda pendente, sem runtime/prova concorrente;
- PEND-TECH-002 — DECIDED em 2026-11-05: todas as sessões invalidadas e login normal; implementação/prova pendentes conforme [decisão](../../../decisions/owner-recovery-session-policy-2026-11-05.md);
- PEND-TECH-003 — provider/canal e política durável de entrega.
- PEND-SEC-002 — DECIDED em 2026-11-06: suporte apenas orienta; procedimento e validação pendentes, sem fluxo administrativo de recovery.

PEND-TECH-001/003 mantêm seus bloqueios próprios; PEND-TECH-002 e PEND-SEC-002 estão DECIDED, com integração/procedimento/validação pendentes. O owner [liberou a dependência do lifecycle isolado002](../../../decisions/owner-recovery-code-policy-2026-11-06.md) pelas políticas aplicáveis já aprovadas, sem exigir conclusão integral de001/PEND001. Não libera endpoints, e-mail, reset ou exposição produtiva; AGENT-15 verificou entrada e002 está READY para Sprint15. Nenhuma decisão demonstra runtime ou libera o Epic.

## Conflicts

- CONF-008 — baseline atual versus legacy docs;
- CONF-009 — capacidade de revogação existe e política decidida; integração/validação pendentes;
- CONF-010 — controles de segurança exigidos e fluxo ausente.

## Risks

- RISK-SEC-001;
- RISK-SEC-002–004 e RISK-SEC-008 conforme sessão, abuso e logs.

## Technical Debt

TD-002 pode afetar o contrato de respostas públicas neutras. TD-003 exige inspeção direta de qualquer futura migration; não cria escopo funcional.

## Dependencies

- EPIC-IDENTITY-HARDENING — `SECURITY DEPENDENCY`;
- EPIC-NOTIFICATION — `HARD DEPENDENCY` para entrega real;
- EPIC-MESSAGING-RELIABILITY — dependency da política durável escolhida;
- EPIC-INFRASTRUCTURE-READINESS e EPIC-OPERATIONS-READINESS — release/observability dependencies.

## Dependents

- EPIC-SECURITY-VALIDATION;
- Identity recovery release gate.

## Release Impact

- Development: partes independentes podem ser detalhadas com blockers explícitos;
- Staging: requer provider/sandbox e ambiente autorizado;
- Production/Security/Identity Exposure: bloqueado até SEC-IDENT-001 e dependências;
- Legal/External: provider e privacy/retention são dependências externas.

## Validation Expectations

Threat model e testes de enumeração, brute force, replay, reemissão, expiração, single-use, concorrência, rate-limit bypass, multi-instance, password policy, sessão, auditoria/redaction e entrega tardia/duplicada, com evidência preservada.

## Tasks

| Task | Title | Status | Main dependencies | Main blocker |
| --- | --- | --- | --- | --- |
| [TASK-PASSWORD-RECOVERY-001](tasks/TASK-PASSWORD-RECOVERY-001-resolve-recovery-security-decisions.md) | Preparar e registrar decisões de segurança do recovery | READY WITH OPEN DEPENDENCIES | DECISION: PEND-TECH-001 parcialmente decidido; 002 DECIDED. | Edge/IP de 001 ainda exige decisão; aprovações por identidade preservadas, sem runtime. |
| [TASK-PASSWORD-RECOVERY-002](tasks/TASK-PASSWORD-RECOVERY-002-persist-recovery-lifecycle.md) | Persistir lifecycle seguro de password recovery | DONE | DECISION SATISFIED: políticas do lifecycle isolado; recorte owner2026-11-06. | AGENT-15: entrada verificada e Sprint15; lifecycle isolado apenas, sem endpoints/e-mail/reset/exposição. 001/PENDIP abertos. |
| [TASK-PASSWORD-RECOVERY-003](tasks/TASK-PASSWORD-RECOVERY-003-implement-neutral-recovery-request.md) | Implementar solicitação e reenvio neutros de recovery | BLOCKED | HARD: PASSWORD-RECOVERY-002 e IDENTITY-HARDENING-002; ARCH: MESSAGING-RELIABILITY-001; DELIVER… | HARDs e edge/IP de PEND-TECH-001 aberto; provider não bloqueia mock. |
| [TASK-PASSWORD-RECOVERY-004](tasks/TASK-PASSWORD-RECOVERY-004-validate-and-consume-recovery-code.md) | Validar e consumir código de recovery atomicamente | BLOCKED | HARD: PASSWORD-RECOVERY-001/002 e IDENTITY-HARDENING-002. | HARDs e edge/IP de PEND-TECH-001 aberto. |
| [TASK-PASSWORD-RECOVERY-005](tasks/TASK-PASSWORD-RECOVERY-005-reset-password-and-handle-sessions.md) | Redefinir senha e tratar sessões em uma unidade segura | BLOCKED | HARD: PASSWORD-RECOVERY-004; PEND-TECH-002 DECIDED. | HARD 004 aberto; implementação e prova de revogação segura pendentes. |
| [TASK-PASSWORD-RECOVERY-006](tasks/TASK-PASSWORD-RECOVERY-006-deliver-and-observe-recovery-email.md) | Entregar e observar e-mail de recovery com segurança | BLOCKED | HARD: NOTIFICATION-001/003 e MESSAGING-RELIABILITY-001; DECISION: PEND-TECH-003/010; INFRA san… | Provider real bloqueado por PEND-TECH-003; contract/mock após publication matrix. |
| [TASK-PASSWORD-RECOVERY-007](tasks/TASK-PASSWORD-RECOVERY-007-secure-support-admin-boundary.md) | Definir e aplicar fronteira segura de suporte/admin no recovery | BLOCKED | DECISION SATISFIED: PEND-SEC-002; INPUT: fluxo público001–006. | Fluxo público integrado/procedimento/testes ausentes; IDENT-A12 aberto. |

+## Completion Outcome

Um usuário pode recuperar acesso pelo fluxo decidido sem o backend revelar a conta, aceitar código inválido/reutilizado ou deixar obrigações de segurança sem estado/evidência explícitos.

## Phase15 — lifecycle isolado, 2026-11-06

AGENT-15 conferiu a decisão focal e dependências aplicáveis; somente002 BLOCKED→READY, committed na [Sprint15](../../../sprints/sprint-15.md). Nenhum AC/DoD ou implementação satisfeito por readiness. Endpoint, entrega, reset e exposição permanecem excluídos; 001/PENDIP e gates permanecem abertos.


## Sprint15 — lifecycle isolado em review

002 entrega domínio/persistência/constraints e controles locais de código/processo/quota/consumo no recorte aprovado;681/169backend PASS,com propriedade efêmera de teste documentada. Não entrega request/validação públicos,email/reset/sessões ou suporte. Epic continua parcial e SEC-IDENT001 bloqueante;001/PENDIP abertos. [Evidência](../../../../../support/evidence/testing/sprint-15-recovery-lifecycle.md).

## Phase17 da Sprint15 — estado técnico local

002 DONE no lifecycle isolado (1/7 do Epic); demais Tasks mantêm status e Epic permanece parcial. [Review](../../../../../support/evidence/testing/phase-17-sprint-15-2026-11-06.md). Sem endpoints/email/reset/sessões/IP nem gate SEC-IDENT-001 fechado. Decisão de suporte007 consolidada separadamente não é implementação/procedimento validado. BUG-TEST-001 OPEN; remoto não verificado e RELEASE NOT READY.
