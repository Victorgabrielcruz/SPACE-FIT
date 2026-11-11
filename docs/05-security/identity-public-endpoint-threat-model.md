# Threat model dos endpoints públicos de Identity

> **Estado:** CURRENT THREAT MODEL / CONTROLS PARTIALLY IMPLEMENTED. Este documento satisfaz o artefato de modelagem de `TASK-IDENTITY-HARDENING-001`; ele não declara `SEC-IDENT-001`, riscos, PENDs ou controles futuros como encerrados.

## Objetivo e limites

Este threat model classifica a superfície pública atual de Identity e as operações futuras de password recovery, relacionando ativos, atores, fronteiras, abusos, controles, ownership de implementação/validação, evidência esperada e risco residual.

Inclui registro, consulta do registro assíncrono, login, descoberta da sessão, emissão de CSRF e as operações lógicas futuras de solicitar, reenviar, validar e consumir password recovery. `POST /api/v1/auth/logout` aparece somente como fronteira adjacente autenticada.

Não define rotas futuras, payloads, códigos HTTP, thresholds, janelas, cooldowns, quantidade ou alfabeto de códigos, duração, limites de tentativa, WAF, storage distribuído, Redis, provider de e-mail ou CAPTCHA obrigatório. Esses elementos continuam sujeitos às decisões e evidências registradas em `PEND-TECH-001`, `PEND-TECH-003`, `PEND-OPS-001` e `PEND-INFRA-001`. `PEND-TECH-002` foi [decidido em 2026-11-05](../09-management/decisions/owner-recovery-session-policy-2026-11-05.md): revogação automática de todas as sessões e login normal; integração segura ainda não implementada/validada.

## Fontes e classificação

- **Esperado:** `FR-011`, `NFR-005`, `NFR-007`, `NFR-012`, `NFR-013`, `BR-029`, `BR-030`, `BR-031`, `UC-009`, `ADR-006` e `ADR-007`.
- **Implementado e verificado em fonte:** `AuthController`, `AuthenticationService`, `RegisterCustomerAccount`, `IdentityAuthenticationProvider`, `IdentitySecurityConfiguration`, DTOs públicos, testes de Identity e migrations de Identity.
- **Gates e risco:** `SEC-IDENT-001`, `RISK-SEC-001`, `RISK-SEC-003`, `RISK-SEC-004`, `RISK-SEC-006` e `RISK-SEC-008`.
- **Planejamento:** `EPIC-IDENTITY-HARDENING` e suas Tasks; este documento não substitui as especificações canônicas das Tasks.
- **Limitação:** migrations foram verificadas diretamente. A ausência de um elemento no Graphify não foi usada como prova de ausência em SQL, preservando `TD-003`.

## Ativos

| ID | Ativo | Consequência principal de comprometimento |
| --- | --- | --- |
| ID-ASSET-01 | existência e estado de contas | enumeração, phishing direcionado e abuso de suporte |
| ID-ASSET-02 | senha e material de recuperação | tomada de conta e persistência do atacante |
| ID-ASSET-03 | sessão, cookie e authorities | impersonação, replay e uso de privilégios obsoletos |
| ID-ASSET-04 | disponibilidade de hashing, banco e mensageria | exaustão de recursos e negação de serviço |
| ID-ASSET-05 | dados pessoais e identificadores de registro | exposição, correlação e consulta indevida de estado |
| ID-ASSET-06 | contadores, expiração e estado de uso único | bypass de limite, replay e race de consumo |
| ID-ASSET-07 | logs, auditoria, métricas e correlação | vazamento de segredo/PII ou incapacidade de investigar abuso |

## Atores

| Ator | Capacidade considerada |
| --- | --- |
| visitante legítimo | registrar, autenticar, consultar seu fluxo e futuramente recuperar acesso |
| atacante remoto não autenticado | automatizar requisições, distribuir origem e identidade, medir respostas e explorar custo |
| atacante com conta ou cookie comprometido | operar a sessão, testar replay e explorar privilege snapshot |
| pessoa com acesso ao e-mail | receber ou interceptar material futuro de recovery |
| operador/suporte | observar telemetria ou executar procedimentos autorizados sem acessar segredos |
| infraestrutura externa | edge/proxy, armazenamento compartilhado e provider futuro de e-mail; configuração ainda depende do ambiente |

