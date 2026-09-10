package com.spacefit.customer.application.port;

import com.spacefit.customer.event.CustomerEvent;

/**
 * Port hexagonal de publicação de eventos do módulo Customer, implementado
 * pelo adapter {@code SpringCustomerEventPublisher} em
 * {@code infrastructure.event}, que aplica a semântica de outbox
 * (publicação apenas após commit da transação).
 */
@FunctionalInterface
public interface CustomerEventPublisher {

	/**
	 * Publica o evento informado.
	 *
	 * @param event evento a ser publicado
	 */
	void publish(CustomerEvent event);
}
