# TASK-IDENTITY-HARDENING-005 — Instrumentar observabilidade de abuso de Identity

## Status

READY WITH OPEN DEPENDENCIES

## Priority

HIGH

## Parent Epic

EPIC-IDENTITY-HARDENING

## Objective

Expor sinais seguros para registration, login, limiter e recovery sem PII/secrets.

## Why

Não há métricas dedicadas de abuso, rejeição ou bypass.

## Current State

NOT IMPLEMENTED para abuse monitoring; audit geral parcial.

## Target State

Operações emitem métricas/eventos correlacionáveis e úteis a alertas futuros.

## Scope

Counters, outcomes, latency/cost, correlation, audit redaction e monitoring integration.

## Out of Scope

Definir thresholds/alertas finais, registrar e-mail/código/senha ou criar dashboard completo.

## Traceability

NFR-004/007/008/013; SEC-IDENT-001; PEND-OPS-001; RISK-SEC-003/008; EPIC-IDENTITY-HARDENING.

## Likely Affected Components

Identity application/security; AuditApplicationService; metrics/logging config; docs/08-operations/monitoring.md.

## Dependencies

SOFT: Tasks 002-004; RELEASE: TASK-OPERATIONS-READINESS-002.

## Blocking Conditions

Threshold final está fora do escopo/AC. Permanecem limiter e recovery sem implementação para AC cada operação tem outcome; instrumentar só registration/login seria parcial. Não converter SOFT em novo HARD; preservar dependência de cobertura integral.

## Implementation Notes

Usar agregados/pseudônimos somente se policy permitir.

## Security Considerations

Nunca logar password, recovery code, token, cookie ou e-mail bruto.

## Concurrency / Idempotency Considerations

Evitar double counting distribuído.

## Data / Migration Impact

POSSIBLE conforme retention; PEND-DATA-001 bloqueia política final.

## API Impact

NONE.

## Observability Impact

É o foco da Task.

## Testing Expectations

Unit/integration de emissão/redaction e validação autorizada.

## Acceptance Criteria

- [ ] Cada operação tem outcome observável
- [ ] Eventos não contêm segredo/PII desnecessária
- [ ] Sinais são consumíveis sem threshold inventado.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Testes de redaction e amostras sanitizadas.

## Handoff Notes

Separar instrumentação de thresholds/alerts de Operations.


## Reavaliação do backlog — 2026-10-27

Classificação E/G. Threshold final está fora do escopo/AC. Permanecem limiter e recovery sem implementação para AC cada operação tem outcome; instrumentar só registration/login seria parcial. Não converter SOFT em novo HARD; preservar dependência de cobertura integral. [Checkpoint e evidência](../../../../../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md). Escopo, AC e DoD preservados; nenhuma Sprint atribuída e nenhuma implementação realizada.
