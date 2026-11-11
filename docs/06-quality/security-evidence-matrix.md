# Matriz de evidências de segurança

## Estado da matriz

Esta matriz materializa a rastreabilidade exigida por NFR-013, SEC-WO-001 e SEC-IDENT-001. Ela não fecha threat models nem gates. `Arquivo de teste` comprova apenas que um teste existe; `evidência de execução` exige resultado preservado e aplicável à mesma invariante.

O [threat model dos endpoints públicos de Identity](../05-security/identity-public-endpoint-threat-model.md) é o inventário detalhado de superfície, abusos, controles esperados, ownership e cenários futuros produzido por `TASK-IDENTITY-HARDENING-001`. Ele é input desta matriz, não evidência de que os controles de recovery já foram implementados ou executados.

## Índice executável dos work orders

Os IDs `WO-D`, `WO-B`, `IDENT-A` e `IDENT-C` abaixo apontam, na ordem, para os oito entregáveis, onze release blockers, doze análises e onze controles da [fonte canônica](../05-security/security-requirements.md). Eles são endereços desta matriz, não novos requisitos. A [lista canônica de Tasks](../09-management/implementation/task-index.md) define o escopo e o estado de cada Task citada; os IDs nas tabelas omitem o prefixo `TASK-` por concisão. A coluna *owner* indica a Task de capability responsável pelo controle ou a Task que mantém a rastreabilidade documental. A coluna de validação indica trabalho **futuro**, sujeito às dependências da própria Task. Evidência esperada não é evidência obtida.

Estados independentes: **S** = critério especificado na fonte; **I** = controle ou entregável implementado no escopo completo; **T** = execução relevante preservada para esse escopo; **V** = validação autorizada e revisão do gate. `✓` exige prova do estado inteiro, `—` significa ausente; resultados parciais ficam descritos no resumo de ameaças e não promovem o critério inteiro. Nenhuma linha abaixo possui `I`, `T` ou `V` completos. A evidência de `TASK-IDENTITY-HARDENING-004` cobre uma mitigação específica de sessões por mudança de privilégios, não o reset de senha nem um work order completo.

### SEC-WO-001 — entregáveis obrigatórios

| ID | Critério / ameaça e controle | Owner / Task de capability | Validação futura | Evidência necessária | S | I | T | V |
|---|---|---|---|---|:---:|:---:|:---:|:---:|
| WO-D1 | Threat model ponta a ponta de Cancellation, Return, Payment/provider/webhook, Refund, estoque, Notification e auditoria | SECURITY-VALIDATION-001 (rastreabilidade); capability Epics do fluxo | SECURITY-VALIDATION-004/005/006/007 | Modelo cobrindo todos os limites e fluxos, revisado com as implementações | ✓ | — | — | — |
| WO-D2 | Ativos, atores, trust boundaries, abusos, controles e risco residual | SECURITY-VALIDATION-001 (rastreabilidade); capability Epics do fluxo | SECURITY-VALIDATION-003/004/005/006/007 | Inventário e revisão de risco residual por cenário | ✓ | — | — | — |
| WO-D3 | Revisão explícita de IDOR/BOLA, tampering, mass assignment, privilege escalation, double/over-refund, replay/races, webhooks e falhas parciais, secrets/logs | CANCELLATION-001/002; RETURN-002/004; REFUND-003/004/005/006; IDENTITY-HARDENING-005 | SECURITY-VALIDATION-003/004/005/006 | Casos adversariais e resultado por vetor, inclusive ausência de vazamento | ✓ | — | — | — |
| WO-D4 | Testes determinísticos unitários, integração, persistência, concorrência e idempotência | REFUND-003/004/005/006; CANCELLATION-002; RETURN-002/004; STOCK-COMPENSATION-002/003 | SECURITY-VALIDATION-004/005/006 | Suites executadas com resultados e ambientes registrados | ✓ | — | — | — |
| WO-D5 | Mock/sandbox do provedor em ambiente autorizado | REFUND-001/005/006; INFRASTRUCTURE-READINESS-002 | SECURITY-VALIDATION-004/005/007 | Contrato, autorização do ambiente, execução mock/sandbox; nenhuma transação real | ✓ | — | — | — |
| WO-D6 | Reconciliação, crash/restart e fault injection | REFUND-006; MESSAGING-RELIABILITY-003/005; OPERATIONS-READINESS-004 | SECURITY-VALIDATION-006 | Execuções de falha/restart e reconciliação com resultado persistido | ✓ | — | — | — |
| WO-D7 | Ameaça → requisito → controle → teste → resultado → risco residual | SECURITY-VALIDATION-001 (matriz); capability Epics (controles) | SECURITY-VALIDATION-007 | Matriz preenchida com testes executados e risco por linha | ✓ | — | — | — |
| WO-D8 | Evidência do gate para cada invariante crítica | SECURITY-VALIDATION-007; owners das linhas WO-B | SECURITY-VALIDATION-007 | Pacote de revisão do gate e prova de cada WO-B | ✓ | — | — | — |

