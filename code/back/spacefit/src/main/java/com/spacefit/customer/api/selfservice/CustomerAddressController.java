package com.spacefit.customer.api.selfservice;

import com.spacefit.customer.api.common.CustomerCorrelationId;
import com.spacefit.customer.application.CustomerPermissions;
import com.spacefit.customer.application.CustomerSelfService;
import com.spacefit.customer.application.model.AddAddressCommand;
import com.spacefit.customer.application.model.UpdateAddressCommand;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/customers/me/addresses")
public class CustomerAddressController {

	private final CustomerSelfService customers;
	private final CustomerCorrelationId correlationIds;

	public CustomerAddressController(CustomerSelfService customers, CustomerCorrelationId correlationIds) {
		this.customers = customers;
		this.correlationIds = correlationIds;
	}

	@GetMapping
	@PreAuthorize(CustomerPermissions.HAS_CUSTOMER_READ_OWN)
	public ResponseEntity<List<AddressResponse>> list() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(customers.listOwnAddresses().stream().map(AddressResponse::from).toList());
	}

	@GetMapping("/{addressId}")
	@PreAuthorize(CustomerPermissions.HAS_CUSTOMER_READ_OWN)
	public ResponseEntity<AddressResponse> get(@PathVariable UUID addressId) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(AddressResponse.from(customers.getOwnAddress(addressId)));
	}

	@PostMapping
	@PreAuthorize(CustomerPermissions.HAS_ADDRESS_MANAGE_OWN)
	public ResponseEntity<AddressResponse> create(@Valid @RequestBody CreateAddressRequest request) {
		UUID correlationId = correlationIds.current();
		AddressResponse response = AddressResponse.from(customers.addAddress(new AddAddressCommand(
				AddressRequestMapper.toInput(request), request.primary(), correlationId)));
		return ResponseEntity.status(HttpStatus.CREATED)
				.header(CustomerCorrelationId.HEADER_NAME, correlationId.toString())
				.cacheControl(CacheControl.noStore())
				.body(response);
	}

	@PutMapping("/{addressId}")
	@PreAuthorize(CustomerPermissions.HAS_ADDRESS_MANAGE_OWN)
	public ResponseEntity<AddressResponse> update(@PathVariable UUID addressId,
			@Valid @RequestBody UpdateAddressRequest request) {
		UUID correlationId = correlationIds.current();
		AddressResponse response = AddressResponse.from(customers.updateAddress(new UpdateAddressCommand(
				addressId, AddressRequestMapper.toInput(request), correlationId)));
		return ResponseEntity.ok()
				.header(CustomerCorrelationId.HEADER_NAME, correlationId.toString())
				.cacheControl(CacheControl.noStore())
				.body(response);
	}

	@PatchMapping("/{addressId}/primary")
	@PreAuthorize(CustomerPermissions.HAS_ADDRESS_MANAGE_OWN)
	public ResponseEntity<AddressResponse> setPrimary(@PathVariable UUID addressId) {
		UUID correlationId = correlationIds.current();
		AddressResponse response = AddressResponse.from(customers.setPrimaryAddress(addressId, correlationId));
		return ResponseEntity.ok()
				.header(CustomerCorrelationId.HEADER_NAME, correlationId.toString())
				.cacheControl(CacheControl.noStore())
				.body(response);
	}

	@DeleteMapping("/{addressId}")
	@PreAuthorize(CustomerPermissions.HAS_ADDRESS_MANAGE_OWN)
	public ResponseEntity<Void> delete(@PathVariable UUID addressId) {
		UUID correlationId = correlationIds.current();
		customers.deleteAddress(addressId, correlationId);
		return ResponseEntity.noContent()
				.header(CustomerCorrelationId.HEADER_NAME, correlationId.toString())
				.cacheControl(CacheControl.noStore())
				.build();
	}
}
