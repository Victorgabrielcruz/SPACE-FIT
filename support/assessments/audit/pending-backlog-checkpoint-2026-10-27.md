# Pending Decisions Resolution & Backlog Unlock — checkpoint

## Execution Status

RECONCILIATION COMPLETED WITH EXTERNAL TRACKING LIMITATION / OWNER DECISION PENDING. Investigação e administração fora de Sprint; nenhuma Phase 15–18, aplicação, migration ou infraestrutura alterada. Nenhuma Task marcada DONE neste run. Parar neste checkpoint, sem planejar Sprint 11.

## Starting Baseline

Baseline confirmada: Sprint 10 COMPLETED / PHASE 17 RECONCILED, `feat/sprint-10`, HEAD/upstream/origin `0ad69a89cb0126176e3db0254d51be7d4704db6c`, worktree `C:/Users/vgppl/AppData/Local/Temp/spacefit-sprint10-20261027`, limpo. Origin `https://github.com/Victorgabrielcruz/SPACE-FIT.git`; SHA remoto confirmado por `git ls-remote` em 2026-10-27. 79 Tasks: 17 Done / 0 Ready / 12 Ready with open dependencies / 50 Blocked.

Checkout original `C:/Users/vgppl/Documents/SPACE-FIT`: `feat/sprint-04`, `5ffa47ffeeb3ca19890bfd6af13ecc44e844d89e`; alterações preexistentes em `.env.example`, messaging, checkout Mercado Pago, production architecture, Graphify e infra/aws preservadas. Não constituem a baseline atual. Isolamento derivado do SHA confirmado, inicialmente em `.worktrees`, movido por Git para `C:/Users/vgppl/Documents/SPACE-FIT/.codex/worktrees/pending-backlog-20261027`, branch `chore/pending-backlog-reconciliation-20261027`. Nenhum arquivo desconhecido copiado/revertido. O sandbox exige execução elevada para escrita e operações Git nesse worktree protegido.

## Cancellation-001 Reassessment

Blocker anterior: “contrato completo de estados/resultados por efeito não aprovado”. Classificação **A/B/G**: decisões já aprovadas, representação técnica derivável e blocker genérico indevido. Phase 6 §1 aprova cancelamento integral direto pelo cliente em IN_PREPARATION, exclusão cancel×ship, confirmação local curta com processo/intenção durável, efeitos separados e estado geral derivado. FR-002, BR-002–007/027, ADR-001/003 e owner008/009 determinam elegibilidade, atores, consequências e conclusão.

[Derivação técnica](../../../docs/03-architecture/cancellation-contract.md): identidade única/causal por Order; intenção registrada distinta da confirmação local; satisfação de cada efeito sustentada por referência à authority original; ausência de evidência não satisfaz predicado; situação geral derivada; entrega externa de notificação separada. Nenhum novo estado financeiro, privilégio, retry ou liberação de obrigação. Os quatro AC são implementáveis nesse contrato; todos os cinco DoD continuam exigidos. Order Alignment 5/5 DONE; não há AC específico que necessite aprovação de enums completos de Refund/Return na Task 001.

Resultado: 001 READY, runtime NOT IMPLEMENTED. Confirmação atômica é 002; integração de efeitos é 003; finalização/reconciliação é 004 e Completion002/003. Não apresentar entrega isolada de 001 como FR-002 integral nem oferecer cancelamento funcional antes da integração segura. Nenhum AC/DoD ou out-of-scope removido.

## PEND Reconciliation

