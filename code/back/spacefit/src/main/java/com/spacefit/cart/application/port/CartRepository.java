package com.spacefit.cart.application.port;

import com.spacefit.cart.domain.cart.Cart;

import java.util.Optional;
import java.util.UUID;

/**
 * Porta de persistência dos agregados do Cart.
 *
 * <p>Métodos com sufixo {@code ForUpdate} devem garantir exclusão mútua até o
 * término da transação.</p>
 */
public interface CartRepository {

	/** @return carrinho ativo do cliente, se existir */
	Optional<Cart> findActiveByCustomerId(UUID customerId);

	/** @return carrinho ativo bloqueado para alteração, se existir */
	Optional<Cart> findActiveByCustomerIdForUpdate(UUID customerId);

	/** @return carrinho ativo bloqueado que contém o item informado, se existir */
	Optional<Cart> findActiveByCustomerIdAndItemIdForUpdate(UUID customerId, UUID itemId);

	/** @return carrinho do cliente bloqueado por identificador, independentemente do status */
	Optional<Cart> findByIdAndCustomerIdForUpdate(UUID cartId, UUID customerId);

	/**
	 * Persiste um agregado completo.
	 *
	 * @param cart agregado a salvar
	 * @return estado persistido, incluindo sua versão atual
	 */
	Cart save(Cart cart);

	/**
	 * Salva atomicamente o carrinho convertido e seu possível sucessor ativo.
	 *
	 * @param convertedCart carrinho fechado com os itens selecionados
	 * @param successorCart restante ativo, ou {@code null} na conversão integral
	 */
	void saveConversion(Cart convertedCart, Cart successorCart);
}
