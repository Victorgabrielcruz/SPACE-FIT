# TASK-INFRASTRUCTURE-READINESS-003 — Configurar rate limiting por IP no edge/proxy

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-INFRASTRUCTURE-READINESS

## Objective

Configurar e evidenciar o controle inicial por IP antes dos endpoints públicos sensíveis de Identity.

## Why

SEC-IDENT-001 exige edge/IP + identity; edge/IP está ausente e bloqueia exposição produtiva.

## Current State

NOT IMPLEMENTED/NOT CONFIGURED/NOT PROVISIONED.

## Target State

Edge/proxy aplica política decidida, distribuída e observável aos paths canônicos sem substituir limiter por identidade.

## Scope

IaC/config, path mapping, trusted client IP handling, safe failure, logs/metrics e authorized validation.

## Out of Scope

Escolher threshold/window/provider, implementar identity limiter ou CAPTCHA.

## Traceability

FR-001/011; NFR-005/007/010/012/013; ADR-006; PEND-INFRA-001; PEND-OPS-001; SEC-IDENT-001; RISK-SEC-001-004.

## Likely Affected Components

Edge/reverse proxy/gateway/WAF per decision; Identity routes; infrastructure config/observability.

## Dependencies

HARD: INFRASTRUCTURE-READINESS-001/002; DECISION: parâmetros threat-model/owner; INPUT: IDENTITY-HARDENING-001.

## Blocking Conditions

Blocked até edge escolhido/provisionado e parâmetros aprovados; não inventar valores.

## Implementation Notes

Validar proxy chain/IP spoofing conforme produto escolhido.

## Security Considerations

Controle complementar, não substitui identity-based rate limit; CAPTCHA optional/future.

## Concurrency / Idempotency Considerations

Distributed enforcement and atomicity per chosen product.

## Data / Migration Impact

NONE/POSSIBLE managed state configuration.

## API Impact

NONE; protege paths existentes.

## Observability Impact

Allowed/limited/error metrics com redaction e cardinalidade segura.

## Testing Expectations

Config/IaC, integration, adversarial bypass, multi-instance e fail behavior.

## Acceptance Criteria

- [ ] Controle cobre endpoints públicos sensíveis listados.
- [ ] Client IP não é confiado de header não autenticado.
- [ ] Config/provision/test states são evidenciados separadamente.
- [ ] Parâmetros vêm de decisão, não desta Task.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Config/IaC, provider output redacted e execução autorizada.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

