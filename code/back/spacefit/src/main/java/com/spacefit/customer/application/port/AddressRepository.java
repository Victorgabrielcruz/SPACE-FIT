package com.spacefit.customer.application.port;

import com.spacefit.customer.domain.address.Address;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AddressRepository {

	List<Address> findAllByCustomerId(UUID customerId);

	Optional<Address> findByCustomerIdAndId(UUID customerId, UUID addressId);

	Address save(Address address);

	List<Address> saveAll(List<Address> addresses);

	void deleteByCustomerIdAndId(UUID customerId, UUID addressId);
}
