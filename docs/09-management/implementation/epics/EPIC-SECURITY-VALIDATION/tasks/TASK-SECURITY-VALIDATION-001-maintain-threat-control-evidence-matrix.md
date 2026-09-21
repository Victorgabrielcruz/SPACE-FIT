# TASK-SECURITY-VALIDATION-001 — Manter matriz threat → control → evidence

## Status

READY

## Priority

CRITICAL

## Parent Epic

EPIC-SECURITY-VALIDATION

## Objective

Consolidar a matriz executável de threats, requisitos, controles, Tasks, testes, evidências e risco residual.

## Why

SEC-WO-001 e SEC-IDENT-001 permanecem OPEN; validação não pode depender de inferência ou teste funcional isolado.

## Current State

PARTIALLY IMPLEMENTED: requirements/work orders existem, mas controles futuros e evidências ainda não estão ligados às Tasks.

## Target State

Cada critério dos work orders aponta para controle proprietário, Task de implementação, validação autorizada e evidência esperada.

## Scope

Atualizar matriz/documentação de segurança e critérios de gate; preservar status separados SPECIFIED/IMPLEMENTED/TESTED/VALIDATED.

## Out of Scope

Implementar controles, executar ataques, fechar work orders ou aceitar risco.

## Traceability

NFR-001-008/010/012/013; ADR-002-004/006/007; SEC-WO-001; SEC-IDENT-001; PEND-SEC-001; CONF-010/011; RISK-FIN-001-006; RISK-SEC-001-008; RISK-ARCH-001; RISK-OPS-001; RISK-DATA-001.

## Likely Affected Components

docs/05-security; work orders; threat/risk register; task-index/epics.

## Dependencies

SOFT: todos os capability Epics fornecem ownership dos controles.

## Blocking Conditions

Nenhum blocker de início; fechamento depende das implementações e evidências.

## Implementation Notes

Não duplicar requisitos; referenciar fontes canônicas e registrar lacunas.

## Security Considerations

Esta é a rastreabilidade do programa de segurança; nenhuma linha é evidência por si.

## Concurrency / Idempotency Considerations

Mapear races/replay a suites específicas.

## Data / Migration Impact

NONE.

## API Impact

NONE.

## Observability Impact

Mapear sinais necessários a Operations sem escolher thresholds.

## Testing Expectations

Review de completude e link validation.

## Acceptance Criteria

- [ ] Todos os critérios de SEC-WO-001 e SEC-IDENT-001 têm owner/task/evidence.
- [ ] Estados especificado, implementado, testado e validado permanecem distintos.
- [ ] Threats sem controle/evidência ficam explícitas.
- [ ] Nenhum work order é fechado documentalmente.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Matriz revisada e links canônicos válidos.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

