# TASK-QUALITY-GATE-003 — Estabelecer e alinhar o contrato Catalog 403 versus 400

## Status

READY WITH OPEN DEPENDENCIES

## Priority

CRITICAL

## Parent Epic

EPIC-QUALITY-GATE

## Objective

Determinar por fontes canônicas a precedência entre autorização e validação e alinhar contrato, teste e implementação.

## Why

CatalogEndpointSecurityTest esperava 403 e recebeu 400; a auditoria não determinou a causa normativa.

## Current State

UNVERIFIED / SECURITY CONTRACT MISMATCH.

## Target State

Comportamento esperado documentado com autoridade e testado sem permitir ação nem exposição indevida.

## Scope

Reprodução, rastreamento do request, revisão NFR-005/API errors e correção mínima após evidência.

## Out of Scope

Escolher status por preferência, relaxar autorização ou alterar payload só para passar.

## Traceability

NFR-005/013; TD-002; RISK-SEC-007; Phase 11 grupo C; EPIC-QUALITY-GATE.

## Likely Affected Components

CatalogEndpointSecurityTest; controllers/DTO validation Catalog; IdentitySecurityConfiguration; docs/04-api/api.md.

## Dependencies

DECISION: se fontes não determinarem o contrato, registrar pendência antes de mudar comportamento.

## Blocking Conditions

Conclusão bloqueada se a precedência normativa continuar indeterminada; investigação pode iniciar.

## Implementation Notes

Separar status HTTP, ausência de side effect e informação exposta.

## Security Considerations

Manter deny-by-default e ausência de interação não autorizada.

## Concurrency / Idempotency Considerations

NONE.

## Data / Migration Impact

NONE.

## API Impact

REQUIRED: contrato de erro/status.

## Observability Impact

Registrar request reproduzível sem dados sensíveis.

## Testing Expectations

API/security regression com ator CUSTOMER e payloads válido/inválido.

## Acceptance Criteria

- [ ] Fonte autorizada do status é identificada ou blocker registrado
- [ ] Implementação, docs e teste concordam
- [ ] Nenhuma escrita ocorre para ator não autorizado.

## Definition of Done

- [ ] Escopo aprovado implementado sem ampliar decisões pendentes.
- [ ] Critérios de aceite e testes aplicáveis aprovados.
- [ ] Migrations, contratos e segurança validados quando aplicável.
- [ ] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [ ] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Teste reproduzível, referência canônica/decisão e resultado da suite.

## Handoff Notes

Não começar alterando o assert; ler customerCannotCreateProducts.

