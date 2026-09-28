# EPIC-PASSWORD-RECOVERY — Secure Password Recovery by Email Code

## Epic ID

`EPIC-PASSWORD-RECOVERY`

## Title

Secure Password Recovery by Email Code

## Status

`PLANNED / NOT IMPLEMENTED`

## Priority

`HIGH`

## Task Breakdown Readiness

`READY WITH OPEN DEPENDENCIES`

## Objective

Entregar recuperação de senha por código temporário enviado ao e-mail cadastrado, com processo server-side, resposta neutra, uso único, consumo atômico, política de senha, sessão e auditoria seguras.

## Why This Epic Exists

FR-011/ADR-006 decidiram a capacidade para o MVP, mas a Phase 11 não encontrou endpoint, modelo, persistence ou entrega. SEC-IDENT-001 permanece aberto e PEND-TECH-001–003 preservam parâmetros e integrações não decididos.

## Current State

`NOT IMPLEMENTED`: Identity já possui hashing de senha, sessão JDBC e porta capaz de invalidar sessões por principal. Não existem processo/código de recovery, endpoints, contadores, envio, testes ou evidência de execução.

## Target State

Usuário solicita recovery sem revelar existência da conta; conta elegível recebe código seguro; backend valida expiração/tentativas/uso único e troca senha atomicamente; processos substituídos seguem a política aprovada; sessão e auditoria seguem decisões; abuso distribuído é limitado e observável.

## In Scope

- lifecycle persistente de recovery e representação segura do segredo;
- solicitação, emissão/reemissão, validação e reset server-authoritative;
- resposta neutra, password policy, auditoria sanitizada e session handling;
- integração com Notification para entrega e Identity Hardening para abuse protection;
- fronteira e procedimento de suporte/admin referentes a `IDENT-A12`, somente após decisão explícita do owner;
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

- PEND-TECH-001 — parâmetros, frequência e concorrência;
- PEND-TECH-002 — revogação de sessões após reset;
- PEND-TECH-003 — provider/canal e política durável de entrega.
- PEND-SEC-002 — autoridade e limites de atuação de suporte/admin no recovery.

Todos bloqueiam detalhes de Task/implementação ou release, não a existência do Epic.

## Conflicts

- CONF-008 — baseline atual versus legacy docs;
- CONF-009 — capacidade de revogação existe, política/integração pendente;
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
| [TASK-PASSWORD-RECOVERY-001](tasks/TASK-PASSWORD-RECOVERY-001-resolve-recovery-security-decisions.md) | Preparar e registrar decisões de segurança do recovery | READY WITH OPEN DEPENDENCIES | EXTERNAL/DECISION: owner e evidência de segurança/usabilidade. | Conclusão depende de decisão autorizada; preparação pode iniciar. |
| [TASK-PASSWORD-RECOVERY-002](tasks/TASK-PASSWORD-RECOVERY-002-persist-recovery-lifecycle.md) | Persistir lifecycle seguro de password recovery | BLOCKED | HARD/DECISION: TASK-PASSWORD-RECOVERY-001 e PEND-TECH-001. | Bloqueada até estados/parâmetros/concorrência mínimos aprovados. |
| [TASK-PASSWORD-RECOVERY-003](tasks/TASK-PASSWORD-RECOVERY-003-implement-neutral-recovery-request.md) | Implementar solicitação e reenvio neutros de recovery | BLOCKED | HARD: PASSWORD-RECOVERY-002 e IDENTITY-HARDENING-002; ARCH: MESSAGING-RELIABILITY-001; DELIVER… | Bloqueada por PEND-TECH-001 e interface de limiter; provider não bloqueia mock. |
| [TASK-PASSWORD-RECOVERY-004](tasks/TASK-PASSWORD-RECOVERY-004-validate-and-consume-recovery-code.md) | Validar e consumir código de recovery atomicamente | BLOCKED | HARD: PASSWORD-RECOVERY-001/002 e IDENTITY-HARDENING-002. | Bloqueada por PEND-TECH-001. |
| [TASK-PASSWORD-RECOVERY-005](tasks/TASK-PASSWORD-RECOVERY-005-reset-password-and-handle-sessions.md) | Redefinir senha e tratar sessões em uma unidade segura | BLOCKED | HARD: PASSWORD-RECOVERY-004; DECISION: PEND-TECH-002. | Bloqueada até política e failure atomicity aprovadas. |
| [TASK-PASSWORD-RECOVERY-006](tasks/TASK-PASSWORD-RECOVERY-006-deliver-and-observe-recovery-email.md) | Entregar e observar e-mail de recovery com segurança | BLOCKED | HARD: NOTIFICATION-001/003 e MESSAGING-RELIABILITY-001; DECISION: PEND-TECH-003/010; INFRA san… | Provider real bloqueado por PEND-TECH-003; contract/mock após publication matrix. |
| [TASK-PASSWORD-RECOVERY-007](tasks/TASK-PASSWORD-RECOVERY-007-secure-support-admin-boundary.md) | Definir e aplicar fronteira segura de suporte/admin no recovery | BLOCKED | DECISION: PEND-SEC-002; INPUT: PASSWORD-RECOVERY-001–006 conforme fluxo aprovado. | Owner ainda não definiu atuação de suporte/admin; IDENT-A12 sem implementação. |

+## Completion Outcome

Um usuário pode recuperar acesso pelo fluxo decidido sem o backend revelar a conta, aceitar código inválido/reutilizado ou deixar obrigações de segurança sem estado/evidência explícitos.
