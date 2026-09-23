# TASK-IDENTITY-HARDENING-001 — Execution Evidence

> **Classificação documental:** EVIDENCE / CURRENT FOR THE RECORDED WORKTREE. Este registro comprova a modelagem executada nesta Task; não comprova implementação nem eficácia operacional dos controles futuros e não encerra `SEC-IDENT-001`.

## Identification

- **Phase:** 16 — Sprint Execution
- **Sprint:** Sprint 1
- **Task:** `TASK-IDENTITY-HARDENING-001` — Modelar ameaças dos endpoints públicos de Identity
- **Epic:** `EPIC-IDENTITY-HARDENING`
- **Priority:** `CRITICAL`
- **GitHub Issue:** [#111](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/111)
- **Branch:** `feat/estruct-front`
- **Base HEAD:** `8841de3865bdd921a2a2f74050320866ad08fa25`
- **Execution date:** 2026-09-22, America/Sao_Paulo
- **Initial canonical/Project status:** `READY` / `Ready`
- **Final canonical/Project status:** `REVIEW` / `In review`

## Baseline and readiness

- O Base HEAD contém `TASK-QUALITY-GATE-001` e `TASK-QUALITY-GATE-002` persistidas no Git; a branch local coincidia com `origin/feat/estruct-front` antes desta execução.
- A Sprint 1 publicada continha as cinco Tasks committed; `#147` e `#148` estavam em `In review`, enquanto `#111`, `#114` e `#163` estavam em `Ready`.
- A Issue `#111` vinculava a especificação canônica correta, o Epic `#88`, prioridade `CRITICAL`, dependência `SOFT` em Password Recovery, dependência externa de evidência e ausência de blocker para modelagem.
- Não existe dependência HARD para iniciar `TASK-IDENTITY-HARDENING-001`.
- `PEND-TECH-001`, `PEND-TECH-002`, `PEND-TECH-003`, `PEND-OPS-001` e `PEND-INFRA-001` limitam implementação, validação ou release; nenhum impede o inventário e a matriz sem parâmetros.
- `SEC-IDENT-001`, `RISK-SEC-001`, `RISK-SEC-003`, `RISK-SEC-004`, `RISK-SEC-006` e `RISK-SEC-008` foram tratados como constraints/gates abertos, não como fatos resolvidos.
- Resultado do readiness gate: **PASS** para modelagem documental. Somente a Issue `#111` foi movida de `Ready` para `In progress` antes da alteração local.

## Graphify before the change

O Graphify foi usado antes da inspeção ampla por meio de `reflect`, `query`, `explain` e `path`, com vocabulário expandido para Identity, hardening, threat, abuse, public endpoints, login, registration, recovery, session, authorization, rate, controls e evidence.

O grafo local confirmou relações entre a Task, o Epic, o Sprint Plan, a matriz de evidência e componentes Identity. Não foi encontrado caminho direto entre o nó documental da Task e `AuthController`, o que foi tratado como limitação do grafo, não como ausência de implementação. A verificação exata continuou em fonte.

O runtime Graphify local foi reparado de `0.9.56` para `0.9.65` porque o ambiente anterior referenciava um Python inacessível. Essa correção ocorreu fora do código do repositório e não mudou decisões ou comportamento da aplicação.

## Sources inspected

- `AGENTS.md`, Sprint Plan, Phase 15 report, task index, epic roadmap, Epic e Task canônica;
- `FR-011`, `NFR-005`, `NFR-007`, `NFR-012`, `NFR-013`, `BR-029`, `BR-030`, `BR-031`, `UC-009`;
- `ADR-006`, `ADR-007`, pending decisions, conflicts, risks e security requirements;
- `AuthController`, `AuthenticationService`, `RegisterCustomerAccount`, `IdentityExceptionHandler`, `IdentityAuthenticationProvider`, `IdentitySecurityConfiguration`, DTOs e tipos de e-mail;
- testes `AuthControllerTest`, `AuthenticationServiceTest`, `AuthenticationInfrastructureTest`, `IdentitySecurityConfigurationTest`, `RegisterCustomerAccountTest` e `NormalizedEmailTest`;
- migrations Identity verificadas diretamente, incluindo unicidade de e-mail normalizado, counters/lockout e Spring Session JDBC.

## Findings preserved

- Login usa mensagem/status genéricos para falhas de credenciais e BCrypt dummy para conta ausente, mas equivalência de timing/efeitos ainda não possui evidência adversarial.
- O lockout atual é por conta e pode ser abusado para negação de serviço; não há limiter distribuído confirmado.
- Registro de e-mail existente devolve `409 EMAIL_ALREADY_REGISTERED`, diferença observável que permanece para `TASK-IDENTITY-HARDENING-003`.
- A consulta pública de registro distingue encontrado de `404` e devolve identificadores/status; authorization/capability específica não foi comprovada.
- Password recovery permanece `NOT IMPLEMENTED`; suas rotas e contratos HTTP não foram inventados.
- A ausência semântica de SQL no Graphify não foi usada como evidência; `TD-003` permanece aplicável.

## Deliverables

- [Threat model dos endpoints públicos de Identity](../../../docs/05-security/identity-public-endpoint-threat-model.md): 7 ativos, atores e 6 fronteiras; superfície atual/futura; 20 ameaças com controle, capability owner, evidência e risco residual; 15 cenários de teste; dependências e PENDs preservados.
- `SEC-IDENT-001` agora referencia o threat model e afirma explicitamente que o documento não fecha o gate.
- A matriz de evidências referencia o threat model como input, não como prova de implementação.
- Task canônica, Epic e task index foram reconciliados para `REVIEW`; contagem global resultante: 4 `READY`, 17 `READY WITH OPEN DEPENDENCIES`, 50 `BLOCKED` e 3 `REVIEW`, total 74.
- Os mapas `docs/README.md` e `support/README.md` foram atualizados sem duplicar o conteúdo canônico.

## Tests and validation

Não houve código de aplicação, migration, schema, contrato HTTP ou configuração alterados. Portanto, nenhuma suíte Maven foi adicionada, alterada ou executada por esta Task. A expectativa canônica é especificar cenários adversariais e concorrentes sem executá-los; os 15 cenários estão no threat model e permanecem destinados a ambiente local/isolado, mock ou sandbox autorizado.

Validações documentais executadas:

- unicidade e contagem de `ID-THR-01` a `ID-THR-20` e `ID-TEST-01` a `ID-TEST-15`;
- estrutura de todas as linhas da matriz com ameaça, controle, owner, evidência e risco residual;
- existência dos links Markdown locais introduzidos ou alterados;
- total de 74 Tasks e reconciliação de status no task index;
- presença explícita dos cinco PENDs aplicáveis, `SEC-IDENT-001`, `SEC-WO-001`, riscos e `TD-003`;
- `git diff --check` sem erro.

## Graphify after the change

Comando:

```powershell
graphify update .
```

Resultado final após incluir também esta evidência: concluído com `12548` nós, `33815` arestas e `520` comunidades; `graph.json`, `graph.html`, `GRAPH_REPORT.md`, labels e manifest foram atualizados. Consulta posterior encontrou `identity-public-endpoint-threat-model.md`, a Task canônica, o Epic e `TASK-SECURITY-VALIDATION-002` no grafo.

Limitação preservada: 41 arquivos SQL não contribuíram semanticamente porque `tree_sitter_sql` não está instalado. As migrations relevantes foram inspecionadas diretamente e `TD-003` continua aberto.

## Acceptance criteria and Definition of Done

| Condição | Resultado |
| --- | --- |
| endpoints públicos atuais/futuros classificados | PASS |
| cada ameaça mapeada a controle/owner/evidência | PASS — 20 linhas completas |
| nenhum valor/provider convertido em decisão | PASS |
| escopo sem ampliar decisões pendentes | PASS |
| cenários adversariais/concorrentes especificados, sem execução indevida | PASS — 15 cenários |
| migrations, contratos e segurança classificados quando aplicável | PASS; nenhuma alteração persistente/API |
| documentação, rastreabilidade, Graphify e evidência reconciliados | PASS |
| nenhum blocker oculto | PASS; blockers de implementação/release permanecem explícitos |

Completion gate: **PASS para `In review`**, não para `Done`.

## Open items and non-claims

- `SEC-IDENT-001` permanece obrigatório/não satisfeito até implementação e evidência real.
- `SEC-WO-001` permanece `OPEN / RELEASE BLOCKER` e não foi afetado.
- `PEND-TECH-001`, `PEND-TECH-002`, `PEND-TECH-003`, `PEND-OPS-001` e `PEND-INFRA-001` permanecem `PENDING`.
- `RISK-SEC-001`, `RISK-SEC-003`, `RISK-SEC-004`, `RISK-SEC-006` e `RISK-SEC-008` permanecem abertos/conforme o registro canônico.
- Nenhum threshold, window, cooldown, limite, storage, provider, WAF ou política de CAPTCHA foi aprovado.
- Nenhum teste ofensivo, deploy, Phase 17, commit ou push foi executado.

## Cold handoff

Outra IA deve começar pelo threat model e pela Task canônica. Ela pode determinar que `TASK-IDENTITY-HARDENING-001` está pronta para review, identificar a Issue `#111`, reproduzir as fontes verificadas, distinguir controles atuais de futuros, listar PENDs/riscos/gates e localizar todos os cenários requeridos sem depender desta conversa.

A próxima Task committed na ordem do Sprint Plan é `TASK-IDENTITY-HARDENING-004`, Issue `#114`, atualmente `READY`/`Ready`. Ela não possui dependência HARD; `PEND-TECH-002` continua fora de seu escopo porque a Task trata mudança atual de roles/status, não password reset. Esta evidência não autoriza iniciar a próxima Task.
