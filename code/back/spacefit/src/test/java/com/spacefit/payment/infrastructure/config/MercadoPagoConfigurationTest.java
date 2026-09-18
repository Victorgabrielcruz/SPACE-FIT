package com.spacefit.payment.infrastructure.config;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.application.port.PaymentProviderResolver;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MercadoPagoConfigurationTest {
	private final PaymentInfrastructureConfiguration configuration = new PaymentInfrastructureConfiguration();

	@Test
	void missingOrPartialSettingsKeepFakeEvenWhenCheckoutIsAvailable() {
		MercadoPagoProperties settings = new MercadoPagoProperties();
		assertEquals(List.of("access-token", "public-key", "webhook-secret", "notification-url"),
				settings.missingFields());
		assertEquals(PaymentProviderType.FAKE, resolver(settings, true).resolve(PaymentReferenceType.ORDER));
		settings.setAccessToken("TEST-access-token");
		assertEquals(List.of("public-key", "webhook-secret", "notification-url"), settings.missingFields());
		assertEquals(PaymentProviderType.FAKE, resolver(settings, true).resolve(PaymentReferenceType.ORDER));
	}

	@Test
	void completeSettingsActivateOnlyWhenCheckoutCanActuallyProcessPayments() {
		MercadoPagoProperties settings = complete();
		assertTrue(settings.isComplete());
		assertEquals(PaymentProviderType.FAKE, resolver(settings, false).resolve(PaymentReferenceType.ORDER));
		PaymentProviderResolver enabled = resolver(settings, true);
		assertEquals(PaymentProviderType.MERCADO_PAGO, enabled.resolve(PaymentReferenceType.ORDER));
		assertEquals(PaymentProviderType.FAKE, enabled.resolve(PaymentReferenceType.COUNTER_SALE));
	}

	@Test
	void rejectsSuppliedInvalidValuesWithoutIncludingThemInError() {
		MercadoPagoProperties invalidToken = complete();
		invalidToken.setAccessToken("TEST-...");
		IllegalStateException tokenError = assertThrows(IllegalStateException.class,
				() -> resolver(invalidToken, true));
		assertEquals("Invalid Mercado Pago access-token", tokenError.getMessage());

		MercadoPagoProperties invalidUrl = complete();
		invalidUrl.setNotificationUrl("http://localhost/api/v1/payments/webhooks/mercado-pago");
		IllegalStateException urlError = assertThrows(IllegalStateException.class,
				() -> resolver(invalidUrl, true));
		assertEquals("Invalid Mercado Pago notification-url", urlError.getMessage());
	}

	private PaymentProviderResolver resolver(MercadoPagoProperties settings, boolean ready) {
		@SuppressWarnings("unchecked")
		ObjectProvider<MercadoPagoCheckoutAvailability> availability = mock(ObjectProvider.class);
		when(availability.getIfAvailable()).thenReturn(ready ? mock(MercadoPagoCheckoutAvailability.class) : null);
		return configuration.paymentProviderResolver(settings, availability);
	}

	private static MercadoPagoProperties complete() {
		MercadoPagoProperties settings = new MercadoPagoProperties();
		settings.setAccessToken("TEST-access-token");
		settings.setPublicKey("TEST-public-key");
		settings.setWebhookSecret("webhook-secret");
		settings.setNotificationUrl("https://payments.example.com/api/v1/payments/webhooks/mercado-pago");
		return settings;
	}
}
