package com.spacefit.customer.infrastructure.config;

import com.spacefit.customer.application.port.CustomerIdGenerator;
import com.spacefit.customer.application.port.CustomerEventIdGenerator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.UUID;

@Configuration(proxyBeanMethods = false)
public class CustomerInfrastructureConfiguration {

	@Bean
	CustomerIdGenerator customerIdGenerator() {
		return UUID::randomUUID;
	}

	@Bean
	CustomerEventIdGenerator customerEventIdGenerator() {
		return UUID::randomUUID;
	}

	@Bean
	@ConditionalOnMissingBean(Clock.class)
	Clock customerClock() {
		return Clock.systemUTC();
	}
}
