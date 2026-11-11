# Sprint 17 — Operação administrativa de Return

## Estado, baseline e objetivo

COMPLETED / Phase 17 reconciliada localmente em 2026-11-11. Execução retomada em 2026-11-10 e concluída em 2026-11-11 após planejamento local em 2026-11-09 no worktree `.worktrees/sprint-12` sobre o HEAD histórico `3f0d8747a55eae7c9616ff463b9b204e41a6ef7b` e os diffs revisados das Sprints 13–16. A revisão da Sprint 16 concluiu Return002 após verificar 37 hashes e a regressão de 694 testes em 172 suítes, com timeout Hikari efêmero. [Review da Sprint 16](../../../support/evidence/testing/phase-17-sprint-16-2026-11-09.md) · [Manifesto da Sprint 16](../../../support/evidence/testing/sprint-16-source-manifest.json)

Entregar os comandos administrativos autorizados de Return. A loja pode registrar análise e autorização, recebimento formal, chegada excepcional, inspeção e resolução estruturada, com guardas e auditoria por ação.

## Commitment e entrada

| Task | Issue existente | Resultado esperado |
| --- | --- | --- |
| [TASK-RETURN-004](../implementation/epics/EPIC-RETURN/tasks/TASK-RETURN-004-process-receipt-inspection-resolution.md) | [#161](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/161) | Operação administrativa local protegida, fatos separados por linha, transições válidas e trilha auditável. |

Return004 é a única READY. Return001 e Return002 estão DONE e PEND-TECH-007 foi decidido para o MVP. O inventário local permanece com 25 Done, 1 Ready, 8 com dependências abertas e 45 Blocked, total de 79. Return003 aguarda a definição da fronteira dos sete dias corridos e do fuso. A validação jurídica continua como gate de release. [Contrato revisado de Return001](../implementation/epics/EPIC-RETURN/tasks/TASK-RETURN-001-resolve-return-state-contract.md) · [Decisões pendentes](../pending-decisions.md)

## Fronteira de implementação

- Usar a fundação de Return na fronteira Order. Comandos, serviço de aplicação e controller administrativo verificam ator e autoridade no backend. Reusar a coordenação da fundação com lock Order → Return quando necessário, reler estado e quantidade e revalidar guardas e autorização antes de escrever. Registrar ator, ação, correlação, instante e referências de evidência aplicáveis. [Contrato da fundação](../../03-architecture/return-foundation-contract.md)
- Cadastrar permissões específicas de cada ação administrativa e concedê-las ao OWNER conforme o catálogo vigente. O caminho condicional de operador exige autoridade efetiva. EMPLOYEE e MANAGER permanecem reservados, e a evidência da Sprint se limita à operação real de OWNER e às guardas de permissão. Uma autoridade sintética em teste comprova somente a guarda. [Arquitetura de segurança](../../05-security/security-architecture.md)
- Manter análise e autorização distintas. A análise preserva compromissos existentes. A autorização revalida elegibilidade e quantidade sob lock. Recebimento formal exige linha ativa autorizada e fato físico de toda a linha. Ele conserva o consumo de elegibilidade e as demais obrigações. Inspeção e resolução são fatos posteriores distintos por linha. Resultado físico, resolução e evidência vêm de ações autorizadas. Ausência de resolução aprovada mantém avaliação com motivo auditável. [Matriz de Return001](../implementation/epics/EPIC-RETURN/tasks/TASK-RETURN-001-resolve-return-state-contract.md)
- Registrar chegada antes de autorização, após retirada ou desistência, ou sem linha correspondente, como exceção auditável e visível à análise autorizada. Distinguir vínculo verificado de vínculo incerto. O registro preserva o estado do processo e os totais comprometidos e consumidos. Quando o vínculo comprova chegada física, a guarda de ausência para retirada ou desistência precisa respeitar esse fato. Vínculo incerto segue em análise. Procedimento de destinação ou regularização física segue fora deste recorte. [Decisão de chegada excepcional](../decisions/phase-6-decision-register.md#chegada-fora-do-fluxo-de-return-2026-11-09)
- O escopo termina nos fatos administrativos locais. Solicitação e consulta do cliente pertencem a Return003. Originação de efeitos de Refund, estoque, Exchange, notificações e Completion segue nas tarefas dependentes. O teste local pode iniciar Return pela fundação, usando fixtures sem abrir a rota pública ao cliente.

## Validação e saída

Cobrir os quatro critérios de Return004 com testes de API, aplicação e persistência PostgreSQL 18. Validar OWNER real e negação a cliente, operador sem autoridade e ação fora do escopo da autoridade. Testar payload com tentativa de forjar ator, vínculo ou estado. Demonstrar recebimento e inspeção separados, rejeição de linha alheia ou obsoleta, reentrega sem efeitos duplicados, rollback sem mudança parcial, projeção mista e exceção com vínculo certo, incerto ou ausente. Conferir auditoria e a ausência de efeitos externos, financeiros e de estoque.

Executar focais de autorização, estado, concorrência e auditoria, além de `ArchitectureVerificationTest`. Se houver migrations aditivas de Order ou Identity, verificar upgrade e contagem esperada de migrations em PostgreSQL real. Executar regressão backend com `mvnw.cmd -q -Dspring.datasource.hikari.connection-timeout=1000 clean test` na raiz do backend e `graphify update .` na raiz do worktree após alterações de código. Registrar comandos, resultados e alcance. O timeout Hikari é efêmero para teste. BUG-TEST-001 segue OPEN.

AGENT-16 executa Return004 e registra evidências dos quatro critérios de aceite e do DoD. AGENT-17 verifica de forma independente os comandos, guardas, evidências e limites antes de reconciliar a Sprint. GitHub permanece PENDING / NOT VERIFIED. RELEASE NOT READY.

## Saída da Phase 16

Return004 DONE local após review independente. Os quatro critérios e o DoD têm evidência local. A correção do motivo factual foi validada em 43 focais de sete suítes e em regressão integral nova de 717 testes em 175 suítes, ambas com exit 0 e zero failures, errors e skips. PostgreSQL 18.6 real, timeout Hikari efêmero de 1000 ms e BUG-TEST-001 OPEN. O resultado anterior de 715 testes conserva exit indisponível e manifesto próprios. Graphify final exit 0. O manifesto atual lista 20 fontes, com sete sobreposições versionadas sobre os 37 hashes anteriores. AGENT-17 recebe a revisão independente. [Evidência por AC e DoD](../../../support/evidence/testing/sprint-17-return-administration.md) · [Manifesto](../../../support/evidence/testing/sprint-17-source-manifest.json).

## Saída Phase 17 — 2026-11-11

Quatro AC e cinco itens de DoD aceitos tecnicamente. Inventário: 26 Done, 0 Ready, 8 com dependências abertas e 45 Blocked, total79. Return003 aguarda cutoff/fuso; Return005 mantém Refund004/Notification001. Nenhuma sucessora promovida ou Sprint18 aberta. AGENT-15 reavalia entradas reais. GitHub PENDING / NOT VERIFIED; RELEASE NOT READY. [Review](../../../support/evidence/testing/phase-17-sprint-17-2026-11-11.md).
