package com.spacefit.customer.infrastructure.config;

import com.spacefit.identity.infrastructure.config.IdentityInfrastructureConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.time.Clock;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class CustomerInfrastructureConfigurationTest {

	@Test
	void configuresUtcClockAndUuidGenerator() {
		CustomerInfrastructureConfiguration configuration = new CustomerInfrastructureConfiguration();

		assertEquals(ZoneOffset.UTC, configuration.customerClock().getZone());
		assertNotEquals(configuration.customerIdGenerator().generate(),
				configuration.customerIdGenerator().generate());
		assertNotEquals(configuration.customerEventIdGenerator().generate(),
				configuration.customerEventIdGenerator().generate());
	}

	@Test
	void keepsSingleClockWhenIdentityAndCustomerRunTogether() {
		try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
			context.register(CustomerInfrastructureConfiguration.class, IdentityInfrastructureConfiguration.class);
			context.refresh();

			assertEquals(1, context.getBeansOfType(Clock.class).size());
			assertEquals(ZoneOffset.UTC, context.getBean(Clock.class).getZone());
		}
	}
}
