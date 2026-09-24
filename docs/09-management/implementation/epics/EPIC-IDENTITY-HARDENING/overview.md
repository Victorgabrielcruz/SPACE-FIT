# EPIC-IDENTITY-HARDENING — Identity Public Endpoint and Session Hardening

## Epic ID

`EPIC-IDENTITY-HARDENING`

## Title

Identity Public Endpoint and Session Hardening

## Status

`PARTIALLY IMPLEMENTED / BLOCKED FOR PUBLIC PRODUCTION EXPOSURE`

## Priority

`CRITICAL`

## Task Breakdown Readiness

`READY WITH OPEN DEPENDENCIES`

## Objective

Completar a proteção dos endpoints públicos sensíveis de Identity e o lifecycle de autorização/sessão, preservando a estratégia decidida de limite por IP no edge/proxy mais limite por identidade normalizada na aplicação.

## Why This Epic Exists

A Phase 11 confirmou que registro, login e sessão existem, mas nenhum endpoint público possui rate limiting confirmado. Os dois controles decididos estão ausentes; registro revela identidade existente, login pode permitir lockout direcionado e mudança de roles não revoga authorities da sessão ativa.

## Current State

`PARTIALLY IMPLEMENTED`: BCrypt, sessão JDBC server-side, CSRF, respostas genéricas de login, contador/bloqueio de conta, e-mail normalizado, method security e audit existem. A revogação após mudança administrativa efetiva de roles foi implementada e testada em `TASK-IDENTITY-HARDENING-004`, ainda em revisão. Rate limiting por IP e identidade, métricas de abuso e validação de deploy permanecem ausentes ou não validados.

## Target State

Endpoints públicos sensíveis têm proteção em camadas, concorrente e adequada a múltiplas instâncias; sessões refletem redução de privilégio conforme política autorizada; respostas, logs, CORS/CSP/cookies e observabilidade satisfazem os requisitos aplicáveis; thresholds e tecnologia são definidos somente por evidência/decisão apropriada.

## In Scope

- limiter por identidade normalizada para operações sensíveis de Identity;
- integração com capacidade de edge/proxy para limite por IP;
- proteção contra registration/login abuse e enumeração aplicável;
- lifecycle de sessão/authorities após mudanças administrativas;
- métricas, eventos de segurança, auditoria sanitizada e evidência dos controles;
- validação de comportamento concorrente, distribuído e multi-instance.

## Out of Scope

- fluxo de password recovery, coberto por EPIC-PASSWORD-RECOVERY;
- escolha arbitrária de thresholds, janela, cooldown, Redis/WAF/provider;
- CAPTCHA/Turnstile como requisito inicial;
- provisionamento geral de infraestrutura, coberto por EPIC-INFRASTRUCTURE-READINESS.

## Requirements

- NFR-004, NFR-005, NFR-007, NFR-008 e NFR-013;
- dependency de segurança para FR-011/NFR-012, sem implementar recovery aqui.

## Business Rules

BR-029–BR-031 são constraints para a integração futura com recovery; as operações atuais continuam server-authoritative.

## Use Cases

UC-009 como dependent futuro; os fluxos atuais de registro/login são superfícies confirmadas, não novos UCs criados por este Epic.

## ADRs

- ADR-006 — segurança e dependências de password recovery;
- ADR-007 — controles e evidência antes de produção.

## Security Requirements

- SEC-IDENT-001, na parte de rate limiting distribuído, enumeração, sessões e auditoria;
- a decisão explícita `edge/IP + application/identity`;
- controles implementados aqui serão validados também por EPIC-SECURITY-VALIDATION.

## Pending Decisions

- PEND-OPS-001 — thresholds/sinais operacionais; não bloqueia desenho de alto nível;
- PEND-INFRA-001 — bloqueia validação do edge e de staging;
- PEND-TECH-002 afeta a integração específica após password reset, não a correção de sessão após role change.

## Conflicts