### SEC-WO-001 — release blockers explícitos

| ID | Ameaça / controle esperado | Owner / Task de capability | Validação futura | Evidência necessária | S | I | T | V |
|---|---|---|---|---|:---:|:---:|:---:|:---:|
| WO-B1 | Refund externo duplicado: obrigação única, attempts idempotentes | REFUND-003/004/005 | SECURITY-VALIDATION-004/006 | Persistência, replay concorrente e consulta ao provedor | ✓ | — | — | — |
| WO-B2 | Over-refund concorrente: allocation/valor autoritativo sob lock e constraint | REFUND-003/004 | SECURITY-VALIDATION-004/006 | Teste concorrente determinístico e invariantes financeiras | ✓ | — | — | — |
| WO-B3 | Cliente controla valor, Payment ou provider ID: derivação server-side | REFUND-004; CANCELLATION-001; RETURN-002 | SECURITY-VALIDATION-003/004 | API adversarial, autorização e persistência sem campos controlados pelo cliente | ✓ | — | — | — |
| WO-B4 | IDOR/BOLA em Cancellation, Return ou Refund: ownership e authority por caso de uso | CANCELLATION-001/002; RETURN-003/004; REFUND-004 | SECURITY-VALIDATION-003 | Casos cruzados por ator/objeto, respostas e ausência de efeito | ✓ | — | — | — |
| WO-B5 | Retry cego após timeout/resultado ambíguo: estado conservador e consulta | REFUND-005/006 | SECURITY-VALIDATION-004/006 | Fault injection de timeout e prova de não duplicação | ✓ | — | — | — |
| WO-B6 | Falso negativo de reconciliação (`RISK-FIN-006`): consulta autoritativa e bloqueio conservador | REFUND-006 | SECURITY-VALIDATION-006 | Casos de ausência/resposta ambígua do provedor e estado local | ✓ | — | — | — |
| WO-B7 | Obrigação perdida após crash/restart: ledger e recovery duráveis | REFUND-003/006; MESSAGING-RELIABILITY-003 | SECURITY-VALIDATION-006 | Persistência antes/depois de restart e recuperação sem perda | ✓ | — | — | — |
| WO-B8 | Webhook forjado altera finanças: autenticidade, correlação e deduplicação | REFUND-006 | SECURITY-VALIDATION-005 | Assinatura inválida, duplicação, fora de ordem e nenhuma mutação indevida | ✓ | — | — | — |
| WO-B9 | Completion prematuro: checklist causal verificado antes de concluir | COMPLETION-001/002/003; CANCELLATION-004 | SECURITY-VALIDATION-006/007 | Falhas parciais e prova de conclusão apenas após efeitos | ✓ | — | — | — |
| WO-B10 | Compensação/reintegração duplicada: movimento causal único | STOCK-COMPENSATION-001/002/003/004 | SECURITY-VALIDATION-006 | Replay/concorrência por quantidade e causa | ✓ | — | — | — |
| WO-B11 | Estado local irreconciliável com provedor: contrato de consulta e reconciliação | REFUND-001/006; OPERATIONS-READINESS-001/002 | SECURITY-VALIDATION-006/007 | Consulta mock/sandbox autorizada, divergência e trilha operacional | ✓ | — | — | — |

### SEC-IDENT-001 — análises obrigatórias

O [modelo Identity](../05-security/identity-public-endpoint-threat-model.md) especifica `ID-THR-07`–`ID-THR-18`, mas a implementação do fluxo público/integrado de password recovery e sua execução adversarial ainda faltam; a cobertura parcial do lifecycle002 está registrada na atualização Sprint15 abaixo. `PEND-TECH-001` possui [decisão parcial de código](../09-management/decisions/owner-recovery-code-policy-2026-11-06.md) e partes ainda pendentes; `002` está DECIDED sem integração comprovada; `003` e parâmetros operacionais continuam [pendentes](../09-management/pending-decisions.md).