| ID investigado | Categoria | Anterior → final / autoridade e Tasks |
| --- | --- | --- |
| PEND-TECH-001 | A/C | PENDING → PENDING. Phase6§9 aprova código seguro, expiração, uso único e neutro; números e emissão concorrente não aprovados. Recovery001–004, IH002 e validação de segurança permanecem próprios |
| PEND-TECH-002 | C | PENDING → PENDING. Código invalidateAllForPrincipal comprova capacidade, não aprovação pós-reset. Recovery001/005; pergunta concreta abaixo |
| PEND-TECH-003 | A/C/D | PENDING → PENDING. E-mail já aprovado para recovery/Cancellation; 008/010 já aprovam durabilidade/boundary. Provider, proteção de conteúdo secreto recuperável e contrato integral ainda abertos conforme matriz de publicações. Notification001/003 e Recovery006; fake não prova integração real |
| PEND-TECH-004 | A/B/C | PENDING → PENDING. Phase6§2/ADR002 já definem obrigação e Attempts, estados financeiros conceituais e restrições. Nomes técnicos deriváveis; fechamento integral exige consolidar transições sem alterar direitos/obrigações e dependências de 006. Refund002/003 |
| PEND-TECH-005 | D | PENDING → PENDING. Refund001 exige evidência oficial do produto/API real; cobrança Orders API não prova Refund. Nenhuma chamada/pagamento/refund real; pesquisa específica permanece trabalho futuro |
| PEND-TECH-006 | A/B/C/D | PENDING → PENDING. Idempotência persistida, no máximo um ativo/ambíguo, reconciliação consultiva e sem retry automático já decididos. Recovery/lease/condições de nova tentativa ainda não podem ser aceitos por inferência; Refund002–006 e Messaging003 |
| PEND-TECH-007 | A/B/C | PENDING → PENDING. Recebimento/SELLABLE/HOLD/NO_REFUND fundamentado e Exchange equivalente já aprovados; matriz fina de atores/resoluções materiais continua em Return001/004. Não bloqueia tipos/referências/proteção genérica de Stock001; consumidores Stock003/004 mantidos |
| PEND-TECH-008 | A/E | DECIDED → DECIDED. Prompt atual e decisão canônica: business completion != external delivery. Checklist DONE; runtime ausente não reabre decisão |
| PEND-TECH-009 | A/E/G | DECIDED → DECIDED. Ordem global e revalidação preservadas; notas que ainda sugeriam locks pendentes corrigidas nas Tasks focais |
| PEND-TECH-010 | A/E/G | DECIDED → DECIDED. Registry interno/outbox externo; matriz001 DONE; Citation antiga não é blocker decisório de Cancellation003/Exchange002 |
| PEND-OPS-001 | A/B/C/D/G | PENDING → PENDING. Sinais proporcionais/Owner-Technical Operator já aprovados; inventário/processo Ops001 executável integralmente sem thresholds. Valores/config/alertas reais continuam nas Tasks posteriores |
| PEND-OPS-002 | C/D/F | PENDING → PENDING. Backup recuperável e retomada controlada já aprovados; tecnologia/RPO/RTO/retenção dependem de infra/owner. Ops003/004, sem drill realizado |
| PEND-INFRA-001 | C/D/E | PENDING → PENDING. Isolamento aprovado, plataforma/ownership/acessos concretos não resolvidos. Infra001–005 e staging validation; nenhum provisionamento autorizado neste run |
| PEND-DATA-001 | C/D/F | PENDING → PENDING. Retenção por classe aprovada; prazos/bases e anonimização dependem de evidência especializada. Não bloqueia todo desenvolvimento; não autoriza limpeza do Registry |
| PEND-LEGAL-001 | F | PENDING / RELEASE GATE → preservado. Prompt e owner2026-09-30: engenharia/homologação integral autorizadas, sem validação final presumida |
| PEND-LEGAL-002 | A/F | Produto DECIDED / validação contratual PENDING → preservado. Sem custódia, conta do lojista, chargeback comercial não assumido e logística física externa; defeito próprio separado. Dois registros jurídicos intactos |
| PEND-SEC-001 | E/F | OPEN / RELEASE BLOCKER → preservado. SEC-WO-001 requer controles e validação integral; documentação/local não fecha gate |
| PEND-SEC-002 | C/E | PENDING → PENDING. Poderes de suporte/admin não decididos; Recovery007 e evidência IDENT-A12 continuam bloqueados; nenhum bypass criado |

Nenhum PEND inteiro fechado por resolver uma parte. Classificação por Task, scope, AC, DoD e dependências preservada no [snapshot das 79 Tasks](../../evidence/management/pending-backlog-2026-10-27.json).

## Owner Decisions

Nenhuma decisão nova recebida nesta execução. Reconhecidas: Phase6, 008/009/010 e autorização jurídica de engenharia/homologação. O prompt atual autoriza a reconciliação e escolhas técnicas deriváveis; não aprova políticas novas. Recomendações abaixo permanecem PROPOSED.

## Technical Resolutions

1. Cancellation001: progresso técnico referenciado às authorities e predicados existentes, sem exigir enum financeiro completo; [contrato derivado](../../../docs/03-architecture/cancellation-contract.md).
2. Stock001: ADR003 e BR006/017/020–022 bastam aos quatro AC (tipos/mapping, causa, histórico e API genérica protegida). Sua Task não executa inspeção ou consumer de Return. PEND007 mantém regras detalhadas no consumer, sem bloquear a fundação. Tipos, constraints/índices aditivos e negação de criação genérica não ampliam direitos/permissões.
3. Ops001: inventário, owner ou gap, processo de seleção e redaction; AC explicitamente preserva PEND-OPS-001. Thresholds/alertas não são parte desse escopo. READY documental, não DONE e não autorização para implantar monitoramento.

## Dependency Corrections

Order Alignment001–005, Messaging001/002, QG001–005 e Completion001 DONE são reconhecidos nas entradas aplicáveis. Nenhuma Task downstream promovida só por um predecessor satisfeito. Cancellation002/003/004, Completion002/003, Stock002–004, Refund e demais consumidores mantêm predecessores reais.

