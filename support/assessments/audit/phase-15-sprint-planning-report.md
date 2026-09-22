# Phase 15 — Sprint Planning Report

## 1. Executive Summary

A Phase 15 preparou e publicou a primeira Sprint de implementação do Spacefit sem executar a Phase 16 e sem alterar application code, migrations/schema ou infraestrutura funcional. A Etapa A produziu o plano local; a Etapa B, autorizada explicitamente pelo owner, projetou somente a Sprint aprovada no GitHub Project.

O plano contém cinco Tasks comprometidas: duas para remover as causas estruturais dos 38 errors históricos do backend, duas para fundações imediatas de segurança de Identity e uma para consolidar rastreabilidade de segurança. `TASK-QUALITY-GATE-003` permanece candidata condicional; 68 Tasks foram explicitamente adiadas. O [Sprint Plan canônico](../../../docs/09-management/sprints/sprint-01.md) está `PLANNED — PUBLISHED / PHASE 16 NOT AUTHORIZED`.

## 2. Baseline

### Git

- branch inicial: `feat/estruct-front`;
- HEAD: `bd226b858db77ff892c1203b69bda0e6c0c73c66`;
- commit HEAD: `docs: complete GitHub project setup phase 14`;
- origin: `https://github.com/Victorgabrielcruz/SPACE-FIT.git`;
- working tree antes da preparação: limpo;
- Phase 14 versionada no HEAD: confirmada.

### Planejamento canônico

- 15 Epics;
- 74 Tasks e 74 IDs únicos;
- 7 `READY`;
- 17 `READY WITH OPEN DEPENDENCIES`;
- 50 `BLOCKED`;
- 55 `CRITICAL`;
- 19 `HIGH`.

### GitHub Project

