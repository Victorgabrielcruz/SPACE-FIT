package com.spacefit.customer.infrastructure.persistence;

import com.spacefit.customer.application.port.AddressRepository;
import com.spacefit.customer.domain.address.Address;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Adapter que implementa o port {@link AddressRepository} usando Spring Data
 * JPA, convertendo entre {@link Address} de domínio e {@link AddressEntity}
 * através de {@code CustomerPersistenceMapper}.
 *
 * <p>A troca do endereço principal é persistida em duas fases na mesma
 * transação: primeiro limpa o principal atual de todos os endereços do
 * Customer e só então grava o estado final, evitando violação transitória
 * do índice único parcial que garante no máximo um endereço principal por
 * Customer (regra 7, ver TECHNICAL.md seção 12).</p>
 */
@Repository
class AddressRepositoryAdapter implements AddressRepository {

	private final SpringDataAddressRepository addresses;

	/**
	 * Constrói o adapter com o repositório Spring Data subjacente.
	 *
	 * @param addresses repositório Spring Data de endereços
	 */
	AddressRepositoryAdapter(SpringDataAddressRepository addresses) {
		this.addresses = addresses;
	}

	/**
	 * {@inheritDoc}
	 *
	 * <p>Retorna os endereços ordenados por data de criação e, em seguida,
	 * por identificador, garantindo ordenação determinística.</p>
	 */
	@Override
	@Transactional(readOnly = true)
	public List<Address> findAllByCustomerId(UUID customerId) {
		return addresses.findAllByCustomerIdOrderByCreatedAtAscIdAsc(customerId).stream()
				.map(CustomerPersistenceMapper::toDomain).toList();
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(readOnly = true)
	public java.util.Optional<Address> findByCustomerIdAndId(UUID customerId, UUID addressId) {
		return addresses.findByCustomerIdAndId(customerId, addressId).map(CustomerPersistenceMapper::toDomain);
	}

	/** {@inheritDoc} */
	@Override
	@Transactional
	public Address save(Address address) {
		return CustomerPersistenceMapper.toDomain(addresses.saveAndFlush(entity(address)));
	}

	/**
	 * {@inheritDoc}
	 *
	 * <p>Executa a persistência em duas fases: primeiro limpa o endereço
	 * principal de todos os endereços do Customer, depois grava o estado
	 * final de cada endereço informado, evitando violação transitória do
	 * índice único parcial de endereço principal.</p>
	 *
	 * @throws IllegalArgumentException se a lista contiver {@code null} ou
	 *     endereços pertencentes a Customers diferentes
	 */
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

	/** {@inheritDoc} */
	@Override
	@Transactional
	public void deleteByCustomerIdAndId(UUID customerId, UUID addressId) {
		addresses.deleteByCustomerIdAndId(customerId, addressId);
	}

	/**
	 * Resolve a entidade JPA correspondente ao endereço informado,
	 * atualizando-a se já existir ou criando uma nova caso contrário.
	 *
	 * @param address endereço de domínio a persistir
	 * @return a entidade JPA correspondente, pronta para ser salva
	 */
	private AddressEntity entity(Address address) {
		return addresses.findById(address.id()).map(existing -> {
			existing.apply(address);
			return existing;
		}).orElseGet(() -> new AddressEntity(address));
	}
}
