# TASK-NOTIFICATION-001 — Estabelecer boundary e contratos canônicos de Notification

## Status

READY WITH OPEN DEPENDENCIES

## Priority

HIGH

## Parent Epic

EPIC-NOTIFICATION

## Objective

Definir o menor módulo/ports/data necessários para recovery, pós-venda e contato sem usar o draft como decisão.

## Why

Capability target não existe; draft histórico é apenas referência.

## Current State

NOT IMPLEMENTED FOR TARGET FLOWS.

## Target State

Boundary, commands/events, owners, minimal payloads e delivery result are canonical and conform ADR-004.

## Scope

Module API, producer contracts, data classification, ownership, failure semantics and docs.

## Out of Scope

Choose provider, copy draft wholesale, implement Reporting or make Notification authority.

## Traceability

FR-009/010/011; NFR-001/003/004/005/008/013; UC-008/009; ADR-004/006; PEND-TECH-003/010; CONF-011; RISK-ARCH-001; EPIC-NOTIFICATION.

## Likely Affected Components

docs architecture/events/API; messaging ports; future com.spacefit.notification; support draft only as reference.

## Dependencies

DECISION: MESSAGING-RELIABILITY-001/PEND-TECH-010; provider PEND-TECH-003.

## Blocking Conditions

`PEND-TECH-010` decidiu Notification interno via Registry e envio a provedor externo por publicação distinta/outbox. `MESSAGING-RELIABILITY-001` está DONE, mas `PEND-TECH-003` continua aberto para provider/canal/política de recovery; contrato final e DoD continuam condicionados. O status permanece `READY WITH OPEN DEPENDENCIES`.

## Implementation Notes

Delivery failure never reverses business truth; contact projection has explicit owner.

## Security Considerations

Minimize recovery codes/contact data; authorize contact access.

## Concurrency / Idempotency Considerations

Idempotency identity per notification and duplicate producer events.

## Data / Migration Impact

POSSIBLE: delivery attempt/result persistence; retention pending PEND-DATA-001.

## API Impact

POSSIBLE for operational contact; internal API REQUIRED.

## Observability Impact

Define outcomes/latency/age without thresholds.

## Testing Expectations

Architecture contract, module boundary and payload privacy tests.

## Acceptance Criteria

- [ ] Boundary owner and dependencies explicit
- [ ] Payloads contain minimum data
- [ ] Failure semantics preserve business truth
- [ ] Draft is not promoted silently.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Approved module/event contract and data classification.

## Handoff Notes

Start from FR-009/010 and ADR-004; not from the draft.

