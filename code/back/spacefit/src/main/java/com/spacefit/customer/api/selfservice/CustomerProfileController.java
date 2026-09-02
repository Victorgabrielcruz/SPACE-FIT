package com.spacefit.customer.api.selfservice;

import com.spacefit.customer.api.common.CustomerCorrelationId;
import com.spacefit.customer.application.CustomerPermissions;
import com.spacefit.customer.application.CustomerSelfService;
import com.spacefit.customer.application.model.UpdateCustomerProfileCommand;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/customers/me")
public class CustomerProfileController {

	private final CustomerSelfService customers;
	private final CustomerCorrelationId correlationIds;

	public CustomerProfileController(CustomerSelfService customers, CustomerCorrelationId correlationIds) {
		this.customers = customers;
		this.correlationIds = correlationIds;
	}

	@GetMapping
	@PreAuthorize(CustomerPermissions.HAS_CUSTOMER_READ_OWN)
	public ResponseEntity<CustomerProfileResponse> get() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(CustomerProfileResponse.from(customers.getOwnProfile()));
	}

	@PutMapping
	@PreAuthorize(CustomerPermissions.HAS_CUSTOMER_UPDATE_OWN)
	public ResponseEntity<CustomerProfileResponse> update(@Valid @RequestBody UpdateCustomerProfileRequest request) {
		UUID correlationId = correlationIds.current();
		CustomerProfileResponse response = CustomerProfileResponse.from(customers.updateOwnProfile(
				new UpdateCustomerProfileCommand(request.fullName(), request.phone(), correlationId)));
		return ResponseEntity.ok()
				.header(CustomerCorrelationId.HEADER_NAME, correlationId.toString())
				.cacheControl(CacheControl.noStore())
				.body(response);
	}
}
