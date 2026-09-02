package com.spacefit.customer.infrastructure.persistence;

import com.spacefit.customer.domain.address.Address;
import com.spacefit.customer.domain.address.BrazilianState;
import com.spacefit.customer.domain.address.PostalCode;
import com.spacefit.customer.domain.customer.Customer;
import com.spacefit.customer.domain.customer.PhoneNumber;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomerPersistenceMapperTest {

	private static final Instant NOW = Instant.parse("2026-09-02T12:00:00Z");

	@Test
	void mapsCustomerExplicitlyWithoutHydratingAddresses() {
		Customer source = Customer.create(UUID.randomUUID(), UUID.randomUUID(), "Maria da Silva",
				PhoneNumber.of("+55 (11) 99999-9999"), NOW);

		Customer mapped = CustomerPersistenceMapper.toDomain(new CustomerEntity(source));

		assertEquals(source.id(), mapped.id());
		assertEquals(source.userId(), mapped.userId());
		assertEquals("+5511999999999", mapped.phone().value());
		assertTrue(mapped.addresses().isEmpty());
	}

	@Test
	void mapsAllAddressColumnsAndOptionalValues() {
		Address source = Address.restore(UUID.randomUUID(), UUID.randomUUID(), null, "Maria da Silva",
				PostalCode.of("01310-100"), "Avenida Paulista", "S/N", null, "Bela Vista",
				"São Paulo", BrazilianState.SP, "BR", true, NOW, NOW.plusSeconds(1));

		Address mapped = CustomerPersistenceMapper.toDomain(new AddressEntity(source));

		assertEquals(source.id(), mapped.id());
		assertEquals(source.customerId(), mapped.customerId());
		assertEquals("01310100", mapped.postalCode().value());
		assertEquals(BrazilianState.SP, mapped.state());
		assertTrue(mapped.primary());
		assertNull(mapped.label());
		assertNull(mapped.complement());
	}
}
