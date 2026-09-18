package com.spacefit.payment.infrastructure.persistence;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentQueryApi;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PixInstructionsView;
import com.spacefit.payment.application.port.PaymentRepository;
import com.spacefit.payment.application.port.PixInstructionStore;
import com.spacefit.payment.domain.PaymentTransitionException;
import com.spacefit.payment.domain.payment.Payment;
import com.spacefit.payment.domain.payment.PaymentMethod;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {"spring.docker.compose.enabled=false",
		"spacefit.messaging.dispatch-interval=1h"})
@Transactional
class PixInstructionStoreIntegrationTest {
	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_pix_instruction_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@Autowired PaymentRepository payments;
	@Autowired PixInstructionStore pixInstructions;
	@Autowired PaymentQueryApi query;

	@Test
	void storesOnlyAllowlistedFieldsAndReadsOnlyPayableOwnedAttempt() {
		Instant now = Instant.now();
		UUID attemptId = UUID.randomUUID();
		Payment payment = Payment.create(UUID.randomUUID(), PaymentReferenceType.ORDER,
				UUID.randomUUID(), PaymentProviderType.MERCADO_PAGO,
				new BigDecimal("50.00"), now);
		payment = payments.save(payment);
		payment.queueAttempt(attemptId, UUID.randomUUID(), PaymentMethod.PIX, now);
		payment = payments.save(payment);
		payment.startAttemptProcessing(attemptId, now);
		payment = payments.save(payment);
		payment.markAttemptPendingProvider(attemptId, "ORD-PIX-123", "PAY-PIX-123",
				now.plusSeconds(3600), now);
		payment = payments.save(payment);

		PixInstructionsView display = new PixInstructionsView(payment.id(), attemptId,
				"000201BRPIX", "aVZCT1I=",
				"https://www.mercadopago.com.br/payments/123/ticket", now.plusSeconds(3600));
		pixInstructions.save(display);
		pixInstructions.save(display);
		assertEquals(display, query.findPixInstructions(payment.id(), attemptId).orElseThrow());
		assertTrue(query.findPixInstructions(UUID.randomUUID(), attemptId).isEmpty());
		assertTrue(query.findPixInstructions(payment.id(), UUID.randomUUID()).isEmpty());
		assertThrows(PaymentTransitionException.class, () -> pixInstructions.save(
				new PixInstructionsView(display.paymentId(), display.attemptId(), "changed",
						display.qrCodeBase64(), display.ticketUrl(), display.expiresAt())));
	}
}
