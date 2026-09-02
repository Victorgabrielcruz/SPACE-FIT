package com.spacefit.customer.infrastructure.event;

import com.spacefit.customer.application.CustomerRegistrationService;
import com.spacefit.customer.application.port.CustomerEventIdGenerator;
import com.spacefit.customer.application.port.CustomerEventPublisher;
import com.spacefit.customer.application.port.CustomerIdGenerator;
import com.spacefit.customer.application.port.CustomerRepository;
import com.spacefit.customer.infrastructure.config.CustomerInfrastructureConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

class CustomerEventWiringTest {

	@Test
	void wiresRegistrationServiceWithEventInfrastructure() {
		try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
			context.register(CustomerInfrastructureConfiguration.class, SpringCustomerEventPublisher.class,
					CustomerRegistrationService.class, Dependencies.class);
			context.refresh();

			assertNotNull(context.getBean(CustomerRegistrationService.class));
			assertNotNull(context.getBean(CustomerIdGenerator.class));
			assertNotNull(context.getBean(CustomerEventIdGenerator.class));
			assertNotNull(context.getBean(CustomerEventPublisher.class));
		}
	}

	@Configuration(proxyBeanMethods = false)
	static class Dependencies {

		@Bean
		CustomerRepository customerRepository() {
			return mock(CustomerRepository.class);
		}
	}
}
