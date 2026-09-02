package com.spacefit.customer.application.port;

import com.spacefit.customer.application.model.CustomerSearchCriteria;
import com.spacefit.customer.application.model.PageRequest;
import com.spacefit.customer.application.model.PageResult;
import com.spacefit.customer.domain.customer.Customer;

import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository {

	Optional<Customer> findById(UUID customerId);

	Optional<Customer> findByUserId(UUID userId);

	Optional<Customer> findByUserIdForUpdate(UUID userId);

	Customer save(Customer customer);

	PageResult<Customer> search(CustomerSearchCriteria criteria, PageRequest pageRequest);
}
