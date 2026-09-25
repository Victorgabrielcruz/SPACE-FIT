# TASK-IDENTITY-HARDENING-001 — Modelar ameaças dos endpoints públicos de Identity

## Status

DONE

## Priority

CRITICAL

## Parent Epic

EPIC-IDENTITY-HARDENING

## Objective

Inventariar endpoints sensíveis e produzir control matrix sem inventar parâmetros.

## Why

Registro/login e recovery futuro expõem hashing, banco, lockout e e-mail a abuso.

## Current State

PARTIALLY IMPLEMENTED / NOT VALIDATED; limiters e telemetria dedicada ausentes.

## Target State

Superfície, custos, bypasses, multi-instância, storage e sinais ficam rastreados a controles/testes.

## Scope

Registration, login, forgot/request/validate/reset futuros, enumeração, lockout DoS e amplificação.

## Out of Scope

Definir thresholds, escolher WAF/Redis/provider ou tornar CAPTCHA obrigatório.

## Traceability

NFR-005/007/012/013; ADR-006/007; SEC-IDENT-001; RISK-SEC-001/003/004/006/008; EPIC-IDENTITY-HARDENING.

## Likely Affected Components

AuthController, AuthenticationService, RegisterCustomerAccount, NormalizedEmail, IdentitySecurityConfiguration e migrations Identity.

## Dependencies

SOFT: EPIC-PASSWORD-RECOVERY; EXTERNAL: threat/operational evidence.

## Blocking Conditions

Nenhum para modelar; parâmetros permanecem pendentes.

## Implementation Notes

Usar decisão edge/IP + application/identity; CAPTCHA é adaptativo futuro.

## Security Considerations

Cobrir enumeração por conteúdo/status/tempo/efeitos e abuso distribuído.

## Concurrency / Idempotency Considerations

Cobrir atomicidade, expiração, storage compartilhado e multiple instances.

## Data / Migration Impact

UNVERIFIED: determinar necessidade sem escolher tecnologia.

## API Impact

POSSIBLE: inventário, sem criar contratos.

## Observability Impact

Definir sinais sem thresholds.

## Testing Expectations

Especificar cenários adversariais e concorrentes, sem executá-los.

## Acceptance Criteria

- [x] Endpoints públicos atuais/futuros classificados
- [x] Cada ameaça mapeia para controle/owner/evidência
- [x] Nenhum valor/provider vira decisão.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite e testes aplicáveis aprovados.
- [x] Migrations, contratos e segurança validados quando aplicável.
- [x] Documentação/rastreabilidade atualizadas; não houve mudança de código e o Graphify foi reconciliado com os documentos.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

[Threat model/control matrix](../../../../../05-security/identity-public-endpoint-threat-model.md) referenciado por `SEC-IDENT-001` e [evidência de execução](../../../../../../support/evidence/security/task-identity-hardening-001-2026-09-22.md).

GitHub Issue: [#111](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/111). O status ao encerrar a Phase 16 era `REVIEW`/`In review`. A revisão da Phase 17 confirmou o DoD documental desta Task; estado final `DONE`, sem fechamento de `SEC-IDENT-001` (ver [reconciliação da Sprint 1](../../../../sprints/sprint-01.md)).

## Handoff Notes

Começar por security-requirements e endpoints reais de AuthController.
