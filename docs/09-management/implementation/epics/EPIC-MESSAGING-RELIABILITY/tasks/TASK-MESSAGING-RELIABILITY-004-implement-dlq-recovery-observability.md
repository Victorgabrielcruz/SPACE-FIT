# TASK-MESSAGING-RELIABILITY-004 — Implementar DLQ, recovery e observabilidade por publicação

## Status

BLOCKED

## Priority

HIGH

## Parent Epic

EPIC-MESSAGING-RELIABILITY

## Objective

Tornar falhas permanentes/temporárias detectáveis e recuperáveis conforme matriz.

## Why

DLQs/IaC existem para subset, mas provisioning e thresholds não são comprovados.

## Current State

PARTIALLY IMPLEMENTED / NOT OPERATIONALLY VALIDATED.

## Target State

Cada publicação crítica tem retry/DLQ/recovery owner, métricas e runbook verificáveis.

## Scope

Config de transport, DLQ policies, reprocessing safety, metrics/logs, runbook hooks.

## Out of Scope

Provisionar toda AWS, inventar thresholds ou reprocessar produção sem autorização.

## Traceability

NFR-003/004/007/013; ADR-004/007; PEND-TECH-010/PEND-OPS-001; RISK-OPS-001/RISK-ARCH-001.

## Likely Affected Components

MessagingProperties, AwsSqsMessagePoller, AwsSnsMessageTransport, infra/aws/spacefit-messaging.yaml, monitoring/runbook.

## Dependencies

HARD: MESSAGING-RELIABILITY-001/003; INFRASTRUCTURE-READINESS; OPERATIONS-READINESS.

## Blocking Conditions

Bloqueada para validation real até staging/provisioning e PEND-OPS-001; implementação versionada após matriz.

## Implementation Notes

Reprocessamento deve preservar idempotency e authorized target.

## Security Considerations

Redact payloads; restrict DLQ/replay permissions.

## Concurrency / Idempotency Considerations

Replay and out-of-order behavior explicit per publication.

## Data / Migration Impact

POSSIBLE: delivery/retry state; IaC/config impact REQUIRED but functional infra belongs EPIC-INFRASTRUCTURE-READINESS.

## API Impact

NONE.

## Observability Impact

É foco: depth, age, retries, failures and recovery outcome.

## Testing Expectations

Local fake + authorized staging, retry/DLQ/replay/failure tests.

## Acceptance Criteria

- [ ] Falhas chegam ao destino aprovado
- [ ] Recovery não duplica efeitos
- [ ] Métricas identificam aging
- [ ] Runbook descreve operação autorizada.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Tests, IaC/config diff and staging evidence when available.

## Handoff Notes

Thresholds remain PEND-OPS-001.
