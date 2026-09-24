# Matriz de evidências de segurança

## Estado da matriz

Esta matriz materializa a rastreabilidade exigida por NFR-013, SEC-WO-001 e SEC-IDENT-001. Ela não fecha threat models nem gates. `Arquivo de teste` comprova apenas que um teste existe; `evidência de execução` exige resultado preservado e aplicável à mesma invariante.

O [threat model dos endpoints públicos de Identity](../05-security/identity-public-endpoint-threat-model.md) é o inventário detalhado de superfície, abusos, controles esperados, ownership e cenários futuros produzido por `TASK-IDENTITY-HARDENING-001`. Ele é input desta matriz, não evidência de que os controles de recovery já foram implementados ou executados.

| Ameaça/invariante | Requisito | Controle esperado | Arquivo/teste atual | Evidência de execução | Estado / risco residual |
|---|---|---|---|---|---|
| autenticação, sessão e CSRF da API atual | NFR-005 | sessão server-side, fixation protection, CSRF cookie/header, deny-by-default | `IdentitySecurityConfigurationTest`, `AuthenticationInfrastructureTest`, `AuthenticationServiceTest` | nenhuma da Phase 9 | PARTIAL; controles atuais não cobrem password recovery |
| authorities removidas permanecerem em sessão ativa | NFR-005/013; RISK-SEC-002 | revogação imediata da sessão ou revalidação/versionamento autoritativo após mudança de roles/permissions | `UserManagementServiceTest`, `IdentityTransactionalIntegrationTest`, `IdentitySessionRevocationIntegrationTest` e `IdentitySecurityConfigurationTest` | [execução de TASK-IDENTITY-HARDENING-004](../../support/evidence/security/task-identity-hardening-004-2026-09-23.md): duas sessões JDBC revogadas após redução, rollback em falha e auditoria sanitizada | MITIGAÇÃO IMPLEMENTADA / EM REVISÃO; requisições já em andamento não são canceladas; RISK-SEC-002 continua OPEN |
| bloqueio de conta usado como negação de serviço ou força bruta distribuída | NFR-005/013; RISK-SEC-003 | controle por conta combinado com antiabuso distribuído, observabilidade e respostas neutras | `AuthenticationServiceTest` cobre política funcional de falhas/bloqueio; não comprova IP/origem/distribuição | nenhuma aplicável à implantação | PARTIAL / OPEN; controle externo não validado |
| roubo e replay do cookie de sessão | NFR-004/005/013; RISK-SEC-004 | HTTPS, cookie `Secure`/`HttpOnly`/`SameSite`, rotação, revogação e lifecycle coerente com o modelo de ameaça | `IdentitySecurityConfigurationTest`, `AuthenticationInfrastructureTest`, `SpringSessionAdapterTest` cobrem partes do desenho | nenhuma evidência operacional de produção | PARTIAL; expiração absoluta, step-up/MFA e redaction operacional permanecem NEEDS REVIEW |
| XSS operar a sessão sem ler o cookie `HttpOnly` | NFR-005/013; RISK-SEC-005 | prevenção de XSS e CSP aplicada pelo host real do frontend; sanitização, dependências e testes adversariais | busca direcionada sem sinks óbvios; nenhum teste/CSP de deploy preservado como evidência | nenhuma | NEEDS VALIDATION; headers da API não comprovam proteção do frontend publicado |
| origem CORS indevida, obsoleta ou comprometida | NFR-005/013; RISK-SEC-006 | allowlist mínima por ambiente e validação da configuração implantada | `IdentitySecurityConfigurationTest` cobre configuração da aplicação | nenhuma evidência da allowlist de produção | PARTIAL / DEPLOYMENT VALIDATION |
| endpoint administrativo sem permission específica | NFR-005/013; RISK-SEC-007 | authority por método/caso de uso e verificação automatizada de cobertura | controllers/serviços inspecionados usam `@PreAuthorize`; não há evidência consolidada de teste arquitetural para toda rota futura | nenhuma | NEEDS REVIEW; não classificado como bypass confirmado |
| cookie/session ID aparecer em logs, proxy, APM ou suporte | NFR-004/007/013; RISK-SEC-008 | redaction ponta a ponta e teste de ausência em todas as camadas operacionais | `AuditLog` bloqueia chaves sensíveis no domínio; cadeia externa não validada | nenhuma evidência operacional | PARTIAL / DEPLOYMENT VALIDATION |
| acesso de cliente a recurso alheio | NFR-005; SEC-WO-001 | ownership e autorização no backend | `CartEndpointSecurityTest`, `CustomerEndpointSecurityTest`, testes de order/payment atuais | evidência histórica de Payment informa negação para outro customer | PARTIAL; Cancellation/Return/Refund não implementados |
| Refund duplicado/over-refund | NFR-001/002/006/013; BR-008/009 | obrigação única, valor comprometido, lock e constraint | nenhum teste de Refund ledger | nenhuma | REQUIRED / NOT IMPLEMENTED / RELEASE BLOCKER |
| cliente controlar valor/Payment/provider ID | NFR-005/006/013 | derivação autoritativa server-side e allowlist de comandos | testes do checkout/cobrança atual não provam o futuro Refund | evidência histórica limitada à cobrança atual | REQUIRED para Refund / RELEASE BLOCKER |
| timeout/resultado ambíguo gerar retry cego | BR-010/011; NFR-006/013 | estado conservador e reconciliação antes de novo efeito | `PaymentAttemptRecoveryIntegrationTest`, `MercadoPagoOrderReconciliationTest` cobrem cobrança atual | evidência histórica de 2026-09-13 | PARTIAL; não cobre Refund nem contrato final do provedor |
| obrigação financeira perdida após crash/restart | FR-007; NFR-003/006/013 | ledger persistente e recovery durável | recovery de Payment attempt atual | evidência histórica de 2026-09-13 | REQUIRED para Refund / RELEASE BLOCKER |
| webhook falso/duplicado/fora de ordem | NFR-001/005/006/013 | autenticidade, idempotência/inbox, validação e reconciliação | `MercadoPagoOrderWebhookControllerTest`, `OrderWebhookReconciliationIntegrationTest` | evidência histórica parcial; webhook público real não validado | PARTIAL / RELEASE BLOCKER para novos fluxos |
| Completion prematuro | FR-013; BR-027; NFR-013 | verificação transacional de todos os efeitos e selo único | nenhum | nenhuma | REQUIRED / NOT IMPLEMENTED / RELEASE BLOCKER |
| compensação ou reintegração de estoque duplicada | BR-006/017/022; NFR-001/002/013 | movimentos causais únicos, lock e idempotência | testes atuais de Catalog não cobrem os novos movimentos | nenhuma aplicável | REQUIRED / NOT IMPLEMENTED / RELEASE BLOCKER |
| falso negativo de reconciliação | RISK-FIN-006; NFR-006/013 | consulta/critério autoritativo e bloqueio conservador | cobrança atual possui testes de lookup/reconciliação | nenhuma evidência para Refund | REQUIRED / RELEASE BLOCKER |
| dupla entrega Modulith + outbox | NFR-003; ADR-004 | um mecanismo por publicação | testes de mensageria existentes; classificação por publicação ausente | nenhuma matriz de entrega | OPEN; CONF-011/PEND-TECH-010 |
| enumeração no password recovery | FR-011; BR-029; NFR-012/013 | resposta e comportamento observável neutros | nenhum | nenhuma | REQUIRED / NOT IMPLEMENTED |
| brute force/replay/race do código | FR-011; BR-030; NFR-012/013 | segredo seguro, limites persistentes, consumo atômico e uso único | nenhum | nenhuma | REQUIRED / NOT IMPLEMENTED; parâmetros PEND-TECH-001 |
| vazamento de código/senha/PII | BR-031; NFR-004/008/012 | armazenamento seguro, logs/auditoria sanitizados | nenhum teste de recovery | nenhuma | REQUIRED / NOT IMPLEMENTED |
| sessões ativas após reset | NFR-012; SEC-IDENT-001 | política decidida e execução atômica de revogação | `SpringSessionAdapterTest` prova capacidade existente, não integração com reset | nenhuma aplicável | PENDING por PEND-TECH-002 |

## Gate atual

- `SEC-WO-001`: OPEN; bloqueia produção dos fluxos capazes de produzir Refund.
- `SEC-IDENT-001`: obrigatório antes de password recovery ser considerado production-ready.
- `RISK-SEC-002` tem mitigação implementada e evidência de teste em revisão; o estado OPEN e a ausência de release gate formal permanecem até revisão da Task.
- `RISK-SEC-003`–`RISK-SEC-008` permanecem riscos ou lacunas de validação com a classificação explícita no registro canônico; não são todos vulnerabilidades exploradas ou confirmadas.
- a evidência histórica de cobrança atual não encerra nenhum desses gates.
