# TASK-IDENTITY-HARDENING-002 — Implementar rate limiting por identidade normalizada

## Status

BLOCKED

## Priority

CRITICAL

## Parent Epic

EPIC-IDENTITY-HARDENING

## Objective

Aplicar limite server-side por identidade nas operações sensíveis, seguro em concorrência e múltiplas instâncias.

## Why

O controle decidido está ausente e rotação de IP permite focar uma conta.

## Current State

NOT IMPLEMENTED: não há properties, store, contador ou testes.

## Target State

Requests usam identificador normalizado, estado/expiração consistentes e resposta neutra observável.

## Scope

Limiter, normalização, integração registration/login/recovery, storage compartilhado quando necessário e config por ambiente.

## Out of Scope

Escolher thresholds/janelas/cooldown/tecnologia; substituir edge/IP; CAPTCHA.

## Traceability

NFR-002/005/007/012/013; SEC-IDENT-001; RISK-SEC-003; CONF-010; EPIC-IDENTITY-HARDENING.

## Likely Affected Components

identity application/security/config; NormalizedEmail; AuthController/AuthenticationService; future recovery endpoints.

## Dependencies

HARD: TASK-IDENTITY-HARDENING-001; DECISION: parâmetros; RELEASE: Operations/Infrastructure.

## Blocking Conditions

Bloqueada para implementação concreta até parâmetros mínimos e semântica de falha autorizados.

## Implementation Notes

Configuração deve aceitar decisão posterior; sem default arbitrário.

## Security Considerations

Não expor conta nem permitir lockout abusivo sem avaliação.

## Concurrency / Idempotency Considerations

Testar corrida, expiração, replay, multi-instance e bypass por IP.

## Data / Migration Impact

POSSIBLE: storage/config compartilhado; migration só após arquitetura.

## API Impact

POSSIBLE: resposta/headers neutros; TD-002.

## Observability Impact

Allow/deny/failure por operação sem e-mail bruto.

## Testing Expectations

Unit, integration, concurrency, multi-instance e adversarial autorizado.

## Acceptance Criteria

- [ ] Operações selecionadas usam identidade normalizada
- [ ] Concorrência respeita política
- [ ] Funciona no deployment aprovado
- [ ] Métricas não expõem PII.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Testes, config versionada e evidência multi-instance.

## Handoff Notes

Não começar escolhendo Redis/WAF; ler Task 001 e PEND-OPS-001.

