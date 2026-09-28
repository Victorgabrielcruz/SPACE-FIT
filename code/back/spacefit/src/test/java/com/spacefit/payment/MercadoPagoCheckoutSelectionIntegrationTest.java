package com.spacefit.payment;

import com.spacefit.payment.application.port.PaymentProviderResolver;
import com.spacefit.payment.application.port.PaymentRepository;
import com.spacefit.payment.infrastructure.config.MercadoPagoCheckoutAvailability;
import com.spacefit.payment.infrastructure.provider.mercadopago.MercadoPagoCardOrderClient;
import com.spacefit.payment.infrastructure.provider.mercadopago.MercadoPagoOrderLookupClient;
import com.spacefit.payment.infrastructure.provider.mercadopago.MercadoPagoPixOrderClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.annotation.DirtiesContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verifyNoInteractions;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {"spring.docker.compose.enabled=false",
		"spacefit.messaging.dispatch-interval=1h",
		"spacefit.payment.attempt-recovery-interval-ms=3600000",
		"spacefit.payment.webhook-reconcile-interval-ms=3600000",
		"spacefit.payment.mercado-pago.checkout-enabled=true",
		"spacefit.payment.mercado-pago.access-token=test-only-token",
		"spacefit.payment.mercado-pago.public-key=test-only-public-key",
		"spacefit.payment.mercado-pago.webhook-secret=test-only-webhook-secret",
		"spacefit.payment.mercado-pago.notification-url=https://payments.example.test/api/v1/payments/webhooks/mercado-pago"})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class MercadoPagoCheckoutSelectionIntegrationTest {
	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_checkout_selection_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@DynamicPropertySource
	static void instructionKey(DynamicPropertyRegistry registry) {
		registry.add("spacefit.payment.instruction.key-id", () -> "test-key");
		registry.add("spacefit.payment.instruction.key-base64",
				() -> Base64.getEncoder().encodeToString(new byte[32]));
	}

	@Autowired PaymentApi paymentApi;
	@Autowired PaymentRepository payments;
	@Autowired PaymentProviderResolver resolver;
	@Autowired MercadoPagoCheckoutAvailability availability;
	@MockitoBean MercadoPagoCardOrderClient cardOrders;
	@MockitoBean MercadoPagoPixOrderClient pixOrders;
	@MockitoBean MercadoPagoOrderLookupClient orderLookup;

	@Test
	void enabledApplicationPersistsMercadoPagoOnlyForNewOrderPayments() {
		assertNotNull(availability);
		assertEquals(PaymentProviderType.MERCADO_PAGO, resolver.resolve(PaymentReferenceType.ORDER));
		assertEquals(PaymentProviderType.FAKE, resolver.resolve(PaymentReferenceType.COUNTER_SALE));
		UUID referenceId = UUID.randomUUID();
		CreatePendingPaymentCommand command = new CreatePendingPaymentCommand(PaymentReferenceType.ORDER,
				referenceId, new BigDecimal("25.00"), UUID.randomUUID());
		PaymentView first = paymentApi.createPending(command);
		PaymentView replay = paymentApi.createPending(command);
		assertEquals(first.paymentId(), replay.paymentId());
		assertEquals(first.provider(), replay.provider());
		assertEquals(first.amount(), replay.amount());
		assertEquals(PaymentProviderType.MERCADO_PAGO, first.provider());
		assertEquals(PaymentProviderType.MERCADO_PAGO,
				payments.findByReference(PaymentReferenceType.ORDER, referenceId).orElseThrow().provider());
		verifyNoInteractions(cardOrders, pixOrders, orderLookup);
	}
}
