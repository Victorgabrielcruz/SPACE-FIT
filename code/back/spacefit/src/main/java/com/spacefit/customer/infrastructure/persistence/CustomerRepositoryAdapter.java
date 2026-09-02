package com.spacefit.customer.infrastructure.persistence;

import com.spacefit.customer.application.CustomerAlreadyExistsException;
import com.spacefit.customer.application.model.CustomerSearchCriteria;
import com.spacefit.customer.application.model.PageRequest;
import com.spacefit.customer.application.model.PageResult;
import com.spacefit.customer.application.port.CustomerRepository;
import com.spacefit.customer.domain.customer.Customer;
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

@Repository
class CustomerRepositoryAdapter implements CustomerRepository {

	private final SpringDataCustomerRepository customers;

	CustomerRepositoryAdapter(SpringDataCustomerRepository customers) {
		this.customers = customers;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Customer> findById(UUID customerId) {
		return customers.findById(customerId).map(CustomerPersistenceMapper::toDomain);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Customer> findByUserId(UUID userId) {
		return customers.findByUserId(userId).map(CustomerPersistenceMapper::toDomain);
	}

	@Override
	@Transactional
	public Optional<Customer> findByUserIdForUpdate(UUID userId) {
		return customers.findByUserIdForUpdate(userId).map(CustomerPersistenceMapper::toDomain);
	}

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