| ID | Ameaça / controle esperado | Owner / Task de capability | Validação futura | Evidência necessária | S | I | T | V |
|---|---|---|---|---|:---:|:---:|:---:|:---:|
| IDENT-A1 | Enumeração por conteúdo/status/timing/entrega: resposta observável neutra | PASSWORD-RECOVERY-003/006; IDENTITY-HARDENING-003 | SECURITY-VALIDATION-002 | Casos com conta existente/inexistente, latência e falha de entrega (`ID-THR-07`) | ✓ | — | — | — |
| IDENT-A2 | Entropia, brute force e abuso distribuído: código seguro e limiter compartilhado | PASSWORD-RECOVERY-001/002/004; IDENTITY-HARDENING-002 | SECURITY-VALIDATION-002 | Entropia aprovada, tentativas e testes multi-instância (`ID-THR-08`) | ✓ | — | — | — |
| IDENT-A3 | Repouso/comparação: representação segura do código e comparação segura/constante | PASSWORD-RECOVERY-002/004 | SECURITY-VALIDATION-002 | Schema, comparação segura/constante e inspeção de vazamento (`ID-THR-09`) | ✓ | — | — | — |
| IDENT-A4 | Replay, envio duplo, consumo concorrente e reutilização: uso único atômico | PASSWORD-RECOVERY-002/004/005 | SECURITY-VALIDATION-002 | Execuções paralelas e prova de um único consumo (`ID-THR-10`) | ✓ | — | — | — |
| IDENT-A5 | Reemissão concorrente e invalidação anterior: política aprovada | PASSWORD-RECOVERY-001/002/003 | SECURITY-VALIDATION-002 | Decisão registrada e testes de múltiplas emissões (`ID-THR-11`) | ✓ | — | — | — |
| IDENT-A6 | Exaustão de tentativas e rate limiting entre instâncias: estado compartilhado | PASSWORD-RECOVERY-002/004; IDENTITY-HARDENING-002 | SECURITY-VALIDATION-002 | Contadores persistentes, expiração e carga distribuída (`ID-THR-12`) | ✓ | — | — | — |
| IDENT-A7 | E-mail comprometido, atrasado ou destinatário incorreto: entrega mínima/observável | PASSWORD-RECOVERY-006 | SECURITY-VALIDATION-002 | Falhas, atraso, destino e conteúdo em mock/sandbox (`ID-THR-13`) | ✓ | — | — | — |
| IDENT-A8 | CSRF, fixation e sessões após reset: controles de sessão e política aprovada | PASSWORD-RECOVERY-005; IDENTITY-HARDENING-004 | SECURITY-VALIDATION-002/003 | CSRF/fixation e revogação pós-reset conforme `PEND-TECH-002` (`ID-THR-14`) | ✓ | — | — | — |
| IDENT-A9 | Bypass da política de senha/mass assignment: validação e DTO explícito | PASSWORD-RECOVERY-005 | SECURITY-VALIDATION-002/003 | Payloads indevidos, senha inválida e nenhuma alteração (`ID-THR-15`) | ✓ | — | — | — |
| IDENT-A10 | Segredos/PII em logs/auditoria: sanitização ponta a ponta | PASSWORD-RECOVERY-006; IDENTITY-HARDENING-005; OPERATIONS-READINESS-002 | SECURITY-VALIDATION-002 | Logs, audit, proxy/APM sem código/senha/cookie/e-mail indevido (`ID-THR-16`) | ✓ | — | — | — |
| IDENT-A11 | Race entre validação, troca de senha e outro validador: transação atômica | PASSWORD-RECOVERY-004/005 | SECURITY-VALIDATION-002 | Interleavings controlados e um único resultado (`ID-THR-17`) | ✓ | — | — | — |
| IDENT-A12 | Abuso de suporte/admin: least privilege, nenhum acesso ao segredo e auditoria | PASSWORD-RECOVERY-007; PEND-SEC-002 DECIDED, fluxo público/procedimento/testes pendentes; SECURITY-VALIDATION-001 preservou a lacuna | SECURITY-VALIDATION-003/007 | Procedimento e testes da [fronteira orientativa aprovada](../09-management/decisions/owner-recovery-support-policy-2026-11-06.md) (`ID-THR-18`); sem fluxo administrativo de recovery, evidência efetiva pendente | ✓ | — | — | — |

### SEC-IDENT-001 — controles obrigatórios

