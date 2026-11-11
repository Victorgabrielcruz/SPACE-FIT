# TASK-INFRASTRUCTURE-READINESS-001 — Resolver arquitetura e ownership de staging

## Status

READY WITH OPEN DEPENDENCIES

## Priority

CRITICAL

## Parent Epic

EPIC-INFRASTRUCTURE-READINESS

## Objective

Obter decisão autorizada sobre plataforma, isolamento, contas, domínio, ownership e acesso de staging.

## Why

PEND-INFRA-001 bloqueia provisionamento e validação representativa.

## Current State

PARTIAL DECISION / DESIGNED: Lightsail/Cloudflare preservados e ingresso HTTPS restrito/autenticado decidido em 2026-11-06. Identificação concreta de conta/perfil AWS e hostname/zona Cloudflare adiada pelo owner para a etapa final; acessos/isolamento/autenticação de origem permanecem pendentes. Não há staging provisionado conhecido.

## Target State

Decisão registrada habilita IaC/configuração sem transformar proposta em arquitetura aceita.

## Scope

Opções/evidência/custos/riscos, decisão owner, atualização PEND/ADR/environments docs.

## Out of Scope

Provisionar recursos, escolher thresholds ou expor secrets.

## Traceability

NFR-003/005/007-010/013; ADR-006/007; PEND-INFRA-001; CONF-011/012; RISK-OPS-001; RISK-SEC-003-006/008; RISK-ARCH-001. [Decisão parcial de ingresso, owner2026-11-06](../../../../decisions/owner-staging-ingress-2026-11-06.md).

## Likely Affected Components

docs/07-infrastructure; IaC roots; cloud/accounts/network/domain/secrets design.

## Dependencies

EXTERNAL: owner/cloud access/provider accounts.

## Blocking Conditions

PEND-INFRA-001 permanece aberto: faltam conta/hostnames/acessos/isolamento concreto e mecanismo/configuração da autenticação de origem, além de autorização de provisionamento. O owner adiou a identificação concreta e eventual provisionamento para a etapa final; não repetir a solicitação durante implementação local salvo necessidade técnica inevitável apresentada. Ingresso escolhido/adiamento não concluem a Task nem autorizam gastos/deploy; manter READY WITH OPEN DEPENDENCIES, sem promoção automática.

## Implementation Notes

Distinguir DESIGNED, VERSIONED, PROVISIONED, CONFIGURED, TESTED e VALIDATED. Seguir a decisão parcial canônica de ingresso, sem escolher certificado/segredo, reverse proxy, conta/domínio/host ou credenciais por omissão. Infra002–005 conservam seus HARDs próprios. Retomar dados concretos na etapa final indicada pelo owner; desenvolvimento local segue somente no escopo existente, sem ajuste genérico de dependências/AC ou dispensa de gates.

## Security Considerations

Account isolation, least privilege, TLS, secret ownership e data isolation.

## Concurrency / Idempotency Considerations

N/A.

## Data / Migration Impact

NONE.

## API Impact

NONE.

## Observability Impact

Definir observability prerequisites, sem thresholds.

## Testing Expectations

Architecture/security review and decision traceability.

## Acceptance Criteria

- [ ] Plataforma/isolamento/ownership/access são decididos ou permanecem explicitamente pendentes.
- [ ] ADR/PEND/docs refletem authority.
- [ ] Pré-requisitos e limites de dados sintéticos são claros.
- [ ] Nenhum recurso é alegado provisionado sem evidência.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Owner decision, updated PEND/ADR e architecture record.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