Três ciclos de contrato já reconhecidos na [Phase 14](phase-14-github-project-setup-preparation.md) foram reconciliados nas especificações: Notification003 recebe contrato de Recovery006 como INPUT, não HARD de DONE; Return005 recebe contratos de Exchange001 e Stock003 como INPUT, não HARD inverso de DONE. As direções nativas permanecem: Recovery006 depende de Notification003; Exchange001 e Stock003 dependem de Return005. **Nenhuma das 140 arestas HARD nativas foi removida.** A validação integrada e os consumidores continuam no escopo/AC/DoD; esta correção de interface versus ordem de implementação não divide Tasks nem elimina testes.

Corrigidas notas: Cancellation003 não espera decisão010; Cancellation004 não espera checklist001 já DONE; Exchange002 não espera decisão009/010. IH003 não espera threat model001 já DONE, mas continua exigindo limiter002. IH005 não é bloqueada por thresholds fora do escopo: permanece dependência de cobertura integral de limiter/recovery ainda inexistentes para seu AC “cada operação tem outcome”. Instrumentação parcial não é promovida.

Provider falso só satisfaz verificações locais de contrato, sem dispensar os AC/DoD reais de Notification003, Refund001/005, staging ou Checkout002/003. Gates jurídicos/release separados; validação real continua HARD quando pertence à própria Task. Nenhum escopo/AC/DoD alterado, nova Issue/Task criada ou Sprint atribuída.

## Final Backlog / Ready Frontier

| Estado | Antes | Final |
| --- | ---: | ---: |
| Done | 17 | 17 |
| Ready | 0 | 3 |
| Ready with open dependencies | 12 | 9 |
| Blocked | 50 | 50 |
| Total único | 79 | 79 |

| Ready integral | Issue | Predecessores satisfeitos / gates aplicáveis |
| --- | --- | --- |
| TASK-CANCELLATION-001 | #100 | Order Alignment 5/5 DONE; 008/009/010 DECIDED; contrato derivado. Ownership/CSRF/idempotência/migrations/testes ainda exigidos na execução; sem release |
| TASK-STOCK-COMPENSATION-001 | #170 | Phase6/ADR003/BR e 009 suficientes; nenhum HARD nativo aberto. Proteção de causa/API, histórico e migrations/testes ainda exigidos; sem consumidores implementados |
| TASK-OPERATIONS-READINESS-001 | #131 | Fontes e owner funcional existentes; nenhum HARD nativo aberto. Inventário/processo sem valores finais; Ops001/DATA/infra/gates reais preservados |

Cancellation001 e Stock001 formam fundações coerentes de persistência/causalidade para cancelamento e compensação; Ops001 explicita sinais/owners e lacunas de operação. Isso não constitui seleção/planejamento de Sprint, capacidade ou compromisso de execução.

## Remaining Blockers / próxima decisão material

**PEND-TECH-002 — sessões após redefinição de senha.** Afeta Recovery001/005 diretamente e validação futura de Identity; responder apenas esse PEND não libera todo o recovery, pois parâmetros001, provider003 e limiter ainda permanecem.

Já aprovado: recuperação por código de e-mail, uso único, resposta neutra e senha segundo política vigente (Phase6§9, FR011, BR029–031). Lacuna exata: depois da troca bem-sucedida, uma sessão antiga em outro navegador continua autenticada? A capacidade `SpringSessionAdapter.invalidateAllForPrincipal` existe, mas foi usada/aprovada para alteração de acesso; isso não decide o comportamento pós-reset. AC de Recovery005 exige “sessões seguem decisão” e “falha parcial não fica silenciosa”. É decisão de segurança/usabilidade, pois define a continuidade de acesso, não o nome de um método.

| Alternativa proposta | Impacto |
| --- | --- |
| A — invalidar automaticamente todas as sessões anteriores e exigir novo login normal | Reduz persistência de acesso com cookie roubado; desconecta dispositivos legítimos. Recomendação técnica. A implementação deve impedir sucesso parcial e comprovar comportamento sob falha/concorrência; mecanismo transacional será verificado na Task |
| B — oferecer escolha explícita ao usuário sobre encerrar sessões existentes | Menor interrupção opcional, mas amplia UX/testes e pode preservar sessão comprometida; recuperação por suspeita de comprometimento exige tratamento seguro próprio. Não recomendada como default do MVP |

