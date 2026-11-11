# Pesquisa focal — contrato de Refund pela Orders API

## Estado e limites

Pesquisa documental de apoio realizada em **2026-11-05** pelo AGENT-05 para preparar a análise de `PEND-TECH-005`. Não é decisão aprovada, especificação de implementação, execução de Task ou evidência de integração validada. Não integra o commitment de STOCK-COMPENSATION-002/Sprint 14 e não altera estados de Tasks, PENDs ou gates.

Produto identificado no [guia canônico de checkout](../../../docs/07-infrastructure/integrations/mercado-pago-checkout.md): **Checkout Transparente / Checkout API pela Orders API**, contexto Brasil. Não confundir com Payments API, Wallet Connect, QR ou Checkout Pro, mesmo quando a pesquisa devolve páginas desses produtos.

Método: ferramenta `mcp__mercadopago__search_documentation` com `siteId=MLB`, idiomas pt/en e busca refinada para `checkout-api-orders`; conferência de páginas públicas oficiais por navegação web. Não houve acesso a credenciais, alteração de configuração, chamadas de pagamento/refund, sandbox, staging ou produção. Não houve teste de runtime nem validação de conta. A data é de consulta, não uma versão imutável do contrato; não foi preservado snapshot integral dos sites.

## Fontes oficiais consultadas

- [S1 — Orders: reembolsar uma order](https://www.mercadopago.com.br/developers/pt/reference/online-payments/checkout-api/refund-order/post): operação, autenticação, body, resposta e erros.
- [S2 — Checkout Transparente Orders: reembolsos e cancelamentos](https://www.mercadopago.com.br/developers/pt/docs/checkout-api-orders/payment-management/refunds-cancellations): total/parcial, prazo, saldo e orientação de teste.
- [S3 — Migrar Payments API para Orders API](https://www.mercadopago.com/developers/pt/docs/checkout-api-orders/resources/migrate-payments-to-orders): consulta dos refunds, diferenças de identidade/payload e idempotência.
- [S4 — Configurar notificações de Orders](https://www.mercadopago.com/developers/pt/docs/checkout-api-orders/notifications): tópico, envelope e autenticidade.
- [S5 — Orders: obter order por ID](https://www.mercadopago.com.br/developers/pt/reference/online-payments/checkout-api/get-order/get): referência da consulta associada.

## CONFIRMED — comportamento descrito pelas fontes

CONFIRMED nesta seção significa **documentado oficialmente na consulta**, não comprovado na conta ou no runtime do projeto.

| Pergunta | Evidência documental | Fonte |
|---|---|---|
| Operação de refund | `POST /v1/orders/{order_id}/refund`, com refund no singular. | S1/S2 |
| Autenticação e idempotência | Access Token em `Authorization`; `X-Idempotency-Key` obrigatório, entre 1 e 128 caracteres. | S1 |
| Total e parcial | Total sem valor no body, descrito no guia como body vazio; parcial informa `transactions` com ID da transação e valor. A referência admite apenas uma transação no array. | S1/S2 |
| Identidade e retorno | A descrição da operação informa HTTP 201. O exemplo inclui identidade da order e `transactions.refunds[]` com identidade do refund, transação original, referência, valor e status. | S1 |
| Consulta | `GET /v1/orders/{id}` inclui refunds em `transactions.refunds[]`; não copiar a consulta específica de refund da Payments API. | S3/S5 |
| Prazo e disponibilidade financeira | O guia informa até 180 dias após aprovação e necessidade de saldo disponível suficiente; sem saldo a transação não é realizada. | S2 |
| Destino da devolução | Guia distingue fatura de cartão de crédito e conta do pagador para outros meios. | S2 |
| Erros descritos | Incluem valor acima do disponível para reembolso, recurso/transação inexistente, permissão, order já reembolsada, refund em curso, limite de requisições e erro interno. `429` orienta observar `Retry-After`. | S1 |
| Notificações | S4 descreve atualização de Orders, envelope `type=order`, `x-signature`, `x-request-id` e verificação HMAC-SHA256. O manifesto usa ID recebido na URL, request ID e timestamp, com normalização do ID alfanumérico conforme a orientação. | S4 |
| Teste | S2 orienta usar credencial do ambiente de teste; o texto consultado descreve prefixo `APP_USR`. Prefixo isolado não prova ambiente, permissões ou segurança de uma conta. | S2 |

## CONFLICTING — pontos que exigem esclarecimento

1. **Body de refund total:** S1 descreve total sem valor, enquanto seu schema marca `transactions` obrigatório; S2 orienta body vazio. Não converter a ambiguidade em payload implementado sem revisão/validação.
2. **HTTP de sucesso:** descrição específica de S1 informa 201, mas a seção genérica de erros menciona 200 como sucesso. Não presumir que qualquer resposta HTTP demonstra conclusão financeira.
3. **Idempotência e novas chaves:** S1 descreve `409 idempotency_key_already_used` genericamente e sugere outra chave; S3 associa esse conflito a reutilização com body diferente e também contém orientação de nova chave para uma falha de validação idempotente. Isso não comprova a semântica exata de replay de refund após timeout ou resposta perdida.

## Decisão existente que prevalece no projeto

A [ADR-002 aceita](../../../docs/03-architecture/adr/ADR-002-refund-obligation-ledger-and-concurrency.md) mantém um Refund por obrigação, Attempts persistentes de identidade imutável, persistência antes do provider e ausência de retry financeiro automático no MVP. Resultado ambíguo exige reconciliação somente consultiva e bloqueia novo movimento.

Consequência para esta pesquisa: **não gerar nova identidade financeira ou nova chave de refund para repetir automaticamente uma operação possivelmente executada**, ainda que uma instrução genérica do provider sugira nova chave. As fontes não substituem a decisão do projeto nem resolvem a ambiguidade; devem informar sua validação posterior. Não foram escolhidos estados de Refund/Attempt, claim/lease, política de retenção ou solução de `PEND-TECH-004/006`.

## PENDING / NOT VERIFIED

- Resultado exato de repetir mesma chave/body, janela de garantia idempotente e consulta após perda da resposta.
- Código HTTP/erro específico de **saldo insuficiente** em Orders refund: não localizado nas referências examinadas. Não importar códigos de Payments/Wallet.
- Ação exata do webhook para cada refund total/parcial, ordering, replay, entrega e sequência observável em Pix/cartão.
- Compatibilidade efetiva da conta/aplicação, permissões, recursos habilitados, ambiente e restrições reais do sandbox.
- Resultado real de múltiplos parciais, concorrência, valor já reembolsado e estado em processamento; exemplos/documentação não são testes executados.
- Esclarecimento dos conflitos de body, HTTP e recomendações de idempotência acima.

## Continuidade

AGENT-15 pode avaliar a pesquisa como entrada para planejamento delimitado de REFUND-001; AGENT-06 pode usar as lacunas para entrevista futura, respeitando a pergunta de recovery já pendente. Nenhuma promoção para READY/DONE decorre desta nota.

Próxima validação externa deve identificar conta/aplicação e ambiente corretos sem publicar segredos, esclarecer dúvidas oficiais e preparar casos controlados de total/parcial, saldo, duplicata, resultado ambíguo, consulta e webhook. **Qualquer chamada a sandbox/provider ou alteração externa requer autorização aplicável antes da execução.** Não utilizar produção. Preservar evidências por versão/ambiente e reavaliar AC/DoD sem dispensar segurança ou fechar PENDs por inferência.
