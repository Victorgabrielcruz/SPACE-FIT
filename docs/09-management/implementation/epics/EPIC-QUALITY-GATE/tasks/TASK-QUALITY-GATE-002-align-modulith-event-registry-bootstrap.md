# TASK-QUALITY-GATE-002 — Alinhar event registry nos contextos modulares

## Status

DONE

## Priority

CRITICAL

## Parent Epic

EPIC-QUALITY-GATE

## Objective

Eliminar os cinco errors por ausência de event_publication.

## Why

Contextos modulares consultam o registro Spring Modulith sem criar sua relação.

## Current State

CONFIGURATION / STALE TEST BOOTSTRAP: cinco suites falham antes das assertions.

## Target State

Cada contexto inicializa explicitamente a infraestrutura Modulith necessária ao escopo.

## Scope

Bootstrap/migrations do event registry nas cinco suites e documentação da responsabilidade de schema.

## Out of Scope

Resolver PEND-TECH-010, mudar boundaries ou desabilitar publicação para obter verde.

## Traceability

NFR-003/013; ADR-004; CONF-011; RISK-ARCH-001; EPIC-QUALITY-GATE.

## Likely Affected Components

CartModuleIntegrationTest, CatalogModuleIntegrationTest, NewArrivalsIntegrationTest, CustomerModuleIntegrationTest, IdentityModuleIntegrationTest; migration Order event_publication.

## Dependencies

SOFT: TASK-MESSAGING-RELIABILITY-001 para boundary futura.

## Blocking Conditions

Nenhum blocker para reparar o bootstrap atual.

## Implementation Notes

Distinguir correção de context da decisão de mecanismo por publicação.

## Security Considerations

Não remover registro que sustenta entrega durável.

## Concurrency / Idempotency Considerations

Validar contexts paralelos sem estado compartilhado indevido.

## Data / Migration Impact

NONE em produção; REQUIRED no bootstrap de teste; SQL verificado diretamente.

## API Impact

NONE.

## Observability Impact

Preservar logs de startup/migration.

## Testing Expectations

Executar cinco suites e regressão de publicação.

## Acceptance Criteria

- [x] event_publication existe onde é usada
- [x] Cinco errors deixam de ocorrer sem desabilitar infraestrutura
- [x] CONF-011 não é resolvido silenciosamente.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite e testes aplicáveis aprovados.
- [x] Migrations, contratos e segurança validados quando aplicável.
- [x] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Surefire e lista de migrations aplicada por suite.

## Handoff Notes

Usar grupo B da Phase 11 e a migration Order correspondente.

## Evidence

- GitHub Issue: [#148](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/148), movida de `Ready` para `In progress` após o readiness gate e para `In review` somente após o completion gate.
- Implementação: as cinco suites acrescentam `classpath:db/migration/order` às locations Flyway, reutilizando as migrations reais `V202609131300` e `V202609131310`; nenhuma migration de produção foi criada ou alterada.
- Testes dirigidos após a correção: `24` executados, `24` aprovados, `0` failures, `0` errors e `0` skipped.
- Regressão de publicação: `OrderPaymentEventIntegrationTest`, `4/4` aprovados.
- Suíte backend completa: `572` executados, `571` aprovados, `1` failure, `0` errors e `0` skipped. O failure `403` esperado × `400` observado permanece fora deste escopo e preservado para `TASK-QUALITY-GATE-003`.
- Evidência detalhada: [task-quality-gate-002-2026-09-22.md](../../../../../../support/evidence/testing/task-quality-gate-002-2026-09-22.md).
- `PEND-TECH-010`, `CONF-011`, `TD-003`, `SEC-WO-001` e `SEC-IDENT-001` permanecem abertos; nenhum foi resolvido por inferência.
- A revisão da Phase 17 confirmou o DoD desta Task; estado final `DONE`. A falha Catalog da suíte completa permanece fora de seu escopo (ver [reconciliação da Sprint 1](../../../../sprints/sprint-01.md)).
