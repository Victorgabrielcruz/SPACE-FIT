package com.spacefit.customer.infrastructure.event;

import com.spacefit.customer.application.port.CustomerEventPublisher;
import com.spacefit.customer.event.CustomerEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Objects;

/**
 * Adapter que implementa o port {@link CustomerEventPublisher} usando o
 * {@link ApplicationEventPublisher} do Spring, aplicando semântica de outbox:
 * quando há uma transação ativa e sincronizável, a publicação é adiada até
 * {@code afterCommit}, garantindo que rollback, erro de persistência,
 * conflito ou repetição idempotente não emitam o evento. Fora de uma
 * transação ativa, o evento é publicado imediatamente, permitindo seu uso
 * seguro em testes e fluxos técnicos controlados.
 */
@Component
class SpringCustomerEventPublisher implements CustomerEventPublisher {

	private final ApplicationEventPublisher events;

	/**
	 * Constrói o adapter com o publicador de eventos do Spring.
	 *
	 * @param events publicador de eventos de aplicação do Spring
	 */
	SpringCustomerEventPublisher(ApplicationEventPublisher events) {
		this.events = events;
	}

	/**
	 * Publica o evento imediatamente, ou agenda sua publicação para após o
	 * commit da transação corrente, quando houver uma transação ativa e
	 * sincronizável.
	 *
	 * @param event evento a ser publicado
	 * @throws NullPointerException se {@code event} for nulo
	 */
	@Override
	public void publish(CustomerEvent event) {
		Objects.requireNonNull(event, "Customer event is required");
		if (TransactionSynchronizationManager.isActualTransactionActive()
				&& TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					events.publishEvent(event);
				}
			});
			return;
		}
		events.publishEvent(event);
	}
}
