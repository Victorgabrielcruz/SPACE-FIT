package com.spacefit.customer.infrastructure.persistence;

import com.spacefit.customer.application.CustomerAlreadyExistsException;
import com.spacefit.customer.application.model.CustomerSearchCriteria;
import com.spacefit.customer.application.model.PageRequest;
import com.spacefit.customer.application.model.PageResult;
import com.spacefit.customer.application.port.CustomerRepository;
import com.spacefit.customer.domain.customer.Customer;
import jakarta.persistence.EntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter que implementa o port {@link CustomerRepository} usando Spring Data
 * JPA, convertendo entre {@link Customer} de domínio e {@link CustomerEntity}
 * através de {@code CustomerPersistenceMapper}.
 *
 * <p>{@link #findByUserIdForUpdate} adquire bloqueio pessimista no Customer,
 * usado para serializar mutações concorrentes de endereço (ver
 * TECHNICAL.md seção 12). {@link #save} detecta violação do índice único de
 * {@code user_id} e a traduz em {@link CustomerAlreadyExistsException}, além
 * de detectar conflito de optimistic locking via comparação explícita de
 * versão.</p>
 */
@Repository
class CustomerRepositoryAdapter implements CustomerRepository {

	private final SpringDataCustomerRepository customers;
	private final EntityManager entityManager;

	/**
	 * Constrói o adapter com o repositório Spring Data subjacente.
	 *
	 * @param customers repositório Spring Data de clientes
	 * @param entityManager executor do lock transacional de registro por userId
	 */
	CustomerRepositoryAdapter(SpringDataCustomerRepository customers, EntityManager entityManager) {
		this.customers = customers;
		this.entityManager = entityManager;
	}

	@Override
	@Transactional
	public void lockRegistration(UUID userId) {
		entityManager.createNativeQuery("select pg_advisory_xact_lock(" +
				"hashtext('spacefit.customer.registration'), hashtext(cast(:userId as text)))")
				.setParameter("userId", userId.toString()).getSingleResult();
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(readOnly = true)
	public Optional<Customer> findById(UUID customerId) {
		return customers.findById(customerId).map(CustomerPersistenceMapper::toDomain);
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(readOnly = true)
	public Optional<Customer> findByUserId(UUID userId) {
		return customers.findByUserId(userId).map(CustomerPersistenceMapper::toDomain);
	}

	/**
	 * {@inheritDoc}
	 *
	 * <p>Adquire bloqueio pessimista de escrita sobre o registro do Customer,
	 * serializando mutações concorrentes de perfil e de endereços.</p>
	 */
	@Override
	@Transactional
	public Optional<Customer> findByUserIdForUpdate(UUID userId) {
		return customers.findByUserIdForUpdate(userId).map(CustomerPersistenceMapper::toDomain);
	}

	/**
	 * {@inheritDoc}
	 *
	 * @throws OptimisticLockingFailureException se a versão do Customer
	 *     persistido divergir da versão do agregado informado
	 * @throws CustomerAlreadyExistsException se a persistência violar o
	 *     índice único de {@code user_id}
	 */
	@Override
	@Transactional
	public Customer save(Customer customer) {
		CustomerEntity entity = customers.findById(customer.id()).map(existing -> {
			if (existing.version() != customer.version()) {
				throw new OptimisticLockingFailureException("Customer was concurrently modified: " + customer.id());
			}
			existing.apply(customer);
			return existing;
		}).orElseGet(() -> new CustomerEntity(customer));
		try {
			return CustomerPersistenceMapper.toDomain(customers.saveAndFlush(entity));
		} catch (DataIntegrityViolationException exception) {
			if (isUserIdUniqueViolation(exception)) {
				throw new CustomerAlreadyExistsException(customer.userId());
			}
			throw exception;
		}
	}

	/**
	 * {@inheritDoc}
	 *
	 * <p>Aplica filtros dinâmicos por nome (busca parcial, case-insensitive)
	 * e por status ativo, ordenando por data de criação decrescente e, em
	 * seguida, por identificador para garantir paginação determinística.</p>
	 */
	@Override
	@Transactional(readOnly = true)
	public PageResult<Customer> search(CustomerSearchCriteria criteria, PageRequest pageRequest) {
		Specification<CustomerEntity> specification = (root, query, builder) -> builder.conjunction();
		if (criteria.name() != null) {
			String search = "%" + criteria.name().toLowerCase(Locale.ROOT) + "%";
			specification = specification.and((root, query, builder) ->
					builder.like(builder.lower(root.get("fullName")), search));
		}
		if (criteria.active() != null) {
			specification = specification.and((root, query, builder) ->
					builder.equal(root.get("active"), criteria.active()));
		}
		org.springframework.data.domain.PageRequest springPage = org.springframework.data.domain.PageRequest.of(
				pageRequest.page(), pageRequest.size(), Sort.by(Sort.Direction.DESC, "createdAt")
						.and(Sort.by("id")));
		Page<CustomerEntity> result = customers.findAll(specification, springPage);
		return new PageResult<>(result.getContent().stream().map(CustomerPersistenceMapper::toDomain).toList(),
				result.getNumber(), result.getSize(), result.getTotalElements());
	}

	/**
	 * Verifica, percorrendo a cadeia de causas da exceção, se a violação de
	 * integridade corresponde ao índice único de {@code user_id} do
	 * Customer.
	 *
	 * @param exception exceção de violação de integridade capturada
	 * @return {@code true} se a violação corresponder ao índice único de
	 *     {@code user_id}
	 */
	private static boolean isUserIdUniqueViolation(Throwable exception) {
		for (Throwable current = exception; current != null; current = current.getCause()) {
			String message = current.getMessage();
			if (message != null) {
				String normalized = message.toLowerCase(Locale.ROOT);
				if (normalized.contains("uk_customer_user_id")
						|| normalized.contains("customer_user_id_key")) {
					return true;
				}
			}
		}
		return false;
	}
}
