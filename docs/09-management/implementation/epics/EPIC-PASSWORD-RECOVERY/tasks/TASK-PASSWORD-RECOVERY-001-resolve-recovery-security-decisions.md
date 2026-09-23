# TASK-PASSWORD-RECOVERY-001 — Preparar e registrar decisões de segurança do recovery

## Status

READY WITH OPEN DEPENDENCIES

## Priority

CRITICAL

## Parent Epic

EPIC-PASSWORD-RECOVERY

## Objective

Produzir evidência para decisão autorizada sobre código, expiração, tentativas, reenvio, emissão concorrente e sessões.

## Why

PEND-TECH-001/002 impedem detalhes seguros; valores legados não podem ser copiados.

## Current State

PENDING: requisitos qualitativos existem, parâmetros e política de sessão não.

## Target State

Decisões aprovadas ficam registradas com rationale, ameaças, usabilidade e teste.

## Scope

Alternativas, threat model, evidência, pergunta ao owner e atualização canônica após decisão.

## Out of Scope

Implementar recovery, escolher números ou aceitar risco pelo owner.

## Traceability

FR-011; NFR-012/013; ADR-006; SEC-IDENT-001; PEND-TECH-001/002; CONF-009/010; RISK-SEC-001; EPIC-PASSWORD-RECOVERY.

## Likely Affected Components

pending-decisions.md; security-requirements.md; ADR-006; session/password primitives.

## Dependencies

EXTERNAL/DECISION: owner e evidência de segurança/usabilidade.

## Blocking Conditions

Conclusão depende de decisão autorizada; preparação pode iniciar.

## Implementation Notes

Manter valores PENDING até aprovação explícita.

## Security Considerations

Cobrir brute force, replay, race, compromised email e session hijack.

## Concurrency / Idempotency Considerations

Decidir emissão/consumo concorrente e atomicidade reset+consume+session.

## Data / Migration Impact

NONE.

## API Impact

NONE.

## Observability Impact

Definir sinais necessários, sem thresholds.

## Testing Expectations

Planejar experimentos/evidence; nenhum ataque real.

## Acceptance Criteria

- [ ] Perguntas PEND-TECH-001/002 têm alternativas e impacto
- [ ] Decisão dada é persistida canonicamente
- [ ] Nenhum valor é assumido.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Registro aprovado ou estado BLOCKED explícito.

## Handoff Notes

Task de decisão, não licença para defaults.

