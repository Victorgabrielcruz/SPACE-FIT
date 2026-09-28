# TASK-QUALITY-GATE-004 — Executar e preservar o gate backend completo

## Status

READY — predecessores HARD concluídos; committed na Sprint 3, Phase 16 não iniciada. Não executada.

## Priority

CRITICAL

## Parent Epic

EPIC-QUALITY-GATE

## Objective

Produzir evidência reproduzível de suíte backend sem resultados não explicados.

## Why

NFR-013 exige nova evidência após as correções; a baseline 553/514/1/38 permanece histórica.

## Current State

NOT VALIDATED; gate backend vermelho.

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

Nenhum predecessor HARD permanece aberto. A suíte integral ainda não foi executada sobre o HEAD atual; sua execução e classificação são o trabalho desta Task, committed somente na Sprint 3.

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

- [ ] Comando e SHA registrados
- [ ] Nenhum resultado sem classificação
- [ ] Skips/limitações explícitos
- [ ] Matriz separa teste de release validation.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Surefire arquivado e resumo com SHA/ambiente.

## Handoff Notes

Não fecha SEC-WO-001 nem SEC-IDENT-001.
