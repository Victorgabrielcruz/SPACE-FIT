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

/**
 * Controller REST self-service de endereços do cliente autenticado, com
 * mutações exigindo {@link CustomerPermissions#ADDRESS_MANAGE_OWN} e
 * leituras exigindo {@link CustomerPermissions#CUSTOMER_READ_OWN}.
 *
 * <p>O cliente é sempre resolvido pelo {@code userId} do ator autenticado
 * (via {@code CurrentActor}); nenhum endpoint recebe {@code customerId} no
 * corpo ou no path, prevenindo IDOR. Todas as respostas usam
 * {@code Cache-Control: no-store} e as mutações propagam o header
 * {@code X-Correlation-Id}.</p>
 */
@RestController
@RequestMapping("/api/v1/customers/me/addresses")
public class CustomerAddressController {

	private final CustomerSelfService customers;
	private final CustomerCorrelationId correlationIds;

	/**
	 * Constrói o controller com o serviço de aplicação self-service e o
	 * resolvedor de correlationId.
	 *
	 * @param customers serviço de aplicação self-service de clientes
	 * @param correlationIds resolvedor do identificador de correlação da requisição
	 */
	public CustomerAddressController(CustomerSelfService customers, CustomerCorrelationId correlationIds) {
		this.customers = customers;
		this.correlationIds = correlationIds;
	}

	/**
	 * Lista todos os endereços do cliente autenticado
	 * ({@code GET /api/v1/customers/me/addresses}).
	 *
	 * @return {@code 200 OK} com a lista de {@link AddressResponse}
	 */
	@GetMapping
	@PreAuthorize(CustomerPermissions.HAS_CUSTOMER_READ_OWN)
	public ResponseEntity<List<AddressResponse>> list() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(customers.listOwnAddresses().stream().map(AddressResponse::from).toList());
	}

	/**
	 * Obtém o detalhe de um endereço específico do cliente autenticado
	 * ({@code GET /api/v1/customers/me/addresses/{addressId}}).
	 *
	 * @param addressId identificador do endereço consultado
	 * @return {@code 200 OK} com o {@link AddressResponse} correspondente;
	 *     {@code 404 NOT_FOUND} se o endereço não existir ou pertencer a
	 *     outro cliente
	 */
	@GetMapping("/{addressId}")
	@PreAuthorize(CustomerPermissions.HAS_CUSTOMER_READ_OWN)
	public ResponseEntity<AddressResponse> get(@PathVariable UUID addressId) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(AddressResponse.from(customers.getOwnAddress(addressId)));
	}

	/**
	 * Adiciona um novo endereço ao cliente autenticado
	 * ({@code POST /api/v1/customers/me/addresses}).
	 *
	 * @param request dados do endereço a criar, validados e sem
	 *     propriedades desconhecidas
	 * @return {@code 201 CREATED} com o {@link AddressResponse} do endereço
	 *     criado; {@code 400 BAD_REQUEST} se os dados forem inválidos
	 */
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

	/**
	 * Atualiza os dados cadastrais de um endereço existente do cliente
	 * autenticado ({@code PUT /api/v1/customers/me/addresses/{addressId}}).
	 *
	 * @param addressId identificador do endereço a atualizar
	 * @param request novos dados do endereço, validados e sem propriedades
	 *     desconhecidas
	 * @return {@code 200 OK} com o {@link AddressResponse} atualizado;
	 *     {@code 400 BAD_REQUEST} se os dados forem inválidos;
	 *     {@code 404 NOT_FOUND} se o endereço não existir ou pertencer a
	 *     outro cliente
	 */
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

	/**
	 * Define um endereço do cliente autenticado como principal
	 * ({@code PATCH /api/v1/customers/me/addresses/{addressId}/primary}).
	 *
	 * @param addressId identificador do endereço a se tornar principal
	 * @return {@code 200 OK} com o {@link AddressResponse} do endereço
	 *     promovido; {@code 404 NOT_FOUND} se o endereço não existir ou
	 *     pertencer a outro cliente
	 */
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

	/**
	 * Remove um endereço do cliente autenticado
	 * ({@code DELETE /api/v1/customers/me/addresses/{addressId}}).
	 *
	 * @param addressId identificador do endereço a remover
	 * @return {@code 204 NO_CONTENT} em caso de sucesso;
	 *     {@code 404 NOT_FOUND} se o endereço não existir ou pertencer a
	 *     outro cliente; {@code 409 CONFLICT} se a política de remoção o impedir
	 */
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
