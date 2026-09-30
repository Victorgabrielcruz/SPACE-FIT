# TASK-ORDER-ALIGNMENT-004 — Registrar aceite versionado da entrega externa

## Status

DONE

## Priority

HIGH

## Parent Epic

EPIC-ORDER-ALIGNMENT

## Objective

Persistir policy version e acceptedAt sem calcular logística.

## Why

FR-003 exige aceite; estado atual não prova versão/instante.

## Current State

CONFIRMED — implementação validada na Sprint 8.

## Target State

Todo DELIVERY registra aceite server-side da versão apresentada.

## Scope

Policy id/version, checkout command/API, persistence, audit e client presentation.

## Out of Scope

Definir conteúdo jurídico definitivo, frete, carrier ou novas responsabilidades. Texto provisório versionável para homologação está autorizado pelo owner.

## Traceability

FR-003; NFR-004/005/008/011/013; BR-024; UC-002; ADR-005; PEND-LEGAL-001/002; RISK-LEGAL-001.

## Likely Affected Components

CheckoutController/OrderCheckoutApplicationService; order persistence/migration; storefront UI/docs.

## Dependencies

SOFT: ORDER-ALIGNMENT-003 (DONE). EXTERNAL/RELEASE: validação jurídica definitiva, sem bloquear engenharia/homologação/AC/DoD.

## Blocking Conditions

Nenhum blocker técnico atual. [Owner decidiu em 2026-09-30](../../../../decisions/owner-legal-engineering-decision-2026-09-30.md) autorizar baseline e texto provisório versionável para implementação/homologação integral. PEND-LEGAL-001 permanece PENDING / RELEASE GATE, non-blocking para engenharia; negócio de PEND-LEGAL-002 DECIDED, redação jurídica PENDING / RELEASE GATE. Histórica dependência aberta foi reconciliada; não significa validação jurídica ou release.

## Implementation Notes

Usar conteúdo provisório versionável dentro da baseline autorizada, identificado como homologação quando apropriado; não rotular como juridicamente validado. Substituição futura preserva evidência do conteúdo/versão aceitos. Não inventar política adicional.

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

- [x] DELIVERY exige aceite válido
- [x] Version/time server-controlled e immutable
- [x] Conteúdo segue governança do owner: baseline/texto provisório autorizados para homologação, versionáveis e substituíveis; validação jurídica definitiva permanece release gate.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite e testes aplicáveis aprovados.
- [x] Migrations, contratos e segurança validados quando aplicável.
- [x] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Migration/API/E2E tests e policy-version docs.

## Handoff Notes

Legal review é release gate, não decisão de engenharia.

## Evidence

[Sprint 8 / implementação e validação](../../../../../../support/evidence/testing/task-order-alignment-004-2026-09-30.md). 632 testes backend PASS; API/PostgreSQL/concorrência/audit/replay e storefront validados. Conteúdo provisório, jurídico apenas release gate.
