# TASK-QUALITY-GATE-001 — Alinhar bootstrap de Payment nos JPA test slices

## Status

DONE

## Priority

CRITICAL

## Parent Epic

EPIC-QUALITY-GATE

## Objective

Eliminar a causa compartilhada dos 33 errors de schema sem reduzir o escopo de validação das entidades.

## Why

A Phase 11 comprovou que cinco grupos de slices omitem as migrations de Payment enquanto o scan JPA valida payment.payment.

## Current State

PARTIALLY IMPLEMENTED / CONFIGURATION DEFECT: a migration global existe e passa no contexto completo; os slices falham no bootstrap.

## Target State

Os slices afetados sobem schema coerente com os mappings carregados e preservam isolamento e intenção do teste.

## Scope

Configuração Flyway/Testcontainers dos cinco grupos afetados e documentação do bootstrap comum.

## Out of Scope

Alterar migrations de produção, excluir entidades do scan para obter verde ou mudar comportamento funcional.

## Traceability

NFR-013; ADR-007; TD-003; Phase 11 grupo A; EPIC-QUALITY-GATE.

## Likely Affected Components

Testes de migration Cart, Catalog, Customer e Identity; IdentityTransactionalIntegrationTest; configuração Flyway; migrations payment.

## Dependencies

ENVIRONMENT: Docker/Testcontainers.

## Blocking Conditions

Nenhum blocker decisório; a solução não pode ocultar mappings.

## Implementation Notes

Comparar locations dos slices com as 41 migrations; inspecionar SQL diretamente por TD-003.

## Security Considerations

Não reduzir cobertura de schema nem mascarar tabelas financeiras.

## Concurrency / Idempotency Considerations

Preservar isolamento e reprodutibilidade dos contexts.

## Data / Migration Impact

NONE em produção; REQUIRED no bootstrap de teste.

## API Impact

NONE.

## Observability Impact

Registrar comando, suites e causa antes/depois.

## Testing Expectations

Executar grupos afetados e suíte backend completa.

## Acceptance Criteria

- [x] Os 33 errors deixam de ocorrer pela causa conhecida
- [x] Migrations de produção permanecem inalteradas
- [x] Slices continuam validando os mappings pretendidos.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite e testes aplicáveis aprovados.
- [x] Migrations, contratos e segurança validados quando aplicável.
- [x] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Relatórios Surefire, comando/ambiente e diff de configuração.

## Execution Evidence

- [TASK-QUALITY-GATE-001 execution evidence (2026-09-22)](../../../../../../support/evidence/testing/task-quality-gate-001-2026-09-22.md)
- GitHub Issue: [#147](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/147)
- Estado operacional ao encerrar a Phase 16: `In review`. A revisão da Phase 17 confirmou os critérios e a validação dirigida; estado final: `DONE` (ver [reconciliação da Sprint 1](../../../../sprints/sprint-01.md)).

## Handoff Notes

Começar pelo grupo A da Phase 11 e pelas migrations payment.
