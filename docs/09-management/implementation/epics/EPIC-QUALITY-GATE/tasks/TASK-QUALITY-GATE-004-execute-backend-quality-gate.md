# TASK-QUALITY-GATE-004 — Executar e preservar o gate backend completo

## Status

DONE — Sprint 3 / Phase 16: suíte backend integral executada no SHA `bc2f660`, com 595 testes, 0 failures, 0 errors e 0 skipped. Phase 17 da Sprint 3 [reconciliada](../../../../../../support/evidence/testing/phase-17-sprint-03-2026-09-28.md).

## Priority

CRITICAL

## Parent Epic

EPIC-QUALITY-GATE

## Objective

Produzir evidência reproduzível de suíte backend sem resultados não explicados.

## Why

NFR-013 exige nova evidência após as correções; a baseline 553/514/1/38 permanece histórica.

## Current State

VALIDATED no SHA `bc2f660` e ambiente registrados na [evidência](../../../../../../support/evidence/testing/task-quality-gate-004-2026-09-28.md); gate backend integral verde. A baseline 553/514/1/38 permanece histórica.

## Target State

Comando, ambiente, SHA, contagens, skips e limitações ficam preservados e todo resultado é classificado.

## Scope

Execução Maven completa, coleta Surefire, resumo e atualização das matrizes.

## Out of Scope

Corrigir novos defeitos nesta Task, ocultar/skippiar testes ou chamar unit test de produção-validada.

## Traceability

NFR-013; ADR-007; SEC-WO-001; SEC-IDENT-001; EPIC-QUALITY-GATE.

## Likely Affected Components

code/back/spacefit/pom.xml; target/surefire-reports; docs/06-quality.

## Dependencies

HARD: TASK-QUALITY-GATE-001/002/003/005, todos DONE. QG-003 formalizou o contrato Catalog; QG-005 classificou o failure CSRF como fixture MockMvc e preservou [evidência](../../../../../../support/evidence/testing/task-quality-gate-005-2026-09-27.md). Não transferir correções para esta Task de execução do gate.

## Blocking Conditions

Nenhum blocker residual pertence a esta Task. A suíte integral foi executada no SHA `bc2f660`; o commit posterior `70b4178` persistiu apenas documentação/evidência, sem alterar código backend, POM ou testes. Gates de staging, segurança e release continuam independentes.

## Implementation Notes

Falhas novas geram trabalho separado.

## Security Considerations

Security tests provam somente o ambiente executado.

## Concurrency / Idempotency Considerations

Ambiente isolado e reprodutível.

## Data / Migration Impact

NONE; dados Testcontainers efêmeros.

## API Impact

NONE.

## Observability Impact

Logs sem secrets e resumo rastreável.

## Testing Expectations

Suíte backend completa e eventual rerun de estabilidade.

## Acceptance Criteria

- [x] Comando e SHA registrados
- [x] Nenhum resultado sem classificação
- [x] Skips/limitações explícitos
- [x] Matriz separa teste de release validation.

## Definition of Done

- [x] Escopo aprovado executado sem ampliar decisões pendentes.
- [x] Critérios de aceite e testes aplicáveis aprovados.
- [x] Migrations, contratos e segurança existentes exercitados pela suíte aplicável, somente no ambiente local descrito na evidência.
- [x] Documentação/rastreabilidade atualizadas; não houve mudança de código de aplicação.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Surefire arquivado e resumo com SHA/ambiente.

## Evidence

[Resultado integral, classificação e limites](../../../../../../support/evidence/testing/task-quality-gate-004-2026-09-28.md); [153 relatórios Surefire sanitizados](../../../../../../support/evidence/testing/task-quality-gate-004-surefire-2026-09-28.zip).

## Handoff Notes

Não fecha SEC-WO-001 nem SEC-IDENT-001.
