package com.spacefit.customer;

import com.spacefit.customer.application.CustomerPermissions;
import com.spacefit.customer.application.CustomerSelfService;
import com.spacefit.customer.application.model.AddAddressCommand;
import com.spacefit.customer.application.model.AddressInput;
import com.spacefit.customer.application.model.UpdateAddressCommand;
import com.spacefit.shared.CorrelationContext;
import com.spacefit.shared.CurrentActor;
import com.spacefit.shared.CurrentActorView;
import com.spacefit.messaging.BusinessMessagePublisher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@Testcontainers(disabledWithoutDocker = true)
@ApplicationModuleTest
class CustomerModuleIntegrationTest {

	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_customer_module_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
		registry.add("spring.flyway.locations",
				() -> "classpath:db/migration/customer,classpath:db/migration/order");
	}

	@MockitoBean CurrentActor currentActor;
	@MockitoBean CorrelationContext correlationContext;
	@MockitoBean BusinessMessagePublisher messages;

	@Autowired CustomerRegistrationApi registrationApi;
	@Autowired CustomerQueryApi queryApi;
	@Autowired CustomerSelfService selfService;

	@Test
	void bootstrapsCustomerInIsolationWithOnlySharedDependenciesMocked() {
		assertNotNull(registrationApi);
		assertNotNull(queryApi);
	}

	@Test
	void providesAnImmutableAddressSnapshotThroughTheOrderFacingBoundary() {
		UUID userId = UUID.randomUUID();
		UUID correlationId = UUID.randomUUID();
		CustomerRegistrationResult customer = registrationApi.register(
				new CustomerRegistrationCommand(userId, "Maria da Silva", null, correlationId));
		when(currentActor.find()).thenReturn(Optional.of(new CurrentActorView(userId,
				Set.of(CustomerPermissions.ADDRESS_MANAGE_OWN))));
		var address = selfService.addAddress(new AddAddressCommand(address("Casa", "Avenida Paulista"),
				true, correlationId));

		AddressSnapshot checkoutSnapshot = queryApi.getAddressForCheckout(customer.customerId(), address.id());
		selfService.updateAddress(new UpdateAddressCommand(address.id(), address("Nova casa", "Rua Nova"),
				correlationId));
		AddressSnapshot currentSnapshot = queryApi.getAddressForCheckout(customer.customerId(), address.id());

		assertEquals("Avenida Paulista", checkoutSnapshot.street());
		assertEquals("Rua Nova", currentSnapshot.street());
		assertEquals(customer.customerId(), queryApi.findByUserId(userId).orElseThrow().customerId());
	}

	private static AddressInput address(String label, String street) {
		return new AddressInput(label, "Maria da Silva", "01310-100", street, "1000", null,
				"Bela Vista", "Sao Paulo", "SP", "BR");
	}
}