## Fronteiras de confiança

1. **Navegador → edge/TLS:** origem, IP e sinais de transporte entram por infraestrutura ainda dependente de `PEND-INFRA-001`.
2. **Edge → aplicação Identity:** o baseline determina proteção combinada no edge por origem/IP e na aplicação por identidade normalizada, sem escolher tecnologia ou parâmetros.
3. **Aplicação → PostgreSQL:** contas, lockout e sessões atuais são persistentes; o lifecycle de recovery ainda não existe.
4. **Aplicação → publicação/mensageria:** registro atual publica solicitação assíncrona; disponibilidade e amplificação precisam ser consideradas sem alterar a boundary de Messaging.
5. **Aplicação → e-mail:** fronteira futura, dependente de `PEND-TECH-003`; respostas públicas não podem refletir existência, entrega ou falha do destinatário.
6. **Operação/suporte → dados e ações:** acesso deve ser mínimo, auditável e incapaz de expor ou reutilizar segredo de recovery.

## Inventário e classificação da superfície

| Operação | Estado | Exposição/custo | Controles atuais confirmados | Lacuna relevante |
| --- | --- | --- | --- | --- |
| `GET /api/v1/auth/csrf` | CONFIRMED / PUBLIC | emite token e pode criar/manter sessão anônima; permite amplificação de sessão | CSRF cookie/header, resposta `no-store`, allowlist CORS | limiter e evidência operacional não confirmados |
| `POST /api/v1/auth/register` | CONFIRMED / PUBLIC / SENSITIVE | valida PII, normaliza e-mail, executa hash, persiste conta e publica registro | validação e tamanhos, rejeição de campos desconhecidos, normalização, índice único, CSRF, `no-store` | e-mail existente produz `409 EMAIL_ALREADY_REGISTERED`; não há limiter distribuído comprovado |
| `GET /api/v1/auth/registrations/{userId}` | CONFIRMED / PUBLIC / SENSITIVE READ | devolve `requestId`, `userId`, `customerId` e status quando encontrado | identificador UUID, resposta `no-store`, leitura sem segredo de senha/roles | resposta encontrado/`404` é distinguível; ownership ou capability token não estão comprovados |
| `POST /api/v1/auth/login` | CONFIRMED / PUBLIC / CRITICAL | consulta conta, executa BCrypt e pode gravar falha/lockout ou criar sessão | e-mail normalizado, erro público genérico, BCrypt dummy para conta ausente, lockout por conta, CSRF, session fixation protection, `no-store` | lockout pode causar DoS por identidade; não há limiter distribuído, telemetria dedicada ou prova de timing/efeitos equivalentes |
| `GET /api/v1/auth/session` | CONFIRMED / PUBLIC / SESSION-BOUND | informa estado da sessão atual e, autenticado, IDs, roles e permissions | dados limitados à sessão corrente, sessão server-side, cookie protegido por configuração, `no-store` | replay/XSS e configuração real de deploy ainda exigem validação |
| `POST /api/v1/auth/logout` | CONFIRMED / AUTHENTICATED ADJACENT | encerra a sessão atual | autenticação, CSRF e invalidação server-side | a revogação por redução de privilégios foi implementada em `TASK-IDENTITY-HARDENING-004`; a política pós-reset está DECIDED em `PEND-TECH-002`; integração e prova pendentes |
| solicitar/reemitir recovery | EXPECTED / NOT IMPLEMENTED / PUBLIC / CRITICAL | consulta conta, cria estado e pode disparar e-mail | requisitos exigem resposta e comportamento observável neutros | rota, contrato, persistência, limiter, parâmetros, delivery e testes não existem |
| validar código de recovery | EXPECTED / NOT IMPLEMENTED / PUBLIC / CRITICAL | compara segredo e incrementa estado de tentativa | requisitos exigem segredo seguro, expiração, limite persistente e operação concorrente segura | todos os controles de execução dependem de Tasks futuras e `PEND-TECH-001` |
| consumir recovery/resetar senha | EXPECTED / NOT IMPLEMENTED / PUBLIC / CRITICAL | troca credencial e encerra lifecycle de recovery | requisitos exigem consumo atômico, uso único, política de senha e auditoria sanitizada | revogar todas as sessões e exigir login normal conforme `PEND-TECH-002` DECIDED; implementação e evidência ausentes |

