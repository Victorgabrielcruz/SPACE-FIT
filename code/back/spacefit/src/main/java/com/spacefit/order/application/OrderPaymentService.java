package com.spacefit.order.application;

import com.spacefit.order.CheckoutOrderView;
import com.spacefit.order.application.port.CheckoutOrderStore;
import com.spacefit.payment.PaymentApi;
import com.spacefit.payment.PaymentAttemptAcceptedView;
import com.spacefit.payment.PaymentAttemptMethod;
import com.spacefit.payment.PaymentAttemptView;
import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentQueryApi;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentView;
import com.spacefit.payment.PixInstructionsView;
import com.spacefit.payment.QueuePaymentAttemptCommand;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/** Own-order boundary for asynchronous attempt creation and read-only polling. */
@Service
public class OrderPaymentService {
	private final CheckoutOrderStore orders;
	private final PaymentApi payments;
	private final PaymentQueryApi paymentQueries;

	public OrderPaymentService(CheckoutOrderStore orders, PaymentApi payments,
			PaymentQueryApi paymentQueries) {
		this.orders = orders;
		this.payments = payments;
		this.paymentQueries = paymentQueries;
	}

	@Transactional
	public PaymentAttemptAcceptedView queue(UUID orderId, UUID customerId, UUID clientRequestId,
			PaymentAttemptMethod method, byte[] instruction, UUID correlationId) {
		CheckoutOrderView order = owned(orderId, customerId);
		PaymentView payment = payment(order);
		if (!"PENDING_PAYMENT".equals(order.status())) {
			throw new OrderPaymentConflictException();
		}
		if (payment.provider() == PaymentProviderType.FAKE && method != PaymentAttemptMethod.FAKE
				|| payment.provider() == PaymentProviderType.MERCADO_PAGO
				&& method != PaymentAttemptMethod.CREDIT_CARD && method != PaymentAttemptMethod.DEBIT_CARD
				&& method != PaymentAttemptMethod.PIX) {
			throw new OrderPaymentConflictException();
		}
		return payments.queueAttempt(new QueuePaymentAttemptCommand(payment.paymentId(), orderId,
				clientRequestId, method, instruction, correlationId));
	}

	@Transactional(readOnly = true)
	public OrderPaymentSnapshot get(UUID orderId, UUID customerId) {
		CheckoutOrderView order = owned(orderId, customerId);
		PaymentView payment = payment(order);
		Optional<PaymentAttemptView> attempt = paymentQueries.findLatestAttempt(payment.paymentId());
		PixInstructionsView pix = attempt.filter(view -> view.method() == PaymentAttemptMethod.PIX
				&& view.status() == com.spacefit.payment.PaymentAttemptState.PENDING_PROVIDER)
				.flatMap(view -> paymentQueries.findPixInstructions(payment.paymentId(), view.attemptId()))
				.orElse(null);
		return new OrderPaymentSnapshot(order, payment, attempt.orElse(null), pix);
	}

	private CheckoutOrderView owned(UUID orderId, UUID customerId) {
		if (orderId == null || customerId == null) throw new OrderNotFoundException();
		return orders.findOwned(orderId, customerId).orElseThrow(OrderNotFoundException::new);
	}

	private PaymentView payment(CheckoutOrderView order) {
		PaymentView payment = paymentQueries.findById(order.paymentId())
				.orElseThrow(OrderPaymentConflictException::new);
		if (payment.referenceType() != PaymentReferenceType.ORDER
				|| !order.orderId().equals(payment.referenceId())
				|| !order.paymentId().equals(payment.paymentId())
				|| !"BRL".equals(payment.currency())
				|| order.total().compareTo(payment.amount()) != 0) {
			throw new OrderPaymentConflictException();
		}
		return payment;
	}

	public record OrderPaymentSnapshot(CheckoutOrderView order, PaymentView payment,
			PaymentAttemptView attempt, PixInstructionsView pix) { }
}
