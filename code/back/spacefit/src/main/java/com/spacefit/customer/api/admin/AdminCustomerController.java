package com.spacefit.customer.api.admin;

import com.spacefit.customer.api.common.PageResponse;
import com.spacefit.customer.application.CustomerAdminService;
import com.spacefit.customer.application.CustomerPermissions;
import com.spacefit.customer.application.model.CustomerSearchCriteria;
import com.spacefit.customer.application.model.PageRequest;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/customers")
@PreAuthorize(CustomerPermissions.HAS_CUSTOMER_READ_ALL)
public class AdminCustomerController {

	private final CustomerAdminService customers;

	public AdminCustomerController(CustomerAdminService customers) {
		this.customers = customers;
	}

	@GetMapping
	public ResponseEntity<PageResponse<CustomerAdminResponse>> list(
			@RequestParam(required = false) String name,
			@RequestParam(required = false) Boolean active,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		PageResponse<CustomerAdminResponse> response = PageResponse.from(customers.list(
				new CustomerSearchCriteria(name, active), new PageRequest(page, size)), CustomerAdminResponse::from);
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(response);
	}

	@GetMapping("/{customerId}")
	public ResponseEntity<CustomerAdminResponse> get(@PathVariable UUID customerId) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(CustomerAdminResponse.from(customers.get(customerId)));
	}
}
