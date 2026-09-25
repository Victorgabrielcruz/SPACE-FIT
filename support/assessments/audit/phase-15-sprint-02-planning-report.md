# Phase 15 — relatório de planejamento da Sprint 02 (2026-09-25)

## Estado e pré-condições

Planejamento focal da Sprint 2, limitado à Phase 15. Baseline Git antes da edição: `feat/sprint-02`, HEAD e `origin/feat/sprint-02` em `9d4272fa02e30a28f07e82b62be6f478cc178578`, working tree limpo. O plano anterior estava persistido no Git; nenhum commit ou push foi realizado aqui.

- Sprint 1: `COMPLETED`, cinco Tasks DONE no [plano histórico](../../../docs/09-management/sprints/sprint-01.md). A view remota `/projects/5/views/11` mostrou exatamente #111, #114, #147, #148 e #163 como Done, com `Sprint 1`.
- Phase 18: concluída em [RELEASE NOT READY](../../../docs/09-management/release-readiness.md); correção focal posterior de Catalog não mudou o resultado.
- Reentrada focal Phases 12–13: roadmap e task index persistidos em `75e8eea`/`9d4272f`, com 16 Epics, 79 Tasks (5 DONE, 5 READY, 16 READY WITH OPEN DEPENDENCIES, 53 BLOCKED). O commit `9d4272f` registra a reconciliação focal da Phase 14.
- Project remoto verificado por UI autenticada antes da publicação: view Phase 13 — Execution retornou 79 Tasks, 5 Done, 5 Ready, 16 Backlog e 53 Blocked; as cinco READY são as mesmas do task index. A API GitHub autenticada pelo Git credential não tinha `read:project`, razão para a verificação visual.
- Graphify foi consultado antes da leitura dirigida. Migrations/SQL exigem inspeção direta em futura implementação por `TD-003`.

## Método e seleção

Cada uma das cinco READY foi avaliada no [Sprint Plan 02](../../../docs/09-management/sprints/sprint-02.md) quanto a HARD, blockers, PEND, risco, segurança, aceite/DoD, evidência possível, release blocker, ordem e possibilidade qualitativa de conclusão. Não se inferiu velocity, timebox ou assignee. Foram comprometidas QG-003, QG-005 e PAYMENT-CHECKOUT-001, todas sem HARD aberto e com evidência local possível. ORDER-ALIGNMENT-001/003 foram adiadas, mantendo `READY`/`CRITICAL`. O conjunto reduzido considera a incerteza do CSRF e a amplitude de Payment 001.

QG-003 exige aceite formal do contrato 403 e da correção focal; nove testes históricos não equivalem a DONE. QG-005 exige causa e regressão segura, sem remover CSRF ou editar apenas asserts. Payment 001 limita seleção nova por implantação autorizada, preserva recovery anterior e não envolve secrets versionados, chamadas ao provider ou cobrança. As Tasks 002/003 de checkout e QG-004 permanecem BLOCKED e fora da Sprint. A relação entre as três committed é ordem preferida de integração, não HARD artificial.

## Publicação operacional

O pedido atual do owner autoriza explicitamente atualizar o campo/view Sprint do GitHub Project para a Sprint 2. A projeção autorizada é restrita à opção `Sprint 2` no campo single-select existente, atribuição dos itens #149, #180 e #177 e uma view `Sprint 2 — Execution` filtrada por `plan-item:TASK sprint:"Sprint 2"`. Nenhum outro item recebe Sprint 2; Sprint 1 não muda. Status, Issues, dependências, labels, Epics, prioridades, assignees e datas não mudam. O Project é camada de execução; especificações locais continuam canônicas.

**Resultado remoto:** opção `Sprint 2` acrescentada ao campo single-select existente; somente #149, #177 e #180 receberam o valor. A [view Sprint 2 — Execution](https://github.com/users/Victorgabrielcruz/projects/5/views/12) foi criada como tabela, com filtro `plan-item:TASK sprint:"Sprint 2"` e colunas Status, Sprint, Priority, Epic e Plan Item entre as exibidas. Após recarga, a view mostrou exatamente três linhas, todas `Ready`, `CRITICAL`, `TASK`, correspondentes ao Sprint Plan. O README operacional do Project foi atualizado para registrar o compromisso, a autoridade dos arquivos locais, `RELEASE NOT READY` e a ausência de Phase 16; o conteúdo persistiu após recarga.

## Gates e limitações preservados

O backend integral continua vermelho/não verificado até QG-004 executar sua suíte; o checkout real depende de 002/003, infraestrutura/staging, operação, segurança e gates legais. `PEND-INFRA-001`, `PEND-OPS-001`, `PEND-LEGAL-001/002`, `PEND-SEC-001`, demais PENDs, `SEC-WO-001` e riscos permanecem abertos. Nenhum release, deploy, cobrança ou teste de implementação ocorreu nesta Phase.

## Validação da Phase 15

Read-back concluído: exatamente três itens `Sprint 2` na view filtrada; as duas READY de Order, QG-004 e Payment 002/003 não aparecem no filtro e não receberam atribuição nesta Phase. A view Sprint 1 conservou as cinco Issues #111, #114, #147, #148 e #163 em `Done` com `Sprint 1`. `git hash-object docs/09-management/sprints/sprint-01.md` permaneceu `80b0e4baa809e81b8b49f26d88906645b14e7415`; nenhum diff nesse arquivo. `git diff --check` terminou com exit code 0 (somente aviso de conversão LF/CRLF de `docs/README.md`), e `git diff --stat` mostrou apenas `docs/README.md | 4 +++-` porque os três documentos novos ainda são untracked. A validação dos links relativos dos documentos afetados não encontrou destino ausente. `git status` final: README modificado e três Markdown novos, sem application code alterado. `HEAD` e `origin/feat/sprint-02` continuam em `9d4272fa02e30a28f07e82b62be6f478cc178578`; nenhum commit ou push. `graphify update .` não é requerido porque não houve mudança de código.
