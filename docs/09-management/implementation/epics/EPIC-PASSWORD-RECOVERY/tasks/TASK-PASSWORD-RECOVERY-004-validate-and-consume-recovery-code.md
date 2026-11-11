# TASK-PASSWORD-RECOVERY-004 — Validar e consumir código de recovery atomicamente

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-PASSWORD-RECOVERY

## Objective

Implementar validação server-side com expiração, attempts, replay protection e single-use.

## Why

SEC-IDENT-001 exige contador persistente e consumo concorrente seguro.

## Current State

NOT IMPLEMENTED.

## Target State

Somente processo ativo avança; falhas atualizam estado conforme policy; no máximo um consumo.

## Scope

Validation boundary, secure compare, counters, locks/constraints, audit e erro neutro.

## Out of Scope

Trocar senha, revogar sessões, escolher attempts/TTL ou expor estado.

## Traceability

FR-011; NFR-001/002/005/012/013; BR-030/031; UC-009; ADR-006; SEC-IDENT-001; PEND-TECH-001; RISK-SEC-001.

## Likely Affected Components

Recovery domain/application/persistence/API; rate limiter.

## Dependencies

HARD: PASSWORD-RECOVERY-001/002 e IDENTITY-HARDENING-002.

## Blocking Conditions

Recovery002 DONE técnico local; BLOCKED pelos HARDs PASSWORD-RECOVERY-001 e IDENTITY-HARDENING-002 e pelo edge/IP ainda aberto em PEND-TECH-001; quota por identidade, substituição após expiração/esgotamento e falha segura estão aprovadas parcialmente. Formato/validade/orçamento e processo único/substituição aprovados parcialmente não satisfazem essas dependências.

## Implementation Notes

Não inventar endpoint separado nem algoritmo; seguir boundary autorizado e [decisão parcial do código](../../../../decisions/owner-recovery-code-policy-2026-11-06.md). Provar contador persistente compartilhado, inutilização na quinta falha, expiração e ausência de renovação do orçamento na validade original, sem bloqueio indefinido da conta. Validar somente código mais recente; concorrência não permite processos paralelos e reenvio não reativa consumido/esgotado, conforme mesma decisão. Se controle autoritativo estiver indisponível, não autorizar validação/reset por fallback ilimitado nem comunicar sucesso de reset sem resultado seguro; manter neutralidade pública.

## Security Considerations

Brute force, replay, timing, mass assignment e redaction.

## Concurrency / Idempotency Considerations

Validation×validation e validation×resend determinísticos.

## Data / Migration Impact

REQUIRED via lifecycle; migration adicional só se desenho exigir.

## API Impact

REQUIRED se contrato separar validation de reset; confirmar antes.

## Observability Impact

Attempts/outcomes sem secret.

## Testing Expectations

Unit, persistence, API, concurrency, brute-force/rate-limit.

## Acceptance Criteria

- [ ] Expirado/esgotado/usado é rejeitado
- [ ] Uso concorrente gera no máximo um sucesso
- [ ] Secret não aparece indevidamente.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Concurrency/security tests e audit sanitizado.

## Handoff Notes

Se endpoint separado não estiver definido, não o inventar.


## Phase17 da Sprint15 — predecessor satisfeito

Recovery002 DONE técnico local; validação/consumo do lifecycle interno não entrega este fluxo público. Permanecem os demais HARDs/edge-IP e AC/DoD; BLOCKED, sem Sprint futura atribuída. [Review](../../../../../../support/evidence/testing/phase-17-sprint-15-2026-11-06.md).