O Project privado [Spacefit — Implementation Control](https://github.com/users/Victorgabrielcruz/projects/5) foi verificado por leitura, sem mutação:

- 15 Epic tracker Issues e 74 Task Issues;
- 89 itens da Phase 14;
- 74 relações parent/sub-issue;
- 138 relações HARD canônicas normalizadas em 135 dependências nativas acíclicas;
- 7 Tasks em `Ready`, 17 em `Backlog`, 50 em `Blocked` e 15 Epics em `Backlog`;
- labels `security-critical`, `release-gate` e `external-dependency` presentes;
- views `Phase 13 — Execution`, `Ready`, `Blocked`, `Epics` e `Security & Release` presentes;
- campo operacional equivalente a Type: `Plan Item`;
- nenhum campo Sprint/Iteration existente antes da Phase 15.

O verificador read-only da Phase 14 foi executado sem exceção, e a inspeção autenticada do Project confirmou os totais e a lista das sete Tasks `Ready`. Não foi detectada divergência impeditiva entre a projeção remota e a baseline local. Após autorização, a Phase 15 acrescentou 1 campo `Sprint`, 1 opção `Sprint 1`, 5 atribuições e 1 view, sem mudar status ou as demais propriedades canônicas.

## 3. Inputs

Foram usados:

- [AGENTS.md](../../../AGENTS.md);
- documentação canônica e [Phase 11 Final Audit](phase-11-final-audit-report.md);
- [Phase 12 Implementation Epics](phase-12-implementation-epics-report.md);
- [Phase 13 Task Breakdown](phase-13-task-breakdown-report.md);
- [Phase 14 GitHub Project Setup](phase-14-github-project-setup-report.md) e seus artefatos;
- [epic-roadmap](../../../docs/09-management/implementation/epic-roadmap.md), [task-index](../../../docs/09-management/implementation/task-index.md), os 15 Epic overviews e as 74 especificações `TASK-*.md`;
- [pending decisions](../../../docs/09-management/pending-decisions.md), [conflicts](../../../docs/09-management/conflicts.md), [risks](../../../docs/09-management/risks.md) e [technical debt](../../../docs/09-management/technical-debt.md);
- [security requirements](../../../docs/05-security/security-requirements.md) e [security evidence matrix](../../../docs/06-quality/security-evidence-matrix.md);
- estado atual do Git e estado read-only do GitHub Project;
- consultas Graphify dirigidas a Quality Gate, Identity, Order e Security Validation.

## 4. Planning Method

A análise não usou score, horas, story points ou velocity. Cada candidata foi avaliada qualitativamente por hard dependencies, poder de desbloqueio, Quality Gate, segurança, release gates, risco arquitetural, caráter foundational, independência, evidência necessária, redução de incerteza e paralelização segura.

Fluxo aplicado:

1. baseline Git e Phase 14;
2. Graphify first;
3. inventário e leitura de todos os Epics/Tasks;
4. contraste com PENDs, conflitos, riscos e security gates;
5. análise das 7 `READY` e das 17 `READY WITH OPEN DEPENDENCIES`;
6. formação do subgrafo e das execution lanes;
7. seleção controlada e definição de change control;
8. proposta de projeção no GitHub, aprovação explícita do owner, publicação restrita e validação read-only após reload.

## 5. Candidate Analysis

### Sete Tasks `READY`

| Task | Resultado | Fundamentação |
|---|---|---|
| TASK-QUALITY-GATE-001 | Selecionada | Remove 33 errors históricos de bootstrap de Payment/JPA slices e restaura feedback estrutural. |
| TASK-QUALITY-GATE-002 | Selecionada | Remove 5 errors históricos de `event_publication` sem decidir a divisão futura de mensageria. |
| TASK-IDENTITY-HARDENING-001 | Selecionada | Threat model foundational para controles futuros, sem depender de parâmetros ainda pendentes. |
| TASK-IDENTITY-HARDENING-004 | Selecionada | Trata RISK-SEC-002 confirmado com escopo independente do password reset. |
| TASK-SECURITY-VALIDATION-001 | Selecionada | Mantém a trilha ameaça → requisito → controle → teste → resultado → risco residual. |
| TASK-ORDER-ALIGNMENT-001 | Adiada | Fundamental, mas introduz lifecycle/migration e exige inspeção SQL sobre gate historicamente instável. |
| TASK-ORDER-ALIGNMENT-003 | Adiada | Superfície ampla de dados/API/frontend/finanças e release legal; deve seguir gate restaurado e coordenação com ORDER-001. |

### Dezessete Tasks `READY WITH OPEN DEPENDENCIES`

Somente `TASK-QUALITY-GATE-003` foi mantida como candidata condicional porque sua resolução desbloqueia diretamente QG-004. Ela não foi comprometida: a precedência 403 versus 400 continua `UNVERIFIED` e pode exigir decisão do owner.

As outras 16 foram adiadas porque suas conclusões dependem de predecessor ainda não executado, PEND, owner, provider, ambiente, contrato legal, parâmetros operacionais ou arquitetura ainda não decidida. Trabalho parcial possível não foi usado como justificativa para assumir uma Task que não pode ser concluída integralmente.

## 6. Selected Tasks

| Ordem | Task | Epic | Prioridade | Lane | Resultado esperado |
|---:|---|---|---|---|---|
| 1A | TASK-QUALITY-GATE-001 | EPIC-QUALITY-GATE | CRITICAL | Backend Quality Gate | Bootstrap Payment/JPA slice alinhado e evidenciado. |
| 1B | TASK-QUALITY-GATE-002 | EPIC-QUALITY-GATE | CRITICAL | Backend Quality Gate | Event registry disponível em contextos modulares reais. |
| 1C | TASK-IDENTITY-HARDENING-001 | EPIC-IDENTITY-HARDENING | CRITICAL | Identity Security | Threat model completo sem números inventados. |
| 1D | TASK-IDENTITY-HARDENING-004 | EPIC-IDENTITY-HARDENING | HIGH | Identity Security | Authorities antigas deixam de operar após redução de privilégio. |
| 2 | TASK-SECURITY-VALIDATION-001 | EPIC-SECURITY-VALIDATION | CRITICAL | Security Evidence | Matriz atualizada com evidência real e gaps preservados. |

As cinco Tasks estão canonicamente `READY`. Nenhuma foi marcada `IN_PROGRESS` ou `DONE`.

## 7. Rejected/Deferred Candidates

- **68 adiadas:** 2 `READY`, 16 `READY WITH OPEN DEPENDENCIES` e 50 `BLOCKED`.
- **1 condicional:** QG-003, fora do compromisso e da publicação inicial.
- QG-004 é target de desbloqueio, não compromisso.
- Order Alignment continua como próxima frente prioritária depois de uma baseline de testes confiável; o adiamento não reduz sua prioridade canônica.
- As demais candidatas abertas permanecem no backlog porque conclusão parcial não atende à política de escopo controlável.

A lista e os motivos individualizados estão nas seções 7 e 8 do [Sprint Plan](../../../docs/09-management/sprints/sprint-01.md).

## 8. Dependency Analysis

Não existe HARD interno entre as cinco Tasks comprometidas. Há dois tipos de sincronização:

- SECURITY-VALIDATION-001 absorve o threat model e as evidências de IDENTITY-HARDENING-001/004;
- a integração da Sprint exige os resultados dirigidos de QG-001/QG-002 antes da conclusão documental/evidencial.

QG-001, QG-002 e a candidata QG-003 são os três HARD de QG-004. IDENTITY-001 desbloqueia a cadeia IDENTITY-002/003/005; IDENTITY-004 é predecessor de validações futuras de privilege boundaries. Nenhuma das três relações reversas normalizadas na Phase 14 participa do subgrafo e nenhum ciclo operacional foi recriado.

## 9. Parallelization Analysis

- **Lane A:** QG-001 e QG-002 em paralelo.
- **Lane B:** IDENTITY-001 e IDENTITY-004 em paralelo.
- **Lane C:** SECURITY-001 inicia com inventário e sincroniza depois das Lanes A/B.

Pontos de sincronização: bootstrap corrigido; controles/evidências de Identity produzidos; matriz reconciliada. O ponto de integração técnica é a satisfação integral dos cinco DoDs, não o simples término de um timebox.

## 10. Quality Gate Analysis

A evidência backend 553/514/38/1/0 e frontend 70/70 é histórica. A Phase 15 não reexecutou testes e não afirma estado atual idêntico.

Priorizar QG-001/QG-002 antes de Order ou novos fluxos evita apoiar migrations, contratos financeiros e integração ampla sobre uma harness historicamente não confiável. O failure 403 versus 400 continua separado para não escolher comportamento apenas para obter verde. QG-004 continua `BLOCKED`; portanto, o Sprint Goal é deliberadamente mais restrito do que “backend gate completo verde”.

## 11. Security Analysis

- `SEC-WO-001`: preservado `OPEN / RELEASE BLOCKER`;
- `SEC-IDENT-001`: preservado como obrigatório e não satisfeito;
- `RISK-SEC-002`: foco de IDENTITY-004, sem encerramento nesta fase;
- `RISK-SEC-003`–`RISK-SEC-008`: inputs do threat model/matriz, sem reclassificação;
- nenhum teste adversarial foi executado;
- nenhuma evidência histórica foi promovida a evidência atual;
- SECURITY-001 não é mecanismo para encerrar gate sem controle e resultado real.

## 12. Pending Decision Analysis

Todos os 17 PENDs foram preservados. Nenhum bloqueia o início das cinco Tasks dentro dos limites documentados:

- PEND-TECH-001/002 limitam números e política de password reset, mas não impedem threat modeling nem a correção de sessões para role/status atual;
- PEND-TECH-010 não impede reparar o bootstrap atual de Modulith;
- PEND-OPS-001 impede thresholds arbitrários, não o inventário de ameaças/evidência;
- PEND-INFRA-001 impede staging, não testes locais autorizados;
- PEND-SEC-001 continua release blocker financeiro;
- PEND-TECH-005/007/008/009, PEND-OPS-002 e PEND-LEGAL-001/002 sustentam o adiamento das cadeias provider, Return/Completion/locks, restore e Order/pós-venda.

A tabela completa start/implementation/validation/completion/release está no Sprint Plan. Se QG-003 não for resolvida por fontes canônicas, ela exigirá pendência/decisão explícita.

## 13. Risk Analysis

Riscos principais do plano:

- confundir baseline histórica com resultado atual;
- mascarar migrations/mappings ao reparar testes;
- promover QG-003 sem precedência normativa;
- confundir atualização da matriz com fechamento de security gate;
- expandir escopo para Order, provider, infraestrutura ou recovery;
- inventar capacidade por ausência de velocity;
- confiar em ausência SQL no Graphify apesar de TD-003;
- permitir drift entre Markdown e GitHub Project.

Cada risco recebeu um controle no Sprint Plan. Nenhum risco canônico foi aceito ou encerrado.

## 14. Sprint Goal

> Remover as duas causas estruturais conhecidas responsáveis pelos 38 errors históricos do backend e estabelecer as fundações imediatas de segurança de Identity, com threat model dos endpoints públicos, revogação/revalidação de sessões após redução de privilégios e rastreabilidade atualizada entre ameaça, controle e evidência.

## 15. Sprint Backlog Summary

- comprometidas aprovadas: 5;
- condicionais: 1;
- explicitamente adiadas: 68;
- prioridades comprometidas: 4 `CRITICAL`, 1 `HIGH`;
- Tasks `BLOCKED` comprometidas: 0;
- decisões inventadas: 0;
- duração/datas/velocity: não definidas.

## 16. GitHub Mapping Proposal

Como o Project não possuía campo Sprint/Iteration e não há calendário decidido, foi publicado:

1. campo single-select `Sprint`;
2. opção `Sprint 1`;
3. atribuição somente aos cinco Task items comprometidos;
4. [view `Sprint 1 — Execution`](https://github.com/users/Victorgabrielcruz/projects/5/views/11) filtrada por `plan-item:TASK sprint:"Sprint 1"`;
5. colunas `Status`, `Priority`, `Epic`, `Sprint` e `Plan Item`.

A ordem e as lanes permanecem no Markdown canônico. Não foi criado `Iteration` com datas porque isso inventaria calendário. Não foram criados assignee, estimate, milestone, score ou mudança de status.

## 17. Remote Changes Requiring Approval

O owner autorizou exatamente estas mutações, agora concluídas:

1. 1 campo Project single-select `Sprint` criado;
2. 1 opção `Sprint 1` criada;
3. 5 Task items atualizados para `Sprint = Sprint 1`;
4. 1 view `Sprint 1 — Execution` criada com o filtro/campos aprovados.

A validação após reload confirmou exatamente cinco itens: Issues `#111`, `#114`, `#147`, `#148` e `#163`, todas ainda em `Ready`. As Issues `#136` e `#138` de Order permaneceram sem Sprint, e a view `Phase 13 — Ready` preservou filtro e layout anteriores. A autorização não incluiu Phase 16, código, mudança de status, conclusão de Task, assignee, branch, commit, push, PR, merge ou deploy.

## 18. Validation

Validações executadas ou previstas para o fechamento desta preparação:

- inventário dos 15 Epics e 74 Tasks;
- unicidade dos 74 IDs;
- distribuição 7/17/50 e prioridade 55/19;
- leitura de todos os Epic overviews e Tasks;
- verificação de que as cinco comprometidas existem e estão `READY`;
- confirmação de que nenhuma `BLOCKED` entrou no compromisso;
- dependências HARD conhecidas e três arestas cíclicas preservadas somente documentalmente;
- PENDs, gates, prioridades e status preservados;
- links locais do Sprint Plan e deste relatório;
- consistência com task-index e Project remoto;
- publicação remota validada após reload: view `/projects/5/views/11`, filtro persistido, 5 itens e colunas aprovadas;
- Graphify consultado com TD-003 preservada;
- `git diff --check`, `git status` e `git diff --stat` ao final.

Testes de aplicação não pertencem à Phase 15 e não foram executados. `graphify update .` não é necessário porque nenhum application code foi modificado.

## 19. Handoff Package

O cold handoff é composto por:

- [Sprint 01](../../../docs/09-management/sprints/sprint-01.md): goal, backlog, ordem, lanes, blockers, evidências, completion e change control;
- este relatório: método, decisão de seleção e boundary de publicação;
- [task-index](../../../docs/09-management/implementation/task-index.md): inventário/status/prioridade/dependências;
- especificações canônicas das cinco Tasks;
- PENDs, riscos, conflitos, requisitos e matriz de segurança;
- relatório/artefatos da Phase 14 para a projeção remota.

Outra IA pode reconstruir o plano sem depender desta conversa.

## 20. Input for Phase 16

Phase 16, se futuramente autorizada de forma separada, recebe somente as cinco Tasks comprometidas e seus contratos. Deve iniciar validando ambiente/evidência atual, executar as lanes e preservar os synchronization points.

Não pode assumir que:

- a publicação da Phase 15 autoriza implementação;
- QG-003/QG-004 ou Order integram a Sprint;
- um PEND, risco, conflito ou Security Work Order foi resolvido;
- dados históricos de teste são atuais;
- duração, datas, capacidade, assignees, parâmetros ou ambientes externos foram decididos.

## 21. Final Conclusion

A Phase 15 está concluída e publicada. A seleção é pequena por coerência e risco, não por estimativa inventada: restaura os dois blockers estruturais mais evidentes, reduz um gap confirmado de Identity, cria o threat model que condiciona o trabalho seguinte e mantém a evidência auditável. Order e as demais cadeias continuam prioritárias no backlog, porém não devem iniciar antes da fundação de qualidade planejada.

A publicação remota restrita ocorreu e foi validada. Nenhuma execução da Phase 16 ocorreu.