Nenhuma linha futura estabelece um contrato HTTP. A classificação descreve operações exigidas por `FR-011`/`UC-009`, não endpoints implementados.

## Matriz threat → control → owner → evidence

`Owner` abaixo identifica capability/Task responsável, não uma pessoa ou assignee. “Evidência atual” descreve somente o que foi verificado; “evidência de fechamento” é o artefato necessário antes de declarar o risco controlado.

| ID | Ameaça ou abuso | Controle atual/necessário | Owner | Evidência atual / evidência de fechamento | Risco residual e dependência |
| --- | --- | --- | --- | --- | --- |
| ID-THR-01 | enumeração no login por conteúdo/status | resposta genérica para credenciais inexistentes, inválidas, bloqueadas ou inativas | Identity atual; validação por `TASK-SECURITY-VALIDATION-002` | `IdentityExceptionHandler`, `AuthenticationInfrastructureTest` e `AuthControllerTest`; falta medição de tempo e efeitos | PARTIAL; timing e comportamento distribuído não validados |
| ID-THR-02 | enumeração de conta no registro | resposta e comportamento público endurecidos sem retirar integridade do índice único | `TASK-IDENTITY-HARDENING-003` | `409 EMAIL_ALREADY_REGISTERED` é confirmado e o índice único está na migration; falta contrato/teste neutro aprovado | OPEN; a Task não decide o novo contrato |
| ID-THR-03 | descoberta de registros por `userId` e diferença `200/404` | limitar a informação e provar autorização/capability adequada ao polling | `TASK-IDENTITY-HARDENING-003` | rota pública e DTO foram verificados; nenhum teste adversarial/ownership foi encontrado | OPEN; solução não decidida |
| ID-THR-04 | força bruta distribuída no login ou recovery | edge/IP combinado com limiter persistente por identidade normalizada | `TASK-INFRASTRUCTURE-READINESS-003` + `TASK-IDENTITY-HARDENING-002` | só o lockout por conta atual possui código/teste | OPEN; parâmetros dependem de `PEND-TECH-001`/`PEND-OPS-001`, edge de `PEND-INFRA-001` |
| ID-THR-05 | terceiro bloqueia conta conhecida por repetidas falhas | limiter composto, respostas neutras, sinais e política de falha que preserve disponibilidade | `TASK-IDENTITY-HARDENING-002/003/005` | `AuthenticationServiceTest` comprova lockout por conta; `RISK-SEC-003` registra o vetor | OPEN; não escolher semântica ou threshold nesta Task |
| ID-THR-06 | amplificação de CPU, banco, sessões ou mensagens por CSRF/login/registro | limites no edge e aplicação, backpressure coerente e observabilidade de custo/resultado | `TASK-IDENTITY-HARDENING-002/005`, Infrastructure e Operations | custos e chamadas são visíveis no código; não há evidência de limiter/alerta implantado | OPEN; `PEND-OPS-001` e ambiente externo |
| ID-THR-07 | enumeração no recovery por conteúdo, status, timing ou efeito de e-mail | resposta pública genérica e comportamento observável equivalente, inclusive falha/delay do provider | `TASK-PASSWORD-RECOVERY-003/006` + `TASK-IDENTITY-HARDENING-003` | somente requisitos `BR-029`/`NFR-012`; implementação inexistente | REQUIRED / NOT IMPLEMENTED; provider `PEND-TECH-003` |
| ID-THR-08 | adivinhação/brute force do código | código criptograficamente seguro, entropia aprovada, tentativas persistentes e limiter distribuído | `TASK-PASSWORD-RECOVERY-001/002/004` + `TASK-IDENTITY-HARDENING-002` | Sprint15: lifecycle local, BCrypt12, quota/rotação/tentativas/single-use e locks PostgreSQL implementados; ver contrato/evidência002 | PARTIAL — somente lifecycle isolado; endpoint/IP/provider, consumo junto de reset/sessões e validação pública permanecem pendentes |
| ID-THR-09 | código armazenado ou comparado de forma insegura | não persistir texto puro quando evitável e usar representação/comparação seguras | `TASK-PASSWORD-RECOVERY-002/004` | Sprint15: lifecycle local, BCrypt12, quota/rotação/tentativas/single-use e locks PostgreSQL implementados; ver contrato/evidência002 | PARTIAL — somente lifecycle isolado; endpoint/IP/provider, consumo junto de reset/sessões e validação pública permanecem pendentes |
| ID-THR-10 | replay, duplo envio ou validação concorrente reutiliza código | lifecycle server-side, uso único e consumo atômico com troca da senha | `TASK-PASSWORD-RECOVERY-002/004/005` | Sprint15: lifecycle local, BCrypt12, quota/rotação/tentativas/single-use e locks PostgreSQL implementados; ver contrato/evidência002 | PARTIAL — somente lifecycle isolado; endpoint/IP/provider, consumo junto de reset/sessões e validação pública permanecem pendentes |
| ID-THR-11 | emissões concorrentes deixam múltiplos códigos válidos | regra aprovada de substituição e invalidação atômica do estado anterior | `TASK-PASSWORD-RECOVERY-001/002/003` | Sprint15: lifecycle local, BCrypt12, quota/rotação/tentativas/single-use e locks PostgreSQL implementados; ver contrato/evidência002 | PARTIAL — somente lifecycle isolado; endpoint/IP/provider, consumo junto de reset/sessões e validação pública permanecem pendentes |
| ID-THR-12 | múltiplas instâncias contornam tentativas, expiração ou limiter | estado autoritativo e compartilhado com atualização atômica; clock server-side | `TASK-PASSWORD-RECOVERY-002/004` + `TASK-IDENTITY-HARDENING-002` | Sprint15: lifecycle local, BCrypt12, quota/rotação/tentativas/single-use e locks PostgreSQL implementados; ver contrato/evidência002 | PARTIAL — somente lifecycle isolado; endpoint/IP/provider, consumo junto de reset/sessões e validação pública permanecem pendentes |
| ID-THR-13 | e-mail comprometido, atrasado ou entregue ao destinatário incorreto | segredo curto, uso único, expiração server-side, conteúdo mínimo e delivery observável sem vazar estado | `TASK-PASSWORD-RECOVERY-006` | requisitos em `SEC-IDENT-001`; integração inexistente | OPEN; provider `PEND-TECH-003`; validade aprovada parcialmente em `PEND-TECH-001`, sem implementação |
| ID-THR-14 | CSRF, fixation ou sessão antiga permanece útil após reset | CSRF onde aplicável, rotação/fixation protection e política aprovada de revogação pós-reset | `TASK-PASSWORD-RECOVERY-005` + `TASK-IDENTITY-HARDENING-004` | CSRF/fixation e capacidade de invalidar sessão atual existem; integração com reset não | PARTIAL; política `PEND-TECH-002` DECIDED, integração não validada; `RISK-SEC-004` continua |
| ID-THR-15 | bypass de política de senha ou mass assignment | validar política vigente e aceitar somente campos explícitos | `TASK-PASSWORD-RECOVERY-005` + Identity API | DTOs atuais rejeitam campos desconhecidos; recovery inexistente | REQUIRED para recovery; não copiar payload atual por inferência |
| ID-THR-16 | código, senha, e-mail, cookie ou estado sensível em logs/auditoria | DTOs protegidos, audit sanitizado, redaction ponta a ponta e testes de ausência | `TASK-PASSWORD-RECOVERY-006`, `TASK-IDENTITY-HARDENING-005`, Operations | DTOs atuais protegem `toString`; cadeia externa não validada | PARTIAL / DEPLOYMENT VALIDATION; `RISK-SEC-008` |
| ID-THR-17 | race entre validação, troca da senha e outro validador | transação/lock/constraint que torne consumo e troca uma única decisão atômica | `TASK-PASSWORD-RECOVERY-004/005` | requisito em `SEC-IDENT-001`; nenhuma persistência recovery | REQUIRED / NOT IMPLEMENTED; estratégia concreta não decidida |
| ID-THR-18 | suporte/admin contorna controles ou expõe segredo | suporte somente orientativo conforme [decisão PEND-SEC-002](../09-management/decisions/owner-recovery-support-policy-2026-11-06.md), sem acesso ao segredo ou fluxo administrativo de recovery | PASSWORD-RECOVERY-007 + Security Validation | política DECIDED; procedimento/fluxo público integrado e testes ainda ausentes | OPEN; não criar ação administrativa nem concluir por decisão documental |
| ID-THR-19 | replay do cookie ou sessão operada por XSS | cookie seguro, HTTPS, rotação, revogação e defesa do frontend/host | `TASK-IDENTITY-HARDENING-004` + Infrastructure/Security Validation | testes atuais cobrem partes de cookie/sessão; deploy e frontend não validados | PARTIAL; `RISK-SEC-004` e evidência externa |
| ID-THR-20 | origem CORS indevida ou configuração divergente em deploy | allowlist mínima por ambiente e validação do valor implantado | Infrastructure + `TASK-SECURITY-VALIDATION-002` | `IdentitySecurityConfigurationTest` cobre configuração de aplicação | PARTIAL / DEPLOYMENT VALIDATION; `RISK-SEC-006` |