| ID | Controle / ameaça | Owner / Task de capability | Validação futura | Evidência necessária | S | I | T | V |
|---|---|---|---|---|:---:|:---:|:---:|:---:|
| IDENT-C1 | Gerar código criptograficamente seguro | PASSWORD-RECOVERY-002; decisão PASSWORD-RECOVERY-001 | SECURITY-VALIDATION-002 | Gerador, entropia aprovada e testes (`ID-THR-08`) | ✓ | — | — | — |
| IDENT-C2 | Processo server-side curto e de uso único | PASSWORD-RECOVERY-002/004 | SECURITY-VALIDATION-002 | Estado, expiração e replay (`ID-THR-10/12`) | ✓ | — | — | — |
| IDENT-C3 | Evitar persistir código em texto puro | PASSWORD-RECOVERY-002/004 | SECURITY-VALIDATION-002 | Schema, leitura de dados e comparação (`ID-THR-09`) | ✓ | — | — | — |
| IDENT-C4 | Resposta pública genérica e comportamento observável consistente | PASSWORD-RECOVERY-003/006 | SECURITY-VALIDATION-002 | Conteúdo/status/timing/entrega (`ID-THR-07`) | ✓ | — | — | — |
| IDENT-C5 | Contadores persistentes e expiração server-side | PASSWORD-RECOVERY-002/004 | SECURITY-VALIDATION-002 | Exaustão e restart/múltiplas instâncias (`ID-THR-12`) | ✓ | — | — | — |
| IDENT-C6 | Limitar solicitação, reenvio e validação | IDENTITY-HARDENING-002; PASSWORD-RECOVERY-003/004 | SECURITY-VALIDATION-002 | Casos distribuídos e limiares aprovados (`ID-THR-08/12`) | ✓ | — | — | — |
| IDENT-C7 | Consumir código atomicamente com troca de senha | PASSWORD-RECOVERY-004/005 | SECURITY-VALIDATION-002 | Concorrência/falha transacional (`ID-THR-10/17`) | ✓ | — | — | — |
| IDENT-C8 | Invalidar códigos substituídos conforme política | PASSWORD-RECOVERY-001/002/003 | SECURITY-VALIDATION-002 | Decisão e emissões simultâneas (`ID-THR-11`) | ✓ | — | — | — |
| IDENT-C9 | Auditoria sanitizada e eventos estruturados | PASSWORD-RECOVERY-006; IDENTITY-HARDENING-005 | SECURITY-VALIDATION-002 | Eventos com correlação e ausência de dados sensíveis (`ID-THR-16`) | ✓ | — | — | — |
| IDENT-C10 | Aplicar política vigente de senha | PASSWORD-RECOVERY-005 | SECURITY-VALIDATION-002 | Senhas válidas/inválidas e tentativas de bypass (`ID-THR-15`) | ✓ | — | — | — |
| IDENT-C11 | Política decidida; implementar e testar revogação de todas as sessões ativas | PASSWORD-RECOVERY-001/005; `PEND-TECH-002` | SECURITY-VALIDATION-002/003 | Decisão autorizada e testes de sessões antigas após reset (`ID-THR-14`) | ✓ | — | — | — |

### Riscos transversais e lacunas de ownership

O [registro de riscos](../09-management/risks.md) mantém seus próprios estados. `RISK-FIN-001`–`006` se ligam a WO-B1/B2/B3/B5/B6/B7/B8/B11 e aos testes `SECURITY-VALIDATION-004/005/006`; `RISK-SEC-001` a IDENT-A1–A12/C1–C11; `RISK-SEC-002` à mitigação de sessão abaixo e a IDENT-A8/C11 apenas no escopo **distinto** de reset; `RISK-SEC-003`–`008` às linhas de Identity, autenticação e infraestrutura abaixo e a `SECURITY-VALIDATION-002/003/007`. `RISK-ARCH-001`/`CONF-011` exigem a matriz de `MESSAGING-RELIABILITY-001` e validação de redelivery em `MESSAGING-RELIABILITY-005`; `RISK-OPS-001` exige sinais/recovery de `OPERATIONS-READINESS-001/002/004`; `RISK-DATA-001` exige classificação/retenção e validação de logs/dados em `OPERATIONS-READINESS-003` e `SECURITY-VALIDATION-007`. Os vínculos são índices para trabalho futuro, não encerram os riscos.

