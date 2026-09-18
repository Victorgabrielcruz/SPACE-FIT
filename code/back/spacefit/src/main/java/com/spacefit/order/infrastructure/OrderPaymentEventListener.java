package com.spacefit.order.infrastructure;

import com.spacefit.order.application.OrderPaymentEventService;
import com.spacefit.payment.events.PaymentApprovedEvent;
import com.spacefit.payment.events.PaymentRejectedEvent;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/** Registry-backed after-commit delivery; exceptions leave the publication retryable. */
@Component
class OrderPaymentEventListener {
	private final OrderPaymentEventService service;

	OrderPaymentEventListener(OrderPaymentEventService service) { this.service = service; }

	@ApplicationModuleListener
	public void on(PaymentApprovedEvent event) { service.approved(event); }

	@ApplicationModuleListener
	public void on(PaymentRejectedEvent event) { service.rejected(event); }
}
