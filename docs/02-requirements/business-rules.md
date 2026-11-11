# Regras de negócio

BRs anteriores preservadas pela [decisão explícita do owner em 2026-09-30](../09-management/decisions/owner-legal-engineering-decision-2026-09-30.md): baseline pseudo-validada para desenvolvimento/homologação, sem conformidade jurídica definitiva. Responsabilidades comerciais/contratuais decididas ficam na [baseline contratual](../10-client/legal/contract-responsibility-baseline.md); revisão futura no [registro de atenção](../10-client/legal/owner-legal-attention-register.md). Não converter release gate jurídico em blocker de engenharia.

| ID | Estado | Regra |
|---|---|---|
| BR-001 | DECIDED | A aprovação do pagamento coloca o Order em `IN_PREPARATION`. |
| BR-002 | DECIDED | O cancelamento pelo cliente é permitido apenas em `IN_PREPARATION` e sempre cancela o pedido inteiro no MVP. |
| BR-003 | DECIDED | `CANCELLED` e `SHIPPED` são escolhas terminais mutuamente exclusivas a partir de `IN_PREPARATION`. |
| BR-004 | DECIDED | Depois de `SHIPPED`, situações pós-venda usam Return, Refund ou Exchange, não o cancelamento pré-envio. |
| BR-005 | DECIDED | Cancellation, Return, Exchange, Refund e movimentos de estoque são conceitos distintos, com verdades e auditorias independentes. |
| BR-006 | DECIDED | Cancelamento pré-envio compensa `ONLINE_SALE` com `ONLINE_SALE_REVERSAL`; reintegração física usa `RETURN`. |
| BR-007 | DECIDED | Falha de notificação nunca desfaz um estado válido de negócio, financeiro ou de estoque. |
| BR-008 | DECIDED | Um Refund válido compromete seu valor na criação; Attempts nunca comprometem o valor novamente. |
| BR-009 | DECIDED | A soma de Refunds concluídos e comprometidos em aberto nunca pode ultrapassar o total reembolsável do Payment. |
| BR-010 | DECIDED | Um Refund com resultado externo desconhecido bloqueia todo novo movimento financeiro até reconciliação autoritativa. |
| BR-011 | DECIDED | Consulta vazia ao provedor, timeout, 5xx, restart, lease expirado ou webhook ausente não comprovam que a operação não ocorreu. |
| BR-012 | DECIDED | Saldo insuficiente no provedor preserva a obrigação e o valor comprometido e exige retry explícito do owner depois de revalidação. |
| BR-013 | DECIDED | Solicitação de Return não significa autorização, recebimento físico, Refund ou reintegração ao estoque. |
| BR-014 | DECIDED | `AWAITING_RETURN` compromete a quantidade da Return; `RECEIVED` e estados posteriores a consomem definitivamente para elegibilidade de nova Return. |
| BR-015 | DECIDED | Uma Return cancelada antes do recebimento libera sua quantidade explicitamente, atomicamente e de forma auditável; passagem do tempo não libera. |
| BR-016 | DECIDED | Refund de Return não é criado antes do recebimento físico e da inspeção/validação obrigatória. |
| BR-017 | DECIDED | `SELLABLE` pode criar um movimento Catalog `RETURN`; `NOT_SELLABLE` nunca aumenta estoque vendável. |
| BR-018 | DECIDED | `NO_REFUND` em ReturnItem exige fundamento estruturado; casos ambíguos permanecem `HOLD_FOR_EVALUATION`. [Recorte aprovado para o MVP](../09-management/decisions/phase-6-decision-register.md#avaliação-de-item-sem-resolução-aprovada-no-mvp-2026-11-09). |
| BR-019 | DECIDED | O self-service do direito de arrependimento usa sete dias corridos desde um `deliveredAt` confiável; incerteza leva à análise operacional. |
| BR-020 | DECIDED | Toda Exchange exige aceitação do owner após recebimento/inspeção e uma variante substituta confirmada. |
| BR-021 | DECIDED | A Exchange no MVP é economicamente equivalente e não possui diferença de cobrança ou Refund. |
| BR-022 | DECIDED | O envio da Exchange consome sua reserva e registra exatamente um `EXCHANGE_FULFILLMENT` de forma atômica. |
| BR-023 | DECIDED | O valor do Refund parcial de mercadoria usa o preço unitário histórico do OrderItem multiplicado pela quantidade aprovada. |
| BR-024 | DECIDED | Condições e custos de toda modalidade `DELIVERY` são combinados fora do Spacefit após aceite no checkout e ficam excluídos da automação de Order, Payment e Refund. |
| BR-025 | DECIDED | O estado do Payment descreve a cobrança original; o resumo de Refund é derivado dos Refunds e os indicadores operacionais permanecem separados. |
| BR-026 | DECIDED | Uma Return cria no máximo um Refund agregado com alocações imutáveis. |
| BR-027 | DECIDED | Selos de conclusão são únicos, imutáveis e proibidos enquanto houver efeito obrigatório de negócio pendente ou ambíguo. Para notificação obrigatória, intenção durável e recuperável satisfaz o predicado; aceitação/entrega externa não condiciona o selo (PEND-TECH-008 DECIDED em 2026-10-27). |
| BR-028 | DECIDED | Chargeback/restituição com correspondência parcial ou incerta bloqueia novo movimento de Refund no Payment até reconciliação. |
| BR-029 | DECIDED | Uma solicitação de recuperação de senha retorna resposta pública neutra independentemente da existência ou elegibilidade da conta. |
| BR-030 | DECIDED | O código de recuperação é temporário, de uso único e inválido após a troca bem-sucedida da senha; somente o backend determina sua validade. |
| BR-031 | DECIDED | A auditoria da recuperação de senha nunca contém o código ou a senha. |
| BR-032 | DECIDED | O fluxo de ticket/código de retirada está fora do MVP canônico. |
