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

PEND-TECH-001 possui decisões parciais em 2026-11-06 e mantém edge/IP pendente; quota por identidade, substituição após expiração/esgotamento e falha segura aprovadas; PEND-TECH-002 foi decidido pelo owner em 2026-11-05. Valores legados não podem ser copiados.

## Current State

PARTIAL: política de sessões DECIDED em PEND-TECH-002; formato/validade/orçamento e processo ativo único/substituição de PEND-TECH-001 aprovados parcialmente. Quota/intervalo por identidade, substituição após expiração/esgotamento e falha segura estão aprovadas; edge/IP continua PENDING, runtime e prova concorrente ausentes. Nenhuma implementação de recovery demonstrada.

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

Conclusão ainda depende do edge/IP aberto em PEND-TECH-001 e da revisão das decisões/AC/DoD. Quota por identidade, substituição após expiração/esgotamento e falha segura deixaram de ser bloqueios decisórios; preparação pode iniciar. Invariantes aprovados de processo único/substituição ainda exigem implementação e prova concorrente nas Tasks próprias. PEND-TECH-002 DECIDED não conclui a Task nem resolve provider/canal em PEND-TECH-003.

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

## Consolidação parcial — 2026-11-05

Owner aprovou [invalidação automática de todas as sessões e login normal](../../../../decisions/owner-recovery-session-policy-2026-11-05.md). Política e condições de segurança foram registradas em ADR-006/PEND; validação de runtime pertence às Tasks de implementação. Status e AC/DoD permanecem abertos devido a PEND-TECH-001; nenhum parâmetro numérico foi escolhido.


## Consolidação parcial — 2026-11-06

Owner aprovou [formato, validade e orçamento de falhas](../../../../decisions/owner-recovery-code-policy-2026-11-06.md). A declaração de ausência de parâmetros escolhidos na nota de 2026-11-05 é histórica. PEND-TECH-001 permanece aberto para emissão após expiração/esgotamento, reenvio completo, limites por identidade/IP e concorrência; não conclui esta Task nem promove PASSWORD-RECOVERY-002/004. Nenhum código ou parâmetro efetivo implementado.

## Segunda consolidação parcial — reenvio, 2026-11-06

Owner aprovou [substituição por código novo no processo ativo único](../../../../decisions/owner-recovery-code-policy-2026-11-06.md), preservando prazo e orçamento e sem reativar processo consumido/esgotado. A lista de pendências na primeira nota de 2026-11-06 é histórica nesse escopo. Permanecem intervalos/limites por identidade/IP e criação de processo após expiração/esgotamento. Status/AC/DoD continuam abertos; implementação e prova concorrente não demonstradas.

## Terceira consolidação parcial — quota por identidade, 2026-11-06

Owner aprovou [quota/intervalo por identidade, substituição após expiração/esgotamento e falha segura](../../../../decisions/owner-recovery-code-policy-2026-11-06.md). As listas de pendências das duas notas anteriores são históricas nesse escopo. Edge/IP permanece PENDING, sem decidir provider003, login/cadastro ou tecnologia do limiter. Status READY WITH OPEN DEPENDENCIES preservado até revisão de readiness; não concluir esta Task nem promover 002/003/004 por consolidação isolada. Runtime/prova concorrente ausentes.
