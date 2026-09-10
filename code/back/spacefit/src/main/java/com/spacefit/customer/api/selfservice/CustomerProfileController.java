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

/**
 * Controller REST self-service de perfil comercial do cliente autenticado,
 * com leitura exigindo {@link CustomerPermissions#CUSTOMER_READ_OWN} e
 * atualização exigindo {@link CustomerPermissions#CUSTOMER_UPDATE_OWN}.
 *
 * <p>O cliente é sempre resolvido pelo {@code userId} do ator autenticado;
 * nenhum endpoint recebe {@code customerId} no corpo ou no path, prevenindo
 * IDOR. Todas as respostas usam {@code Cache-Control: no-store} e as
 * mutações propagam o header {@code X-Correlation-Id}.</p>
 */
@RestController
@RequestMapping("/api/v1/customers/me")
public class CustomerProfileController {

	private final CustomerSelfService customers;
	private final CustomerCorrelationId correlationIds;

	/**
	 * Constrói o controller com o serviço de aplicação self-service e o
	 * resolvedor de correlationId.
	 *
	 * @param customers serviço de aplicação self-service de clientes
	 * @param correlationIds resolvedor do identificador de correlação da requisição
	 */
	public CustomerProfileController(CustomerSelfService customers, CustomerCorrelationId correlationIds) {
		this.customers = customers;
		this.correlationIds = correlationIds;
	}

	/**
	 * Consulta o perfil comercial do cliente autenticado
	 * ({@code GET /api/v1/customers/me}).
	 *
	 * @return {@code 200 OK} com o {@link CustomerProfileResponse}; {@code 404
	 *     NOT_FOUND} se não existir Customer para o usuário autenticado
	 */
	@GetMapping
	@PreAuthorize(CustomerPermissions.HAS_CUSTOMER_READ_OWN)
	public ResponseEntity<CustomerProfileResponse> get() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(CustomerProfileResponse.from(customers.getOwnProfile()));
	}

	/**
	 * Atualiza o nome e/ou telefone do perfil do cliente autenticado
	 * ({@code PUT /api/v1/customers/me}).
	 *
	 * @param request novos dados de perfil, validados e sem propriedades
	 *     desconhecidas
	 * @return {@code 200 OK} com o {@link CustomerProfileResponse}
	 *     atualizado; {@code 400 BAD_REQUEST} se os dados forem inválidos;
	 *     {@code 409 CONFLICT} em caso de conflito de atualização concorrente
	 */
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
