# TASK-ORDER-ALIGNMENT-004 — Registrar aceite versionado da entrega externa

## Status

READY WITH OPEN DEPENDENCIES

## Priority

HIGH

## Parent Epic

EPIC-ORDER-ALIGNMENT

## Objective

Persistir policy version e acceptedAt sem calcular logística.

## Why

FR-003 exige aceite; estado atual não prova versão/instante.

## Current State

NOT IMPLEMENTED / CONFLICTING.

## Target State

Todo DELIVERY registra aceite server-side da versão apresentada.

## Scope

Policy id/version, checkout command/API, persistence, audit e client presentation.

## Out of Scope

Definir texto legal, frete, carrier ou responsabilidade.

## Traceability

FR-003; NFR-004/005/008/011/013; BR-024; UC-002; ADR-005; PEND-LEGAL-001/002; RISK-LEGAL-001.

## Likely Affected Components

CheckoutController/OrderCheckoutApplicationService; order persistence/migration; storefront UI/docs.

## Dependencies

EXTERNAL/RELEASE: legal validation; SOFT: ORDER-ALIGNMENT-003.

## Blocking Conditions

Engineering pode registrar versão; conteúdo/release bloqueados pelos PENDs legais.

## Implementation Notes

Não embutir texto não aprovado como decisão.

## Security Considerations

Impedir forge de version/time; minimizar dados.

## Concurrency / Idempotency Considerations

Retry não cria aceites contraditórios.

## Data / Migration Impact

REQUIRED: additive fields/history.

## API Impact

REQUIRED: acceptance/version.

## Observability Impact

Audit version/order sem PII extra.

## Testing Expectations

API validation, persistence/history, replay e frontend.

## Acceptance Criteria

- [ ] DELIVERY exige aceite válido
- [ ] Version/time server-controlled e immutable
- [ ] Conteúdo segue governança externa.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Migration/API/E2E tests e policy-version docs.

## Handoff Notes

Legal review é release gate, não decisão de engenharia.

