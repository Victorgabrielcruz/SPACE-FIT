# TASK-EXCHANGE-001 — Persistir Exchange autorizado a partir de Return

## Status

BLOCKED

## Priority

HIGH

## Parent Epic

EPIC-EXCHANGE

## Objective

Criar processo Exchange persistente, separado, vinculado a Return elegível e autorizado.

## Why

FR-006/UC-006 estão aprovados e não implementados.

## Current State

NOT IMPLEMENTED.

## Target State

Exchange possui identidade, itens, estados e autorização próprios, sem ser Refund ou simples flag de Return.

## Scope

Domain/persistence, migration, criação autorizada, vínculo causal e consulta.

## Out of Scope

Reserva/fulfillment de estoque, Refund ou logística reversa.

## Traceability

FR-006; NFR-001-007/011/013; BR-020-022; UC-006; ADR-003/004; PEND-TECH-007; CONF-007; TD-002/003; RISK-LEGAL-001.

## Likely Affected Components

Novo domínio/persistência/API Exchange; Return query/event; Flyway.

## Dependencies

HARD: RETURN-004/005; DECISION: PEND-TECH-007; EXTERNAL RELEASE: PEND-LEGAL-001/002.

## Blocking Conditions

Blocked até elegibilidade/resolução de Return estarem decididas e implementadas.

## Implementation Notes

Exchange não implica Refund; manter processo vinculado e separado.

## Security Considerations

Authorization/ownership, anti-mass-assignment e audit.

## Concurrency / Idempotency Considerations

Uma autorização lógica não pode criar múltiplos Exchanges.

## Data / Migration Impact

REQUIRED.

## API Impact

REQUIRED conforme contrato aprovado.

## Observability Impact

Audit de criação/autorização e correlação Return.

## Testing Expectations

Domain, persistence, migration, API, authorization e duplicate creation.

## Acceptance Criteria

- [ ] Exchange só nasce de Return elegível/autorizado.
- [ ] Duplicatas são impedidas.
- [ ] Ownership e roles são aplicados server-side.
- [ ] Dados preservam vínculo sem fundir processos.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Migrations e testes domain/API/security.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

## Legal Gate Reconciliation — 2026-09-30

[Owner decision](../../../../decisions/owner-legal-engineering-decision-2026-09-30.md): PEND-LEGAL-001 remains PENDING / RELEASE GATE, NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION; PEND-LEGAL-002 business/product DECIDED, contractual validation PENDING / RELEASE GATE. Baseline and versioned provisional content authorize technical AC/DoD. All other HARD/TECH/SEC/INFRA/DATA/OPS blockers remain; this note does not promote this Task/Epic or authorize commercial operation.
