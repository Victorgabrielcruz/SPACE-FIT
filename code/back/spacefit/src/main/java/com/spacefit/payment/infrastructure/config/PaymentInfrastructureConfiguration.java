package com.spacefit.payment.infrastructure.config;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.application.port.PaymentIdGenerator;
import com.spacefit.payment.application.port.PaymentProviderResolver;
import com.spacefit.payment.infrastructure.provider.fake.FakePaymentMode;
import com.spacefit.payment.infrastructure.provider.fake.FakePaymentProvider;
import com.spacefit.payment.infrastructure.provider.mercadopago.MercadoPagoCardOrderClient;
import com.spacefit.payment.infrastructure.provider.mercadopago.MercadoPagoPixOrderClient;
import com.spacefit.payment.infrastructure.provider.mercadopago.MercadoPagoOrderLookupClient;
import com.spacefit.payment.infrastructure.persistence.AttemptInstructionCipher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;
import java.net.http.HttpClient;
import java.time.Duration;
import tools.jackson.databind.ObjectMapper;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@EnableConfigurationProperties(MercadoPagoProperties.class)
public class PaymentInfrastructureConfiguration {
	private static final Logger LOG = LoggerFactory.getLogger(PaymentInfrastructureConfiguration.class);
	@Bean
	PaymentIdGenerator paymentIdGenerator() {
		return UUID::randomUUID;
	}

	@Bean
	@ConditionalOnMissingBean(PaymentProviderResolver.class)
	PaymentProviderResolver paymentProviderResolver(MercadoPagoProperties mercadoPago,
			ObjectProvider<MercadoPagoCheckoutAvailability> checkoutAvailability) {
		mercadoPago.validate();
		boolean ready = checkoutAvailability.getIfAvailable() != null;
		if (!mercadoPago.isComplete()) {
			LOG.info("Mercado Pago inactive; missing configuration fields: {}", mercadoPago.missingFields());
		} else if (!ready) {
			LOG.info("Mercado Pago inactive; checkout processing is not available");
		}
		return referenceType -> referenceType == com.spacefit.payment.PaymentReferenceType.ORDER
				&& mercadoPago.isComplete() && ready
				? PaymentProviderType.MERCADO_PAGO : PaymentProviderType.FAKE;
	}

	@Bean
	FakePaymentProvider fakePaymentProvider(
			@Value("${spacefit.payment.fake.mode:ALWAYS_APPROVE}") FakePaymentMode mode) {
		return new FakePaymentProvider(mode);
	}

	@Bean
	MercadoPagoCardOrderClient mercadoPagoCardOrderClient(ObjectMapper mapper,
			MercadoPagoProperties mercadoPago) {
		return new MercadoPagoCardOrderClient(HttpClient.newBuilder()
				.connectTimeout(Duration.ofSeconds(5)).build(), mapper, mercadoPago);
	}

	@Bean
	MercadoPagoPixOrderClient mercadoPagoPixOrderClient(ObjectMapper mapper,
			MercadoPagoProperties mercadoPago) {
		return new MercadoPagoPixOrderClient(HttpClient.newBuilder()
				.connectTimeout(Duration.ofSeconds(5)).build(), mapper, mercadoPago);
	}

	@Bean
	MercadoPagoOrderLookupClient mercadoPagoOrderLookupClient(ObjectMapper mapper,
			MercadoPagoProperties mercadoPago) {
		return new MercadoPagoOrderLookupClient(HttpClient.newBuilder()
				.connectTimeout(Duration.ofSeconds(5)).build(), mapper, mercadoPago);
	}

	@Bean
	AttemptInstructionCipher attemptInstructionCipher(
			@Value("${spacefit.payment.instruction.key-id:}") String keyId,
			@Value("${spacefit.payment.instruction.key-base64:}") String base64Key) {
		return new AttemptInstructionCipher(keyId, base64Key);
	}
}
