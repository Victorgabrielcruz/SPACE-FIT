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
