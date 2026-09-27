# TASK-QUALITY-GATE-003 — Estabelecer e alinhar o contrato Catalog 403 versus 400

## Status

DONE — Sprint 2 / Phase 16 (2026-09-25)

## Priority

CRITICAL

## Parent Epic

EPIC-QUALITY-GATE

## Objective

Determinar por fontes canônicas a precedência entre autorização e validação e alinhar contrato, teste e implementação.

## Why

CatalogEndpointSecurityTest esperava 403 e recebeu 400. A [correção focal posterior à Phase 18](../../../../../../support/evidence/testing/catalog-403-400-followup-2026-09-24.md) identificou a causa, a fonte canônica do 403 e obteve 9 testes dirigidos verdes. Essa intervenção autorizada separadamente não executou nem concluiu esta Task canônica.

## Current State

Contrato 403 identificado em `docs/05-security/security-architecture.md` §§6, 12 e 18. A correção focal persistida foi revisada na Phase 16; a prova adicional com filter chain real, controller e handler de Catalog e a suíte dirigida/adjacente estão registradas na [evidência da Task](../../../../../../support/evidence/testing/task-quality-gate-003-2026-09-25.md). O gate backend integral continua pendente em QG-004. A falha CSRF distinta pertence a QG-005.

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

Nenhuma decisão normativa aberta para o 403 conhecido; revisar código, teste e evidência focal antes de aceitar esta Task. `QUALITY-GATE-005` é independente e não deve ser incorporada ao escopo Catalog.

## Blocking Conditions

Sem blocker decisório conhecido para revisar o escopo já corrigido. O estado READY não é DONE, não atribui Sprint e não autoriza executar QG-004; qualquer conflito novo exige PEND explícito.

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

- [x] Fonte autorizada do status é identificada: arquitetura de segurança §§6, 12 e 18.
- [x] Implementação, docs e teste concordam no 403 antes do parsing/validação e no 400 para ator autorizado com corpo inválido.
- [x] Nenhuma escrita ocorre para ator não autorizado, comprovada por teste com filter chain real e `verifyNoInteractions(products)`.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes; a correção focal válida foi preservada.
- [x] Critérios de aceite e testes dirigidos/adjacentes aplicáveis aprovados.
- [x] Contrato e segurança validados; sem alteração de dados ou migration.
- [x] Documentação/rastreabilidade atualizadas e Graphify atualizado após a adição do teste.
- [x] Evidência preservada e nenhum blocker oculto; CSRF de QG-005 e gate integral de QG-004 seguem separados.

## Evidence Required

Teste reproduzível, referência canônica do 403, revisão da correção focal persistida e resultado da suíte **dirigida** Catalog/segurança. A suíte integral é evidência própria de QG-004, sem dependência circular.

## Execution Evidence

[TASK-QUALITY-GATE-003 — Phase 16](../../../../../../support/evidence/testing/task-quality-gate-003-2026-09-25.md).

## Handoff Notes

Não começar alterando o assert; ler customerCannotCreateProducts.