`IDENT-A12` possui `TASK-PASSWORD-RECOVERY-007`, ainda BLOCKED pelo fluxo público integrado/procedimento e testes; `PEND-SEC-002` foi decidido como orientação apenas em 2026-11-06. A lacuna de evidência continua aberta. `SECURITY-VALIDATION-003/007` farão a validação, e nenhum fluxo administrativo foi criado por esta matriz. Os deliverables WO-D1/D2/D7/D8 também dependem da implementação futura das capabilities e de revisão formal, não se completam com este índice. Os PENDs e `PEND-SEC-001` permanecem abertos.

## Resumo de ameaças e evidências já disponíveis

| Ameaça/invariante | Requisito | Controle esperado | Arquivo/teste atual | Evidência de execução | Estado / risco residual |
|---|---|---|---|---|---|
| autenticação, sessão e CSRF da API atual | NFR-005 | sessão server-side, fixation protection, CSRF cookie/header, deny-by-default | `IdentitySecurityConfigurationTest`, `AuthenticationInfrastructureTest`, `AuthenticationServiceTest` | [QG-005](../../support/evidence/testing/task-quality-gate-005-2026-09-27.md): cookie/header e 33 testes dirigidos/adjacentes; [QG-004](../../support/evidence/testing/task-quality-gate-004-2026-09-28.md): suíte backend integral 595/0/0/0 no SHA registrado | PARTIAL para release; testes locais passaram, mas não cobrem password recovery nem comprovam staging/controles operacionais |
| authorities removidas permanecerem em sessão ativa | NFR-005/013; RISK-SEC-002 | revogação imediata da sessão ou revalidação/versionamento autoritativo após mudança de roles/permissions | `UserManagementServiceTest`, `IdentityTransactionalIntegrationTest`, `IdentitySessionRevocationIntegrationTest` e `IdentitySecurityConfigurationTest` | [execução de TASK-IDENTITY-HARDENING-004](../../support/evidence/security/task-identity-hardening-004-2026-09-23.md): duas sessões JDBC revogadas após redução, rollback em falha e auditoria sanitizada | MITIGAÇÃO IMPLEMENTADA / REVISADA pelo owner em 2026-09-24; requisições já em andamento não são canceladas; RISK-SEC-002 continua OPEN |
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
| brute force/replay/race do código | FR-011; BR-030; NFR-012/013 | segredo seguro, limites persistentes, consumo atômico e uso único | nenhum | nenhuma | REQUIRED / NOT IMPLEMENTED; PEND-TECH-001 parcialmente decidido, quota por identidade/nova emissão/falha segura aprovadas; edge/IP pendente, prova concorrente ausente |
| vazamento de código/senha/PII | BR-031; NFR-004/008/012 | armazenamento seguro, logs/auditoria sanitizados | nenhum teste de recovery | nenhuma | REQUIRED / NOT IMPLEMENTED |
| sessões ativas após reset | NFR-012; SEC-IDENT-001 | política decidida e execução atômica de revogação | `SpringSessionAdapterTest` prova capacidade existente, não integração com reset | decisão do owner em 2026-11-05; sem teste de integração com reset | PEND-TECH-002 DECIDED; implementação/validação REQUIRED / NOT IMPLEMENTED |

## Gate atual

- `SEC-WO-001`: OPEN; bloqueia produção dos fluxos capazes de produzir Refund.
- `SEC-IDENT-001`: obrigatório antes de password recovery ser considerado production-ready.
- `RISK-SEC-002` tem mitigação implementada e revisada pelo owner em 2026-09-24; o risco residual permanece OPEN e não foi aceito. Não há release gate formal específico para esse risco.
- `RISK-SEC-003`–`RISK-SEC-008` permanecem riscos ou lacunas de validação com a classificação explícita no registro canônico; não são todos vulnerabilidades exploradas ou confirmadas.
- a evidência histórica de cobrança atual não encerra nenhum desses gates.


## Sprint15 — cobertura parcial, sem fechamento de controle transversal

Recovery002 possui evidência local de lifecycle/secret storage, rotação, orçamento, quota entre instâncias, single-use/rollback, tempo pós-comparação e fail-closed. [Contrato](../03-architecture/password-recovery-lifecycle.md). Essa cobertura é PARTIAL para os controles de ID-THR08–12; não altera os gates globais de SEC-IDENT001 nem significa implementação do fluxo público. Metadata de intenção não comprova entrega; consumo local não é reset/sessões. Demais células históricas/futuras permanecem em seus escopos, incluindo suporte/admin: a política orientativa foi decidida posteriormente, mas procedimento e validação permanecem pendentes.