## Requisitos de concorrência e multi-instância

- Contadores, expiração e estado de uso único de recovery devem sobreviver a restart e ser autoritativos entre instâncias; memória local isolada não satisfaz o requisito.
- Validação concorrente não pode permitir que dois consumidores observem sucesso para o mesmo processo.
- Emissão/reemissão concorrente precisa obedecer uma política aprovada para o processo anterior; esta política ainda não foi decidida.
- Consumo do recovery e substituição da senha formam uma fronteira atômica. Falha parcial não pode deixar código consumido com senha antiga nem senha nova com código reutilizável.
- A proteção em camadas exige edge/IP e aplicação/identidade, mas não define produto, storage, algoritmo ou reação a indisponibilidade.
- Idempotência externa de delivery e a boundary de Messaging permanecem fora desta Task.

## Sinais necessários, sem thresholds

Os seguintes sinais devem ser especificados/implementados por `TASK-IDENTITY-HARDENING-005` e Operations. A inclusão aqui não define limiar nem alerta final:

- volume e resultado por operação pública, ambiente e categoria de origem minimizada;
- tentativas por identidade normalizada protegida/pseudonimizada e por sinal de edge permitido;
- ativações de lockout, rejeições por limiter e distribuição entre instâncias;
- divergência de latência entre identidades existentes e ausentes, sem registrar e-mail bruto;
- emissão, reemissão, validação, expiração e consumo do recovery por estado agregado;
- duplicidade/replay/conflito concorrente e falha de transação;
- aceitação, atraso e falha de delivery sem registrar código, senha ou destinatário desnecessário;
- invalidação/rotação de sessão e falhas de autorização após mudança de autoridade;
- correlação sanitizada para investigação, sem cookie, token, senha ou código.

