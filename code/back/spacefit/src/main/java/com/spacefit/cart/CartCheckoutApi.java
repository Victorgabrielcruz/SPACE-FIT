package com.spacefit.cart;

import java.util.Collection;
import java.util.UUID;

/**
 * Fronteira síncrona pública consumida pelo módulo Order durante o checkout.
 *
 * <p>O primeiro passo obtém uma fotografia versionada; o segundo confirma a
 * conversão usando essa versão para detectar alterações concorrentes.</p>
 */
public interface CartCheckoutApi {

	/**
	 * Obtém a seleção validada do carrinho ativo de um cliente.
	 *
	 * @param customerId proprietário do carrinho
	 * @param selectedCartItemIds itens escolhidos
	 * @return fotografia imutável e versionada
	 */
	CartSnapshot getCheckoutSnapshot(UUID customerId, Collection<UUID> selectedCartItemIds);

	/**
	 * Converte a seleção no pedido informado, criando sucessor em checkout parcial.
	 *
	 * @param customerId proprietário esperado
	 * @param cartId carrinho fotografado
	 * @param expectedVersion versão recebida na fotografia
	 * @param orderId pedido criado
	 * @param selectedCartItemIds mesma seleção usada na fotografia
	 */
	void convertSelection(UUID customerId, UUID cartId, long expectedVersion, UUID orderId,
			Collection<UUID> selectedCartItemIds);
}
