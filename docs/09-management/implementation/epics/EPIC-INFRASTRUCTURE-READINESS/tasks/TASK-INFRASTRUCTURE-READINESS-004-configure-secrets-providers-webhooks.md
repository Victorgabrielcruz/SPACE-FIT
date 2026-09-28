# TASK-INFRASTRUCTURE-READINESS-004 — Configurar secrets, providers, webhooks e dados sintéticos

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-INFRASTRUCTURE-READINESS

## Objective

Configurar integrações externas e secrets segregados por ambiente com dados de teste autorizados.

## Why

Provider accounts/webhooks/secrets e isolamento não têm evidência de staging.

## Current State

DESIGNED/PARTIAL; NOT VALIDATED.

## Target State

Staging usa credenciais próprias, callbacks/TLS corretos, rotação/least privilege e dados sintéticos.

## Scope

Secret references, Mercado Pago/email/AWS accounts, webhook URLs/verification, synthetic fixtures e config inventory. Para checkout de Order, incluir correspondência entre Public Key do storefront e backend, chave de instrução cifrada, fila/DLQ e URL HTTPS de notificação, sem registrar valores.

## Out of Scope

Validar comportamento oficial ou jornada de checkout (`PAYMENT-CHECKOUT-002/003`), usar produção ou documentar secret values. A configuração não registra `MercadoPagoCheckoutAvailability` por si só.

## Traceability

NFR-003/005/007-010/013; ADR-002/004/006/007; PEND-TECH-003/005/010; PEND-DATA-001; RISK-SEC-003-006/008; RISK-DATA-001.

## Likely Affected Components

application profiles/env refs; secret manager; provider consoles/config; webhook/email/messaging.

## Dependencies

HARD: INFRASTRUCTURE-READINESS-002; EXTERNAL: provider accounts/contracts. `REFUND-001` é entrada somente para configuração específica de Refund, não para credenciais/webhook/filas da cobrança original de Order; `PEND-TECH-005` não bloqueia a configuração desse checkout.

## Blocking Conditions

Blocked por environment/provider access and pending provider validation.

## Implementation Notes

Report only references/presence, never secret values.

## Security Considerations

Least privilege, rotation, segregation, TLS, authenticity, no real customer data.

## Concurrency / Idempotency Considerations

Webhook duplicate/retry settings aligned with application controls.

## Data / Migration Impact

POSSIBLE synthetic data provisioning; no production copy without approved privacy process.

## API Impact

POSSIBLE callback URL configuration only.

## Observability Impact

Provider delivery/error/quota signals with redaction.

## Testing Expectations

Config validation, secret scan, connectivity, webhook/email/messaging smoke.

## Acceptance Criteria

- [ ] Credentials are environment-scoped and not in repository.
- [ ] Callbacks/providers use staging resources/data.
- [ ] Access/rotation/ownership is recorded.
- [ ] Connectivity evidence reveals no secrets.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Redacted config inventory and smoke results.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.
