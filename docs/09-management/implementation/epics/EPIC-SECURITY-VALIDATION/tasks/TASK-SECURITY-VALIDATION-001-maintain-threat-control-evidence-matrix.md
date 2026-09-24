# TASK-SECURITY-VALIDATION-001 — Manter matriz threat → control → evidence

## Status

REVIEW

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

- [x] Todos os critérios de SEC-WO-001 e SEC-IDENT-001 têm owner/task/evidence, inclusive lacuna de Task de implementação específica para suporte/admin.
- [x] Estados especificado, implementado, testado e validado permanecem distintos.
- [x] Threats sem controle/evidência ficam explícitas.
- [x] Nenhum work order é fechado documentalmente.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite e validações documentais aplicáveis aprovados.
- [x] Migrations e contratos não se aplicam; limites de segurança e gates abertos preservados.
- [x] Documentação/rastreabilidade atualizadas; não houve alteração de código que exigisse atualização do Graphify.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Matriz revisada e links canônicos válidos.

## Evidence

- [Matriz revisada](../../../../../06-quality/security-evidence-matrix.md): 42 critérios canônicos, owners, Tasks, evidências necessárias e estados separados.
- [Execução e validação documental de 2026-09-24](../../../../../../support/evidence/security/task-security-validation-001-2026-09-24.md).
- `SEC-WO-001` e `SEC-IDENT-001` permanecem abertos; `REVIEW` desta Task não representa validação de controles nem aceite de release.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.
