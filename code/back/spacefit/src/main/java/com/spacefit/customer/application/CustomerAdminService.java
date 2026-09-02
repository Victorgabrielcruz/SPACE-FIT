package com.spacefit.customer.application;

import com.spacefit.customer.application.model.CustomerAdminView;
import com.spacefit.customer.application.model.CustomerSearchCriteria;
import com.spacefit.customer.application.model.PageRequest;
import com.spacefit.customer.application.model.PageResult;
import com.spacefit.customer.application.port.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.UUID;

@Service
public class CustomerAdminService {

	private final CustomerRepository customers;
	private final CustomerActorAuthorization authorization;

	public CustomerAdminService(CustomerRepository customers, CustomerActorAuthorization authorization) {
		this.customers = customers;
		this.authorization = authorization;
	}

	@Transactional(readOnly = true)
	public PageResult<CustomerAdminView> list(CustomerSearchCriteria criteria, PageRequest pageRequest) {
		authorization.require(CustomerActorAuthorization.CUSTOMER_READ_ALL);
		Objects.requireNonNull(criteria, "Customer search criteria is required");
		Objects.requireNonNull(pageRequest, "Page request is required");
		PageResult<com.spacefit.customer.domain.customer.Customer> result = customers.search(criteria, pageRequest);
		return new PageResult<>(result.content().stream().map(CustomerAdminView::from).toList(),
				result.page(), result.size(), result.totalElements());
	}

	@Transactional(readOnly = true)
	public CustomerAdminView get(UUID customerId) {
		authorization.require(CustomerActorAuthorization.CUSTOMER_READ_ALL);
		Objects.requireNonNull(customerId, "Customer id is required");
		return customers.findById(customerId).map(CustomerAdminView::from)
				.orElseThrow(() -> new CustomerNotFoundException(customerId));
	}
}
