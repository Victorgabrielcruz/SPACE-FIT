# TASK-SECURITY-VALIDATION-005 — Validar autenticidade, replay e ordering de webhooks

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-SECURITY-VALIDATION

## Objective

Demonstrar que webhook forged/replayed/duplicated/out-of-order não altera indevidamente estado financeiro.

## Why

Webhook é trust boundary crítico e comportamento oficial do provider ainda requer validação.

## Current State

PARTIALLY IMPLEMENTED/NOT RELEASE VALIDATED.

## Target State

Verificação oficial, inbox/dedup e state guards resistem aos cenários definidos.

## Scope

Forgery, invalid signature, replay, duplicate, out-of-order, stale status, retry e provider query/reconciliation.

## Out of Scope

Inventar algoritmo/provider contract ou atacar endpoint produtivo.

## Traceability

FR-003/007/012; NFR-001/004/005/007/013; BR-010-012/024/025; UC-002/007; ADR-002/004; PEND-TECH-005/006; CONF-003/004; SEC-WO-001; RISK-FIN-002/003; RISK-SEC-006.

## Likely Affected Components

MercadoPagoWebhookController; WebhookInbox/Repository; PaymentResultApplicationService; reconciliation.

## Dependencies

HARD: REFUND-001/006, MESSAGING-RELIABILITY-003/005, INFRASTRUCTURE-READINESS-004/005.

## Blocking Conditions

Blocked até contrato oficial validado, secrets/config e ambiente autorizado.

## Implementation Notes

Test vectors devem derivar da documentação oficial vigente.

## Security Considerations

Secret-safe fixtures; invalid webhook causes zero financial mutation.

## Concurrency / Idempotency Considerations

Duplicate/out-of-order/replay/refund×webhook.

## Data / Migration Impact

NONE além de inbox fixtures.

## API Impact

NONE; valida webhook real documentado.

## Observability Impact

Invalid/replay/duplicate metrics sem payload sensível.

## Testing Expectations

Adversarial, integration, concurrency, replay e reconciliation.

## Acceptance Criteria

- [ ] Forgery não altera estado.
- [ ] Replay/duplicate produzem efeito único.
- [ ] Out-of-order respeita guards/reconciliation.
- [ ] Evidência usa contrato oficial validado.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Test suite, official-source record e execution report.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

