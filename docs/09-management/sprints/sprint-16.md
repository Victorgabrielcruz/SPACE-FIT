# Sprint 16 — Fundação persistente de Return

## Estado, baseline e objetivo

COMPLETED. Phase 17 reconciliada localmente. Execução local concluída em 2026-11-09 sobre o HEAD histórico `3f0d8747a55eae7c9616ff463b9b204e41a6ef7b` no worktree `.worktrees/sprint-12`, com os diffs revisados das Sprints 13–15 e as decisões de Return consolidadas. Os [manifestos 13](../../../support/evidence/testing/sprint-13-source-manifest.json), [14](../../../support/evidence/testing/sprint-14-source-manifest.json) e [15](../../../support/evidence/testing/sprint-15-source-manifest.json) identificam as fontes das entregas locais anteriores.

Persistir Return e ReturnItem como agregado distinto de Order, com vínculo verificável à compra, contabilidade de elegibilidade e histórico causal. Entregar domínio, repositórios, mapeamento, migration aditiva e testes locais.

## Commitment e entrada

| Task | Issue existente | Resultado esperado |
| --- | --- | --- |
| [TASK-RETURN-002](../implementation/epics/EPIC-RETURN/tasks/TASK-RETURN-002-persist-return-items-and-quantities.md) | [#159](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/159) | Modelo persistente, estados e guardas aprovados, quantidades válidas sob concorrência e histórico preservado. |

[Return001](../implementation/epics/EPIC-RETURN/tasks/TASK-RETURN-001-resolve-return-state-contract.md) concluída após revisão independente e PEND-TECH-007 decidido no recorte do MVP. ORDER-ALIGNMENT-001/004 constam como DONE. AGENT-15 verificou os predecessores e promoveu somente Return002 de BLOCKED para READY. O inventário local passa a 24 Done, 1 Ready, 8 com dependências abertas e 46 Blocked, total de 79. A sincronização remota permanece pendente. Os gates jurídicos, financeiros e operacionais seguem os registros canônicos.

## Escopo e fronteiras

- Reusar a fronteira proprietária de Order e manter Return/ReturnItem separados do agregado de checkout. `orders.checkout_order` é a autoridade de cliente, estado e `delivered_at`. A origem da linha é `orders.checkout_order_item`, com chave composta `(order_id, cart_item_id)` e quantidade `BIGINT`. O contrato de checkout atual não expõe as linhas.
- Implementar porta de persistência e mapeamento JDBC com migration aditiva em `db/migration/order`, já configurado no Flyway. Validar FKs que garantam que Return e item pertencem ao mesmo pedido, quantidades positivas, estados consistentes e índices de consulta por pedido e linha. Preservar histórico e dados anteriores. Várias Returns podem referenciar o mesmo Order dentro da quantidade elegível.
- Para alterar compromissos, bloquear primeiro o Order no PostgreSQL, reler estado e itens atuais, recalcular quantidade comprometida e consumida por linha e só então gravar. Usar ordem Order → Return conforme PEND-TECH-009. Uma constraint por linha complementa a transação e não substitui a checagem do total entre Returns.
- Solicitação e revisão prévia mantêm quantidade disponível. Autorização compromete sob lock. Retirada libera somente o compromisso aplicável e preserva as outras linhas. A retirada da última linha sem chegada física encerra por desistência sem selo. Estados e fatos por linha precisam representar corretamente devoluções mistas. Chegada excepcional é um fato separado de `RECEIVED` e não muda quantidades ou estado por si. Sua evidência factual deve poder impedir retirada ou desistência quando vinculada à linha, conforme o contrato.
- O escopo de implementação termina na fundação. Rotas, concessão de permissões, fluxo operacional de registro da chegada ou do recebimento, inspeção, Refund, Exchange, estoque, notificações e Completion são tarefas próprias. A fundação deve preservar as fronteiras para esses consumidores.

## Validação e saída

Executar focais de domínio, persistência PostgreSQL 18 e migration com Testcontainers, além de `ArchitectureVerificationTest`. Cobrir associação cruzada rejeitada, quantidade zero/negativa e acima da elegível, duas transações concorrentes do mesmo pedido, repetição/rollback, retirada antes e após autorização, histórico, estados e projeção mista. Verificar upgrade a partir de Order existente, inclusive dados legados, e conferir a migration SQL diretamente devido a TD-003. Evidência de entrega incerta segue análise conforme Return001, sem autorização por inferência.

Executar a regressão backend com `mvnw.cmd -q -Dspring.datasource.hikari.connection-timeout=1000 clean test` a partir da raiz do backend e `graphify update .` na raiz do worktree após código. Registrar comando efetivo, resultados, configuração efêmera e limites. O parâmetro Hikari é de teste. BUG-TEST-001 segue OPEN. Validar contagem de migrations e ausência de skips nos testes que sustentam os critérios. A regressão histórica da Sprint 15 não cobre Return002.

Saída exige os quatro critérios de Return002 e seu DoD com evidência de migrations, concorrência, histórico e rastreabilidade. AGENT-17 fará a revisão separada após execução. AGENT-16 recebe somente Return002. Estado de release permanece RELEASE NOT READY.

## Saída da Phase 16

Return002 está em REVIEW. A fundação interna protege quantidades e trilha sob lock de Order e preserva a diferença entre retirada de linha, fechamento e análise quando a prova física é incompleta. Foram aprovados 15 testes focais em cinco suítes e 694 testes integrais em 172 suítes, ambos com exit 0 e zero failures, errors e skips em PostgreSQL 18.6. Graphify atualizado com exit 0. A regressão usou timeout Hikari efêmero de 1000 ms. BUG-TEST-001 segue OPEN. AGENT-17 recebe a evidência para revisão independente. GitHub PENDING / NOT VERIFIED. [Contrato](../../03-architecture/return-foundation-contract.md) · [Evidência por AC e DoD](../../../support/evidence/testing/sprint-16-return-foundation.md).

## Phase 17 — aceite local em 2026-11-09

Return002/#159 DONE técnico local com quatro critérios e cinco itens de DoD conferidos. Manifestos e XMLs confirmam 37 hashes, 15 focais e 694 testes de regressão em 172 suítes. A regressão usou timeout Hikari efêmero de 1000 ms. BUG-TEST-001 permanece OPEN. A autoridade da evidência física fica no chamador interno sob o lock raiz. [Review](../../../support/evidence/testing/phase-17-sprint-16-2026-11-09.md).

O inventário local tem 25 Done, 1 Ready, 8 com dependências abertas e 45 Blocked. Return004 está READY para planejamento. Return003 aguarda verificação de cutoff e fuso. GitHub PENDING / NOT VERIFIED. RELEASE NOT READY.
