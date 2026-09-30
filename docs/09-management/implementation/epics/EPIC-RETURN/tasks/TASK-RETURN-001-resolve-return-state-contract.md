# TASK-RETURN-001 — Resolver contrato de estados, atores e inspeção de Return

## Status

READY WITH OPEN DEPENDENCIES

## Priority

CRITICAL

## Parent Epic

EPIC-RETURN

## Objective

Obter e registrar a decisão que falta para estados, atores, motivos, inspeção e resolução de Return.

## Why

PEND-TECH-007 bloqueia modelagem segura; inferir enumerações criaria regra de negócio.

## Current State

PENDING/CONFLICTING: capacidade aprovada, detalhes necessários ainda não decididos.

## Target State

Decisão canônica registrada, documentos e rastreabilidade alinhados, sem automatizar logística reversa.

## Scope

Preparar opções/evidência, decisão do owner, atualização de PEND/BR/UC/ADR/docs afetados.

## Out of Scope

Implementação, migrations, API, logística reversa ou decisão jurídica.

## Traceability

FR-004/005/008/010/013; BR-013-019/023/026/027; UC-004/005/008/010; ADR-003; PEND-TECH-007; PEND-LEGAL-001/002; CONF-007; RISK-LEGAL-001.

## Likely Affected Components

Documentos canônicos de Return, decisões, API/data model planejados.

## Dependencies

DECISION: owner e validação legal externa para release; ORDER-ALIGNMENT informa `DELIVERED`/`deliveredAt`.

## Blocking Conditions

Implementação subsequente bloqueada até PEND-TECH-007 ser decidida.

## Implementation Notes

Separar request, physical receipt, inspection, financial resolution, Refund, stock e Exchange.

## Security Considerations

Definir atores/autoridades; não aceitar mass assignment de resultado.

## Concurrency / Idempotency Considerations

A decisão deve identificar invariantes de quantidade/transição, sem escolher lock prematuramente.

## Data / Migration Impact

NONE nesta Task.

## API Impact

NONE nesta Task.

## Observability Impact

Definir eventos auditáveis esperados, sem thresholds.

## Testing Expectations

Review de consistência e traceability.

## Acceptance Criteria

- [ ] PEND-TECH-007 possui decisão autorizada ou permanece explicitamente aberto.
- [ ] Estados/atores/transições e inspeção são não ambíguos.
- [ ] Logística reversa automática continua fora do MVP.
- [ ] Docs canônicos não conflitam.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Registro de decisão aprovado e diff documental rastreável.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

## Legal Gate Reconciliation — 2026-09-30

[Owner decision](../../../../decisions/owner-legal-engineering-decision-2026-09-30.md): PEND-LEGAL-001 remains PENDING / RELEASE GATE, NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION; PEND-LEGAL-002 business/product DECIDED, contractual validation PENDING / RELEASE GATE. Baseline and versioned provisional content authorize technical AC/DoD. All other HARD/TECH/SEC/INFRA/DATA/OPS blockers remain; this note does not promote this Task/Epic or authorize commercial operation.