- CONF-010 — controles de recovery e enumeração ausentes; a parte funcional fica em Password Recovery;
- CONF-009 fornece capacidade de revogação existente, não uma política já decidida para reset.

## Risks

- RISK-SEC-002–RISK-SEC-008, com foco direto em 002, 003, 004, 006, 007 e 008;
- RISK-SEC-001 como dependency do recovery.

## Technical Debt

Nenhum TD canônico é exclusivo deste Epic. TD-002 deve ser respeitado ao definir respostas públicas; TD-003 não substitui inspeção das migrations Identity.

## Dependencies

- EPIC-INFRASTRUCTURE-READINESS — `RELEASE DEPENDENCY` para edge/proxy, TLS e configuração implantada;
- EPIC-OPERATIONS-READINESS — observabilidade e resposta a abuso;
- EPIC-QUALITY-GATE — evidência executável confiável.

## Dependents

- EPIC-PASSWORD-RECOVERY — `SECURITY DEPENDENCY`;
- EPIC-SECURITY-VALIDATION — recebe controles para teste/evidência;
- Identity Public Exposure Gate.

## Release Impact

- Development: pode avançar sem thresholds inventados;
- Staging: depende de ambiente isolado;
- Production/Security/Identity Exposure: blocker direto;
- Legal/External: deploy e retenção continuam dependências externas quando aplicáveis.

## Validation Expectations

Evidência de limite por IP e identidade, normalização, concorrência, expiração/estado compartilhado quando necessário, multi-instance, não bypass por rotação de IP, não enumeração aplicável, sessão após mudança de privilégio, observabilidade e redaction em ambiente autorizado.

## Tasks

| Task | Title | Status | Main dependencies | Main blocker |
| --- | --- | --- | --- | --- |
| [TASK-IDENTITY-HARDENING-001](tasks/TASK-IDENTITY-HARDENING-001-model-public-endpoint-abuse-threats.md) | Modelar ameaças dos endpoints públicos de Identity | REVIEW | SOFT: EPIC-PASSWORD-RECOVERY; EXTERNAL: threat/operational evidence. | Nenhum para modelar; parâmetros permanecem pendentes. |
| [TASK-IDENTITY-HARDENING-002](tasks/TASK-IDENTITY-HARDENING-002-implement-identity-rate-limiter.md) | Implementar rate limiting por identidade normalizada | BLOCKED | HARD: TASK-IDENTITY-HARDENING-001; DECISION: parâmetros; RELEASE: Operations/Infrastructure. | Bloqueada para implementação concreta até parâmetros mínimos e semântica de falha autorizados. |
| [TASK-IDENTITY-HARDENING-003](tasks/TASK-IDENTITY-HARDENING-003-harden-registration-login-responses.md) | Endurecer registration e login contra enumeração e abuso | READY WITH OPEN DEPENDENCIES | SECURITY: TASK-IDENTITY-HARDENING-002; DECISION: matriz da Task 001. | Races/constraints podem iniciar; conclusão pública depende da Task 001. |
| [TASK-IDENTITY-HARDENING-004](tasks/TASK-IDENTITY-HARDENING-004-revalidate-session-authorities.md) | Revogar ou revalidar sessões após redução de privilégios | REVIEW | Nenhuma HARD; password reset é outra decisão. | Nenhum blocker para role/status atuais; ambiguidades novas devem ser registradas. |
| [TASK-IDENTITY-HARDENING-005](tasks/TASK-IDENTITY-HARDENING-005-instrument-identity-abuse-controls.md) | Instrumentar observabilidade de abuso de Identity | READY WITH OPEN DEPENDENCIES | SOFT: Tasks 002-004; RELEASE: TASK-OPERATIONS-READINESS-002. | Thresholds finais bloqueados por PEND-OPS-001; instrumentação pode iniciar. |

+## Completion Outcome

Os endpoints públicos sensíveis e as sessões atuais de Identity possuem controles implementados e testáveis; sua exposição produtiva ainda depende da validação transversal e do ambiente provisionado.
