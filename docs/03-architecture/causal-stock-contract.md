# Estoque causal — contrato técnico da Sprint 12

Fundação de STOCK-COMPENSATION-001, derivada de ADR-003, BR-006/017/020–022 e Phase 6 §1/3/4. Não registra política nova de inspeção, resolução, Refund ou retry. Consumidores e autorização da causa real continuam nas Tasks posteriores.

| Movimento | Causa em reference_type/reference_id | original_movement_id | Delta físico / reservado |
| --- | --- | --- | --- |
| ONLINE_SALE_REVERSAL | CANCELLATION / ID do processo | ID da ONLINE_SALE original | +quantidade / 0 |
| RETURN novo | RETURN_ITEM / ID do item recebido/inspecionado vendável | null | +quantidade / 0 |
| EXCHANGE_FULFILLMENT | EXCHANGE / ID do processo autorizado | null | -quantidade / -quantidade |

Tipos/IDs são representações técnicas de causas já aprovadas. Validação de resolução física/estado/ownership é autoridade dos consumidores; ter um UUID com esse tipo não comprova autorização do efeito. Nenhum consumer ou endpoint causal foi criado. O domínio valida causa/snapshots; SQL valida referência obrigatória, tipo/variante/quantidade da venda original na reversão, FK para o movimento e unicidade por venda original e por causa/tipo/variante. Referências a processos de outros módulos permanecem IDs opacos, sem novo FK cruzado.

Migration aditiva acrescenta `original_movement_id` e `causal_effect`. Este último marca proveniência de novas inserções para aplicar unicidade sem reescrever ou invalidar RETURN históricos, que podem repetir referências genéricas. Trigger define o marcador para todo novo efeito protegido, exige RETURN_ITEM nos novos RETURN e preserva append-only. Migração não afirma que referências históricas genéricas sejam novas provas de inspeção. `restore` reconstitui histórico; `record`/`causal` exigem causas aprovadas nos movimentos novos. Mapping JPA preserva o original; resposta de histórico acrescenta originalMovementId opcional.

API administrativa genérica nega os três tipos protegidos; serviço recusa antes de replay/lookup, evitando reutilizar um requestId histórico para acessar caminho causal. Acesso de leitura existente permanece. Permissões administrativas não autorizam criar efeitos de Cancellation/Return/Exchange arbitrariamente. A discrepância preexistente de MANUAL_EXIT entre controller e serviço não foi corrigida nem recebeu nova permissão neste escopo.

Compatibilidade: todos os valores anteriores/constraints de snapshots e imutabilidade são mantidos; migrations aplicadas não foram alteradas. Upgrade é testado com RETURN histórico duplicado, leitura após migração, restrição de nova causa e concorrência por causa. Binário antigo não compreende novos enums: rollback após novos movimentos exige versão compatível/pausa e reconciliação, nunca apagar ledger ou executar downgrade destrutivo.

[Sprint 12](../09-management/sprints/sprint-12.md). CONF-006 fica parcialmente atendido pela fundação, sem alegar integração/compensação concluída. CONF-011/RISK-ARCH-001 e SEC-WO-001/SEC-IDENT-001/PEND-SEC-001 permanecem; RELEASE NOT READY.


## Sprint 14 — boundary interno de compensação de Cancellation

Implementação local de STOCK-COMPENSATION-002: `CatalogCancellationCompensationApi.compensateCancellation(orderId,cancellationId)` recebe somente as duas identidades. Não é endpoint HTTP nem comando administrativo. O chamador não fornece itens, quantidade, variante, ator, deltas ou um objeto previamente considerado autorizado. O boundary sempre consulta a authority real de Order, inclusive em replay.

`CancellationStockAuthority` é o port mínimo público de Catalog implementado por adapter de Order. Essa inversão preserva dependência modular Order→Catalog e evita Catalog→Order/ciclo; o adapter acessa somente `orders.*` e exige transação existente (`MANDATORY`). Bloqueia a Order antes de consultar processo/decisão/itens, retendo o lock até commit da compensação. Exige CANCELLED/APPROVED canônico, ausência de envio/entrega, decisão confirmada do mesmo processo/Order e igualdade de timestamp/ator/correlation com a transição. UUID, intenção, CANCELLED isolado ou rejeição de pagamento não autorizam reversão.

Catalog revalida a reserva CONSUMED por ORDER/orderId, seu ID canônico vindo de Order e igualdade exata dos itens; deriva as ONLINE_SALE originais do ledger por Order e exige uma venda por variante, mesma quantidade e temporalidade válida. Bloqueia somente estoques envolvidos em ordem determinística de UUID, depois grava aumento físico e ONLINE_SALE_REVERSAL na mesma transação; reservado não é aumentado. PK/constraints causais da Sprint12 impedem duplicidade por venda original e por causa/tipo/variante. Não houve migration nova ou alteração de migration aplicada. A causa de um pedido com vários SKUs gera exatamente uma reversão por venda original/SKU, todas atomicamente.

Replay retorna os comprovantes originais `CatalogInventoryMovement`, com IDs, snapshots e timestamps estáveis, sem novo aumento/movimento. Resultado é ledger persistido, não evento entregue, reconciliação de Cancellation ou selo de Completion. O campo stockSatisfied da Cancellation não é alterado por este boundary; seu consumidor/reconciliação continua em CANCELLATION-003/004 e Completion.

Não há nova publicação. A [matriz010](event-publication-decisions.md) registra StockChanged existente em outbox sem handlers ativos e consumidores Reporting/Notification incompletos/migração requerida. Nenhum requisito canônico encontrado exige publicar StockChanged em toda mutação; a Task aceita resultado/evento. Caminhos/publishers existentes permanecem intactos. Este resultado não prova atualização de projeção, entrega ou orquestração ponta a ponta. Publicações futuras respeitam Registry interno/outbox externo por boundary; esta Task não decide transporte novo.

Observabilidade local: comprovantes imutáveis retornados, cause/originalMovementId/ator/timestamp e snapshots do ledger permitem contar/reconciliar reversões por Cancellation e comparar com vendas originais; causa inválida resulta em erro de domínio sem efeito. Métricas/alertas e consumidor permanecem nos escopos operacionais próprios, sem thresholds inventados. A operação não chama provider nem toma lock financeiro.

Rollback transacional preserva estoque e ledger juntos. Falha após mudança parcial aborta todo o lote e permite retry revalidado; rollback de aplicação preserva movimentos já committed, sem apagar histórico para repetir compensação. Usar versão compatível com enums/mapping causais. Sem alteração de Refund/Return/Exchange/Notification ou produção. [Sprint14](../09-management/sprints/sprint-14.md); validação e review da execução são registradas separadamente.