`PEND-OPS-001` continua necessário para ownership operacional, thresholds e reação.

## Cenários de teste requeridos

Estes cenários são especificação para Tasks de implementação/validação. Não foram executados nesta Task e não autorizam testes contra produção ou terceiros.

| ID | Cenário | Resultado requerido |
| --- | --- | --- |
| ID-TEST-01 | comparar login de conta ausente, senha incorreta, conta bloqueada e inativa | conteúdo/status equivalentes e timing/efeitos avaliados com método aprovado |
| ID-TEST-02 | registrar e-mail novo e existente, inclusive variantes de caixa/espaço | comportamento público aprovado, unicidade preservada e nenhuma duplicação por race |
| ID-TEST-03 | consultar status com ID válido, aleatório e pertencente a outro fluxo | nenhuma exposição além do contrato/ownership aprovado |
| ID-TEST-04 | distribuir login/registro entre origens, identidades e instâncias | camadas edge/IP e aplicação/identidade atuam conforme política aprovada |
| ID-TEST-05 | provocar lockout de identidade conhecida a partir de terceiro | disponibilidade e resposta seguem a semântica aprovada, com evidência observável |
| ID-TEST-06 | solicitar recovery para conta existente e ausente sob sucesso, atraso e falha do provider | resposta e efeitos observáveis não enumeram conta |
| ID-TEST-07 | repetir, adivinhar e distribuir validações de código | limites persistentes funcionam entre instâncias sem revelar segredo |
| ID-TEST-08 | validar simultaneamente o mesmo código | exatamente um consumo pode vencer; demais resultados são seguros e consistentes |
| ID-TEST-09 | emitir/reemitir simultaneamente | permanece somente o conjunto de processos permitido pela política aprovada |
| ID-TEST-10 | falhar entre consumo do código e troca da senha | rollback/recovery preserva atomicidade e não habilita replay |
| ID-TEST-11 | resetar senha com sessões ativas | todas as sessões antigas deixam de ser válidas, inclusive a atual; login normal e resultado seguro sob falha/concorrência conforme `PEND-TECH-002` DECIDED |
| ID-TEST-12 | injetar campos de role, estado, tentativas ou identidade no payload | mass assignment é rejeitado e a política de senha permanece autoritativa |
| ID-TEST-13 | inspecionar logs, auditoria, métricas e traces após todos os cenários | nenhum código, senha, cookie, token ou PII desnecessária é persistido |
| ID-TEST-14 | validar CORS/cookie/HTTPS no ambiente autorizado | configuração implantada corresponde ao baseline e não aceita origem indevida |
| ID-TEST-15 | simular indisponibilidade do limiter/storage compartilhado | comportamento de falha segue decisão explícita; nenhuma semântica é presumida aqui |

