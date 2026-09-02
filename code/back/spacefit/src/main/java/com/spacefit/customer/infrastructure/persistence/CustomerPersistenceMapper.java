package com.spacefit.customer.infrastructure.persistence;

import com.spacefit.customer.domain.address.Address;
import com.spacefit.customer.domain.address.PostalCode;
import com.spacefit.customer.domain.customer.Customer;
import com.spacefit.customer.domain.customer.PhoneNumber;

import java.util.List;

final class CustomerPersistenceMapper {

	private CustomerPersistenceMapper() {
	}

	static Customer toDomain(CustomerEntity entity) {
		return Customer.restore(entity.id(), entity.userId(), entity.fullName(),
				entity.phone() == null ? null : PhoneNumber.of(entity.phone()), entity.active(),
				entity.createdAt(), entity.updatedAt(), entity.version(), List.of());
	}

	static Address toDomain(AddressEntity entity) {
		return Address.restore(entity.id(), entity.customerId(), entity.label(), entity.recipientName(),
				PostalCode.of(entity.postalCode()), entity.street(), entity.number(), entity.complement(),
				entity.neighborhood(), entity.city(), entity.state(), entity.country(), entity.primary(),
				entity.createdAt(), entity.updatedAt());
	}
}
