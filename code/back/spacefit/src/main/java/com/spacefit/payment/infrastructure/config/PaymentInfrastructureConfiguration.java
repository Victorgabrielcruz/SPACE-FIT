package com.spacefit.payment.infrastructure.config;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.application.port.PaymentIdGenerator;
import com.spacefit.payment.application.port.PaymentProviderResolver;
import com.spacefit.payment.infrastructure.provider.fake.FakePaymentMode;
import com.spacefit.payment.infrastructure.provider.fake.FakePaymentProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.UUID;

@Configuration(proxyBeanMethods = false)
public class PaymentInfrastructureConfiguration {
	@Bean
	PaymentIdGenerator paymentIdGenerator() {
		return UUID::randomUUID;
	}

	/** Fake remains active until the Mercado Pago adapter and configuration gate are implemented. */
	@Bean
	@ConditionalOnMissingBean(PaymentProviderResolver.class)
	PaymentProviderResolver paymentProviderResolver() {
		return referenceType -> PaymentProviderType.FAKE;
	}

	@Bean
	FakePaymentProvider fakePaymentProvider(
			@Value("${spacefit.payment.fake.mode:ALWAYS_APPROVE}") FakePaymentMode mode) {
		return new FakePaymentProvider(mode);
	}
}
