package com.spacefit.customer.infrastructure.persistence;

import com.spacefit.customer.application.port.AddressRepository;
import com.spacefit.customer.domain.address.Address;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Repository
class AddressRepositoryAdapter implements AddressRepository {

	private final SpringDataAddressRepository addresses;

	AddressRepositoryAdapter(SpringDataAddressRepository addresses) {
		this.addresses = addresses;
	}

	@Override
	@Transactional(readOnly = true)
	public List<Address> findAllByCustomerId(UUID customerId) {
		return addresses.findAllByCustomerIdOrderByCreatedAtAscIdAsc(customerId).stream()
				.map(CustomerPersistenceMapper::toDomain).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public java.util.Optional<Address> findByCustomerIdAndId(UUID customerId, UUID addressId) {
		return addresses.findByCustomerIdAndId(customerId, addressId).map(CustomerPersistenceMapper::toDomain);
	}

	@Override
	@Transactional
	public Address save(Address address) {
		return CustomerPersistenceMapper.toDomain(addresses.saveAndFlush(entity(address)));
	}

	@Override
	@Transactional
	public List<Address> saveAll(List<Address> domainAddresses) {
		Objects.requireNonNull(domainAddresses, "Addresses are required");
		if (domainAddresses.isEmpty()) {
			return List.of();
		}
		if (domainAddresses.stream().anyMatch(Objects::isNull)) {
			throw new IllegalArgumentException("Addresses cannot contain null");
		}
		UUID customerId = domainAddresses.getFirst().customerId();
		if (domainAddresses.stream().anyMatch(address -> !customerId.equals(address.customerId()))) {
			throw new IllegalArgumentException("All addresses must belong to the same customer");
		}

		// Two-phase update prevents a transient violation of the partial unique primary index.
		addresses.clearPrimary(customerId);
		List<AddressEntity> saved = addresses.saveAllAndFlush(domainAddresses.stream()
				.map(this::entity).toList());
		return saved.stream().map(CustomerPersistenceMapper::toDomain).toList();
	}

	@Override
	@Transactional
	public void deleteByCustomerIdAndId(UUID customerId, UUID addressId) {
		addresses.deleteByCustomerIdAndId(customerId, addressId);
	}

	private AddressEntity entity(Address address) {
		return addresses.findById(address.id()).map(existing -> {
			existing.apply(address);
			return existing;
		}).orElseGet(() -> new AddressEntity(address));
	}
}
