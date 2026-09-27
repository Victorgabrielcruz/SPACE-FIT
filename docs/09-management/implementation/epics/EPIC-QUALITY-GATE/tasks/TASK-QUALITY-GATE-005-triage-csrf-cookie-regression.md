# TASK-QUALITY-GATE-005 — Investigar e resolver failure do cookie CSRF

## Status / Priority / Severity

`DONE` — `CRITICAL` / backend quality gate. Sprint 2, Phase 16 (2026-09-27).

## Epic / Source

`EPIC-QUALITY-GATE`. Failure reproduzido na [evidência focal Catalog](../../../../../../support/evidence/testing/catalog-403-400-followup-2026-09-24.md) após Phase 18: `IdentitySecurityConfigurationTest.exposesTheCsrfTokenThroughTheExpectedCookie` não encontrou `Set-Cookie` em `GET /api/v1/auth/csrf` (23 testes, 1 failure, 0 errors; falha também em execução isolada com o novo teste de rota).

## Objective

Determinar a causa e restaurar o contrato de emissão do cookie CSRF com teste reproduzível, sem afrouxar proteção CSRF ou ocultar a falha para obter gate verde.

## Scope

Reproduzir o caso isolado e em contexto de segurança, inspecionar emissão/persistência do token e interação com sessão/MockMvc; determinar se há defeito de produção ou fixture/teste; corrigir a causa mínima e verificar comportamento para browser legítimo e requisições sem token.

## Out of scope

Executar `TASK-QUALITY-GATE-004`, alterar o contrato Catalog 403 × 400, implementar password recovery ou redefinir política CSRF sem fonte autorizada.

## Dependencies / blockers / PENDs

- **HARD:** nenhum; código, teste e evidência de reprodução existem.
- **DOWNSTREAM:** `TASK-QUALITY-GATE-004` depende da resolução/classificação desta falha para produzir gate integral confiável.
- **PEND:** nenhum PEND existente determina a causa; se a investigação revelar conflito normativo de cookie/CSRF, registrar PEND e interromper mudança comportamental até decisão.
- **Blocker atual:** nenhum. A causa foi classificada como fixture de MockMvc, com regressão dirigida e adjacente verde.

## Affected components

`IdentitySecurityConfiguration`, endpoint `/api/v1/auth/csrf`, filtro/repositório de CSRF, `IdentitySecurityConfigurationTest` e documentação de autenticação/API se o contrato mudar.

## Security / data / API

Preservar `SameSite`, `Secure`, proteção das rotas mutáveis e acesso controlado ao token conforme arquitetura de segurança. Não registrar cookies/tokens reais. Um eventual contrato HTTP alterado exige documentação e análise dos consumidores do frontend.

## Risks

Resolver o failure removendo CSRF ou alterando apenas o assert criaria evidência de qualidade enganosa e enfraqueceria a fronteira do browser. `RISK-SEC-005/007` permanecem abertos nos seus escopos próprios; este failure não comprova XSS ou bypass administrativo.

## Acceptance criteria

- [x] Causa do `Set-Cookie` ausente demonstrada por reprodução em contexto e inspeção do `with(csrf())`; classificada como fixture de MockMvc.
- [x] Correção da fixture preserva o contrato CSRF: requisição legítima obtém/reutiliza o cookie; mutação sem token, com cookie sem header ou token inválido é negada.
- [x] Teste dirigido e regressões relevantes de Identity/Catalog passam com comando, contagem e SHA na [evidência](../../../../../../support/evidence/testing/task-quality-gate-005-2026-09-27.md), sem skip/disable.

## Definition of Done

Critérios satisfeitos, revisão de segurança e docs afetadas concluídas, evidência de execução preservada, Graphify atualizado após a mudança de teste. O gate integral continua reservado a `QUALITY-GATE-004` e não foi executado nesta Task.

## Traceability / expected evidence

NFR-005/013; ADR-006/007; RISK-SEC-005/007 conforme superfície; `EPIC-QUALITY-GATE`. [Evidência de execução](../../../../../../support/evidence/testing/task-quality-gate-005-2026-09-27.md): reprodução antes/depois, causa, diff, resultado de testes CSRF/Identity com SHA/ambiente e ausência de enfraquecimento da proteção. Riscos mantidos abertos em seus escopos próprios.