Referência externa pesquisada em 2026-10-27: [OWASP Forgot Password, User Resets Password](https://cheatsheetseries.owasp.org/cheatsheets/Forgot_Password_Cheat_Sheet.html#user-resets-password) admite escolha ou invalidação automática e recomenda login pelo mecanismo normal; o trecho de recuperação após comprometimento orienta invalidar sessões existentes. Fonte externa sustenta recomendação, não substitui decisão do owner.

**Pergunta ao owner:** para PEND-TECH-002, aprova A (invalidar automaticamente todas as sessões anteriores e exigir login normal após reset), ou prefere B (escolha explícita do usuário)? Nenhuma alternativa aplicada. A pergunta é necessária porque [AGENTS.md §2/14/34](../../../AGENTS.md) proíbe converter proposta em decisão e esta política permanece explicitamente PENDING na Phase6§9/PEND-TECH-002. Parar no checkpoint sem interpretar silêncio como aceite.

Outros próximos passos independentes: parâmetros001 com threat model/testes; proteção/provider003; pesquisa oficial de Refund005 antes de política006; contrato material Return007; decisões infra/ops e retenção. Ordem exata condicionada ao próximo desbloqueio útil, sem entrevista extensa ou nova Sprint automática.

## Validation / GitHub Project / Graphify / Evidence / Security / Release

Validação reproduzível: [script](../../evidence/generated/pending_backlog_validate.py) e [resultado](../../evidence/management/pending-backlog-validation.json). Inventário individual, unicidade, índice, AC/DoD inalterados, links relativos, grafo nativo acíclico, Ready sem HARD aberto, preservação de aplicação/migrations/infra/sprints/gates/jurídico e diff. Falhas intermediárias: primeira leitura remota corrigiu arrays PowerShell; escrita/Git do sandbox exigiram elevação; git show atingiu limite de caminho Windows e foi substituído por leitura de blob; a primeira validação encontrou o link para seu próprio resultado ainda não criado e a repetição passou após sua geração. Graphify explain não terminou e foi interrompido, query/path forneceram navegação, confirmada nas fontes. Ausência de caminho não comprova ausência de dependência.

79 Issues e 140 HARDs lidos por REST; [snapshot remoto](../../evidence/management/pending-backlog-remote.json). Issues alteradas recebem referência canônica e status de engenharia atual, preservando histórico. Project #5 via API indisponível: credencial sem `read:project`; campos não lidos/alterados, sem ampliar permissões. Não declarar Project reconciliado: #100/#170/#131 precisam campo Ready em sessão com acesso já autorizado; nenhuma Sprint deve ser atribuída.

`graphify update .` executado com sucesso: atualização AST de código/documentos e referências, 13.463 nodes / 36.501 edges / 542 communities na primeira passagem, sem custo de API. Corpus grande: visualização agregada, não HTML de todos os nodes. Enriquecimento semântico adicional dos 22 documentos foi delegado conforme a skill, mas a gravação do fragmento pelo agente ficou sem retorno e foi interrompida; nenhum fragmento semântico foi incorporado ou alegado concluído. O grafo é navegação; as conclusões foram verificadas nas fontes canônicas. Labels foram regenerados por hubs, sem nova rotulagem LLM. Token usage da tentativa semântica não disponível; o zero do relatório AST não representa medição de tokens dessa tentativa. Parser SQL conhecido: 46 migrations não extraídas por falta de tree_sitter_sql; migrations Catalog relevantes inspecionadas diretamente, nenhuma alterada. Testes de aplicação não executados: não houve código/contrato runtime/schema alterado; verificações são documentais e não comprovam runtime ou segurança global.

Completion Epic 1/3 DONE; runtime NOT IMPLEMENTED. Order Alignment5/5 DONE. CONF-011 e RISK-ARCH-001 preservados; SEC-WO-001 e SEC-IDENT-001 não fechados, PEND-SEC-001 OPEN / RELEASE BLOCKER. Cleanup Registry PROPOSED, sem Task automática. **RELEASE NOT READY** preservado, sem Phase18, staging externo/deploy, produção, provider financeiro real, webhook produtivo, secrets/permissões ou merge main.

## Git Status / Exact Continuation Baseline

Branch de reconciliação: `chore/pending-backlog-reconciliation-20261027`, worktree `C:/Users/vgppl/Documents/SPACE-FIT/.codex/worktrees/pending-backlog-20261027`. Publicação e SHA completo são verificados no encerramento e informados no handoff; esta evidência não incorpora seu próprio hash de commit. Upstream esperado após publicação: `origin/chore/pending-backlog-reconciliation-20261027`. Não modificar main ou histórico das Sprints.

Última Sprint concluída: **Sprint 10 — COMPLETED / PHASE 17 RECONCILED**, branch histórica `feat/sprint-10`, SHA `0ad69a89cb0126176e3db0254d51be7d4704db6c`. Continuar da branch de reconciliação publicada, não de `feat/sprint-04`; backlog **17/3/9/50, 79 total**, nenhuma Sprint11 planejada. Próximo checkpoint: resposta explícita a PEND-TECH-002 ou investigação independente autorizada; não iniciar implementação automaticamente. Limitação pendente: sincronização dos três campos Ready do Project por falta de escopo.