## Decisões e dependências preservadas

| Item | Impacto neste threat model | Bloqueio preservado |
| --- | --- | --- |
| `PEND-TECH-001` | formato/validade/orçamento e processo único/substituição decididos parcialmente em 2026-11-06; quota por identidade/nova emissão/falha segura aprovadas parcialmente; edge/IP pendente; concorrência local002 comprovada, fluxo público não validado | bloqueios restantes impedem implementação/validação final; decisão parcial não prova runtime |
| `PEND-TECH-002` | DECIDED: revogar todas as sessões após reset | decisão satisfeita; integração e testes ainda bloqueiam fechamento de ID-THR-14 |
| `PEND-TECH-003` | provider e delivery de e-mail | bloqueia integração/evidência externa, não o contrato de neutralidade |
| `PEND-OPS-001` | thresholds, ownership e reação operacional | bloqueia alertas/gate final, não a enumeração dos sinais |
| `PEND-INFRA-001` | plataforma de staging/edge | bloqueia validação representativa e configuração no edge |
| `SEC-IDENT-001` | exige controles e evidências reais de password recovery | permanece obrigatório e não satisfeito por este documento isoladamente |
| `SEC-WO-001` | release blocker financeiro | permanece OPEN e não é alterado por Identity |

## Conclusão e handoff

O inventário e a matriz tornam explícita a diferença entre controles atuais, controles obrigatórios ainda não implementados e decisões pendentes. `TASK-IDENTITY-HARDENING-001` fornece a base de entrada para `TASK-IDENTITY-HARDENING-002`, `TASK-IDENTITY-HARDENING-003`, `TASK-IDENTITY-HARDENING-005`, Password Recovery e `TASK-SECURITY-VALIDATION-002`, mas não torna nenhuma delas executável além das condições já registradas em suas próprias especificações.

O gate `SEC-IDENT-001` continua aberto até que implementação, testes autorizados e evidência de execução satisfaçam seus controles reais.


## Cobertura parcial do lifecycle — Sprint15

[Contrato isolado](../03-architecture/password-recovery-lifecycle.md): Recovery002 entrega domínio/persistência, proteção BCrypt12, quota histórica por identidade, rotação sem renovação de prazo/orçamento, single-use e fail-closed no controle local; testes PostgreSQL com duas instâncias e upgrade histórico dão evidência desse recorte. Estado OPEN de snapshot não é prova de validade. Baixa entropia e custo de hashing/locks são limites explícitos; não se declara resistência offline absoluta, neutralidade pública ou capacidade operacional.

SEC-IDENT-001 permanece obrigatório/bloqueante para produção, sem alteração do seu estado. PEND001/IP, provider003, suporte/admin e as integrações003–007 continuam nos próprios escopos. Quota metadata não é payload de entrega e consumo do lifecycle não implementa reset/sessões. Provas públicas/adversariais, entrega e redaction externa seguem pendentes. A atualização Sprint15 não aprovou suporte/admin nem fechou risco/gate. Posteriormente, o owner decidiu orientação apenas em PEND-SEC-002 (fonte no ID-THR-18); procedimento/validação continuam pendentes.
