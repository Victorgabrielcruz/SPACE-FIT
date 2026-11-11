# Checklists canônicos de Completion

## Autoridade e estado

DECIDED / NOT IMPLEMENTED. Consolidação de [TASK-COMPLETION-001](../09-management/implementation/epics/EPIC-COMPLETION/tasks/TASK-COMPLETION-001-resolve-completion-checklists.md), sem implementar selos, consumers ou efeitos. Fontes: [Phase 6](../09-management/decisions/phase-6-decision-register.md), [owner 008/009](../09-management/decisions/owner-completion-lock-coordination-2026-10-27.md), [FR-013](../02-requirements/functional-requirements.md#fr-013--selos-de-conclusão-dos-processos), [BR-027](../02-requirements/business-rules.md), [UC-003/010](../02-requirements/use-cases.md), ADRs [001](adr/ADR-001-simplified-order-and-post-sale-model.md), [002](adr/ADR-002-refund-obligation-ledger-and-concurrency.md), [003](adr/ADR-003-return-exchange-and-stock-semantics.md), [004](adr/ADR-004-durable-event-delivery-boundaries.md) e [007](adr/ADR-007-production-readiness-and-financial-recovery.md).

Este documento explicita predicados já aprovados. Não aprova novos estados de Cancellation/Return/Refund, contrato de provider, eventos/DTOs ou parâmetros de retry. Nomes de evidência abaixo são conceitos, não novas tabelas/interfaces. PEND-TECH-004–007 continuam nas capabilities respectivas. Ausência de implementação ou contrato não equivale a efeito satisfeito.

## Regra comum de satisfação

Cada item obrigatório aplicável exige evidência persistente da authority original, vinculada à mesma causa/processo/pedido. Completion referencia e consolida essa evidência; não redefine Refund, Exchange, Stock, Notification ou inspeção. Estado ausente, conflitante, resultado desconhecido ou obrigação de negócio pendente impede selo. Aplicabilidade deriva da resolução server-side autorizada; frontend, mensagem recebida isoladamente e marcação administrativa sem suporte não dispensam predicados.

Business completion != external delivery confirmation. O item de notificação obrigatória está satisfeito quando a intenção está duravelmente registrada e recuperável após falha/restart; provider aceitar/entregar não é requisito. Isso não permite concluir com Refund, estoque, inspeção, Exchange ou reconciliação obrigatórios pendentes. Um selo committed nunca precede a garantia de persistência recuperável da notificação. Nenhum envio externo ou lock de domínio deve atravessar essa entrega.

## CancellationCompletion

| Predicado obrigatório | Authority canônica / evidência causal | Impedimento ou não satisfação | Fonte aprovada |
| --- | --- | --- | --- |
| Cancelamento integral pré-envio decidido validamente | Order: estado CANCELLED e histórico da decisão, vinculado ao CancellationProcess; autorização e elegibilidade verificadas sob lock de Order | Order SHIPPED, estado incompatível, ownership inválido, disputa ainda não resolvida ou causa ausente | Phase 6 §1; FR-002; BR-002–005; ADR-001 |
| Refund obrigatório satisfeito conclusivamente | Refund: obrigação única pela intenção de Cancellation, valor autoritativo e resultado final comprovado; Payment/ledger continuam authorities financeiras | Apenas criar/enfileirar Refund/Attempt não conclui; provider pending, resultado desconhecido, reconciliação, saldo insuficiente ou obrigação válida em aberto impedem selo | Phase 6 §1–2; FR-007/008/013; BR-008–012/028; ADR-002 |
| Estoque da venda cancelada compensado uma única vez | Catalog: ONLINE_SALE_REVERSAL causal da ONLINE_SALE do pedido, com integridade e idempotência do movimento | Publicação sem efeito comprovado, duplicidade, saldo inconsistente ou compensação pendente; RETURN físico não substitui reversão de venda | Phase 6 §1; FR-002; BR-006; ADR-003 |
| Notificações obrigatórias registradas duravelmente | Notification e mecanismo durável aplicável: obrigação causal recuperável para destinatários/canais aprovados; Phase 6 prevê e-mail ao owner e ao cliente | Chamada sendEmail(), evento volátil ou evento sem obrigação/consumer recuperável não bastam. Falha externa depois do commit não invalida o predicado | Phase 6 §1; BR-007; owner PEND-TECH-008; ADR-004 |
| Nenhuma reconciliação obrigatória de negócio impeditiva | Authorities acima e Cancellation: resultados coerentes para a mesma causa, sem conflito financeiro/estoque ou efeito obrigatório ambíguo | Falta de resposta externa financeira não prova ausência de movimento. Pending de envio de notificação não se confunde com pending de negócio | FR-013; BR-010/011/027/028; owner008 |

O estado geral de Cancellation continua derivado de seus efeitos, conforme Phase 6. Esta consolidação não inventa enums nem transições intermediárias. O primeiro commit válido de cancel×ship vence; o perdedor relê e rejeita a transição incompatível. A persistência inicial de Cancellation e o cancelamento local não são, por si, CancellationCompletion.

## ReturnCompletion

| Predicado obrigatório, quando aplicável | Authority canônica / evidência causal | Impedimento ou não satisfação | Fonte aprovada |
| --- | --- | --- | --- |
| Recebimento, inspeção e resolução estáveis | Return/ReturnItem: recebimento físico, inspeção e resolução estruturada autorizada por item, ligados às quantidades do processo | Uma linha ativa aguardando devolução, `HOLD_FOR_EVALUATION`, resolução ambígua ou inspeção obrigatória ausente impede o selo. Solicitação, autorização e registro de chegada excepcional não equivalem ao recebimento formal. | Phase 6 §3; FR-004/005; BR-013–019; ADR-003 · [Decisão de chegada excepcional](../09-management/decisions/phase-6-decision-register.md#chegada-fora-do-fluxo-de-return-2026-11-09) |
| Refund exigido pela resolução satisfeito | Refund: no máximo um Refund agregado da Return, allocations imutáveis por ReturnItem, valor histórico e resultado conclusivo; só originado após recebimento/inspeção necessários | Ausência de obrigação quando exigida, valor incompatível, Attempt/resultado ambíguo ou reconciliação financeira pendente impedem selo. No MVP, item inspecionado sem resolução aprovada fica em `HOLD_FOR_EVALUATION`, sem selo. BR-018 exige fundamento estruturado e auditável para qualquer `NO_REFUND` que venha a ser aprovado. | Phase 6 §2–3; FR-005/007/008; BR-016/018/023/026/028; ADR-002 · [Decisão do MVP](../09-management/decisions/phase-6-decision-register.md#avaliação-de-item-sem-resolução-aprovada-no-mvp-2026-11-09) |
| Reintegração aplicável realizada uma única vez | Return autoriza pela inspeção; Catalog comprova movimento RETURN causal para mercadoria recebida, inspecionada e SELLABLE | NOT_SELLABLE não aumenta estoque vendável. Não exigir reintegração de item não vendável; não tratar ausência de decisão como dispensa | Phase 6 §3; FR-005; BR-017/018; ADR-003 |
| Exchanges aplicáveis entregues | ExchangeProcess: aceitação pelo owner, variante/reserva, SHIPPED com consumo e EXCHANGE_FULFILLMENT atômicos e exatamente uma vez; resultado terminal DELIVERED | Autorização, reserva ou mero envio não bastam. Não existe ExchangeCompletion no MVP | Phase 6 §4, especialmente PEND-004.7; FR-006; BR-020–022; ADR-003 |
| Notificações obrigatórias registradas duravelmente | Notification/mecanismo durável: intenção causal recuperável de notificações exigidas pelo fluxo aprovado | Não inventar destinatário/canal obrigatório adicional. Provider pending/failure posterior não impede selo; obrigação continua observável e recuperável | FR-009/013; UC-008/010; BR-007; owner008; ADR-004 |
| Nenhuma pendência ou reconciliação obrigatória de negócio | Return e authorities dos efeitos aplicáveis, referenciadas pela mesma causa | HOLD, resolução sem suporte, conflito de quantidades, financeiro/estoque/Exchange ambíguos ou efeitos obrigatórios não comprovados impedem conclusão | Phase 6 §3–4; FR-013; BR-027/028 |

Não se presume toda Return refundable, sellable ou geradora de Exchange. A resolução aprovada determina os itens aplicáveis; não há cobrança/refund de diferença de Exchange no MVP. Cancelamento antes do recebimento libera quantidade conforme BR-015. A retirada da última linha sem nenhum recebimento encerra por desistência, sem `ReturnCompletion`. [Decisão do owner](../09-management/decisions/phase-6-decision-register.md#encerramento-por-desistência-antes-do-recebimento-2026-11-08). A [matriz de Return001](../09-management/implementation/epics/EPIC-RETURN/tasks/TASK-RETURN-001-resolve-return-state-contract.md#matriz-de-transições-de-return) consolida o contrato do MVP revisado em 2026-11-09.

## Obrigatório, opcional e falha externa

| Situação | Consequência para Completion |
| --- | --- |
| Efeito obrigatório de negócio não concluído, evidência ausente ou ambígua | Não criar selo; preservar obrigação e reconciliação |
| Intenção obrigatória de notificação ainda não durável/recuperável | Não criar selo |
| Intenção obrigatória durável/recuperável; envio pending/retry/failure no provider | Pode satisfazer o item de notificação; concluir somente se todos os demais predicados estiverem satisfeitos |
| Efeito opcional não previsto como obrigatório pela resolução/fluxo aprovado | Não adicionar como gate; falha não reverte negócio |
| Efeito condicional cuja aplicabilidade não foi estabelecida | Não assumir que é opcional ou satisfeito; resolver na authority original |

A falha de notificação não reverte estado válido, financeiro ou estoque e não apaga a obrigação. Tentativas/identidade causal são preservadas; retry/restart, dedup, estado observável, reconciliação e recuperação operacional permanecem responsabilidade formal da mensageria. Não se fecham PEND-TECH-003 (provider), PEND-OPS-001 (parâmetros) ou PEND-DATA-001 (retenção). INTERNAL DURABLE = Registry; EXTERNAL = outbox, com publicação distinta e um mecanismo primário por boundary.

## Selo, concorrência e auditoria

Selo único e imutável por processo; nenhuma repetição de comando/evento/reconciliação cria efeito ou selo paralelo. Return.status COMPLETED e ReturnCompletion são persistidos atomicamente, com equivalência status↔selo. Correções posteriores são compensatórias/auditáveis; não reescrever o histórico. Completion armazena referências mínimas, não cópias autoritativas dos estados ou secrets/PII desnecessária.

PEND-TECH-009 governa as transações que realmente atravessam recursos: Order → Return → Payment → Refund → RefundAttempt → Stock. Adquirir apenas o necessário; IDs canônicos ordenados para vários registros, todas as Orders ordenadas antes de subordinados. Após lock, reler e revalidar estado, autorização, idempotência, invariantes e evidências; constraints e versões continuam complementares. Mesma política em HTTP/webhook/consumer/retry/reconciliation/worker. Nenhuma chamada externa sob lock. Deadlock transitório: rollback integral; retry limitado apenas quando seguro, com nova leitura/validação. Conflito permanente não é retry transitório.

Auditoria reconstrói estado anterior/resultante, actor, timestamp, correlation, causa/comando/evento e rejeição por conflito relevante. Sinais de incomplete/stuck/failure e divergência entre authority/Completion são necessários sem fixar thresholds. Reconciliação de notificações permanece separada da reconciliação financeira; timeout financeiro nunca vira sucesso pela regra de notificação.

## Handoff e limites de implementação

COMPLETION-002/003 implementam persistência/projeção, causalidade, constraints, aplicação concorrente e reconciliação; dependem de outcomes reais das capabilities. CANCELLATION-004 e RETURN-005 consomem este checklist preservando suas dependências. Notification/Messaging/Operations implementam recovery e observabilidade nos respectivos escopos. Checklist documental concluído não promove automaticamente essas Tasks.

CONF-005–007/011 e RISK-FIN-006/RISK-ARCH-001 não são encerrados. SEC-WO-001/PEND-SEC-001 e SEC-IDENT-001 conservam gates e evidências próprias. Jurídico não bloqueia engenharia/homologação, mas release comercial continua condicionado. RELEASE NOT READY; nenhum provider real, migration ou runtime validado por este documento.
