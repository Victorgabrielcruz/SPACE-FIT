package com.spacefit.identity.infrastructure.integration;

import com.spacefit.customer.CustomerRegistrationApi;
import com.spacefit.customer.CustomerRegistrationCommand;
import com.spacefit.customer.CustomerRegistrationResult;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CustomerAccountAdapterTest {

	@Test
	void callsOnlyThePublicCustomerRegistrationBoundary() {
		CustomerRegistrationApi customers = mock(CustomerRegistrationApi.class);
		UUID userId = UUID.randomUUID();
		UUID customerId = UUID.randomUUID();
		UUID correlationId = UUID.randomUUID();
		when(customers.register(org.mockito.ArgumentMatchers.any())).thenReturn(
				new CustomerRegistrationResult(customerId, userId));
		when(customers.findCustomerIdByUserId(userId)).thenReturn(Optional.of(customerId));
		CustomerAccountAdapter adapter = new CustomerAccountAdapter(customers);

		assertEquals(customerId, adapter.createForUser(userId, "Maria Silva", "31999990000", correlationId));
		assertEquals(Optional.of(customerId), adapter.findCustomerIdByUserId(userId));

		ArgumentCaptor<CustomerRegistrationCommand> command = ArgumentCaptor.forClass(CustomerRegistrationCommand.class);
		verify(customers).register(command.capture());
		assertEquals(userId, command.getValue().userId());
		assertEquals(correlationId, command.getValue().correlationId());
	}
}
