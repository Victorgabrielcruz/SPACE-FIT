# TASK-QUALITY-GATE-005 — Investigar e resolver failure do cookie CSRF

## Status / Priority / Severity

`READY` — `CRITICAL` / backend quality gate. Sem Sprint atribuída.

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
- **Blocker atual:** nenhum para investigação; conclusão exige causa demonstrada e regressão verde, não apenas rerun.

## Affected components

`IdentitySecurityConfiguration`, endpoint `/api/v1/auth/csrf`, filtro/repositório de CSRF, `IdentitySecurityConfigurationTest` e documentação de autenticação/API se o contrato mudar.

## Security / data / API

Preservar `SameSite`, `Secure`, proteção das rotas mutáveis e acesso controlado ao token conforme arquitetura de segurança. Não registrar cookies/tokens reais. Um eventual contrato HTTP alterado exige documentação e análise dos consumidores do frontend.

## Risks

Resolver o failure removendo CSRF ou alterando apenas o assert criaria evidência de qualidade enganosa e enfraqueceria a fronteira do browser. `RISK-SEC-005/007` permanecem abertos nos seus escopos próprios; este failure não comprova XSS ou bypass administrativo.

## Acceptance criteria

- [ ] Causa do `Set-Cookie` ausente demonstrada por teste/trace reproduzível e classificada como implementação, fixture ou ambiente.
- [ ] Correção mínima respeita o contrato CSRF aprovado; requisição legítima obtém token e requisição mutável sem token continua negada.
- [ ] Teste dirigido e regressões relevantes de Identity passam com comando, contagem e SHA preservados; falhas remanescentes são registradas sem skip/disable.

## Definition of Done

Critérios satisfeitos, revisão de segurança e docs afetadas concluídas, evidência de execução preservada, Graphify atualizado após código. O gate integral continua reservado a `QUALITY-GATE-004`.

## Traceability / expected evidence

NFR-005/013; ADR-006/007; RISK-SEC-005/007 conforme superfície; `EPIC-QUALITY-GATE`. Evidência esperada: reprodução antes/depois, causa, diff, resultado de testes CSRF/Identity com SHA/ambiente e ausência de enfraquecimento da proteção. Nenhuma execução ocorreu nesta reentrada.
