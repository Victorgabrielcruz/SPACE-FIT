# TASK-QUALITY-GATE-002 — Alinhar event registry nos contextos modulares

## Status

READY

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

- [ ] event_publication existe onde é usada
- [ ] Cinco errors deixam de ocorrer sem desabilitar infraestrutura
- [ ] CONF-011 não é resolvido silenciosamente.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Surefire e lista de migrations aplicada por suite.

## Handoff Notes

Usar grupo B da Phase 11 e a migration Order correspondente.

