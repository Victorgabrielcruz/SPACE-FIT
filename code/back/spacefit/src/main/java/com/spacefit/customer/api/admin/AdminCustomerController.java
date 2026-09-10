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

/**
 * Controller REST administrativo de clientes, expondo consulta e listagem
 * operacional para operadores com a authority
 * {@link CustomerPermissions#CUSTOMER_READ_ALL}, exigida tanto no nível de
 * classe (via {@code @PreAuthorize}) quanto reforçada em
 * {@code CustomerAdminService}.
 *
 * <p>Não permite edição de senha, roles ou permissions do cliente; expõe
 * apenas o detalhe operacional mínimo definido em {@link CustomerAdminResponse}.
 * Todos os responses usam {@code Cache-Control: no-store}.</p>
 */
@Validated
@RestController
@RequestMapping("/api/v1/admin/customers")
@PreAuthorize(CustomerPermissions.HAS_CUSTOMER_READ_ALL)
public class AdminCustomerController {

	private final CustomerAdminService customers;

	/**
	 * Constrói o controller com o serviço de aplicação administrativo.
	 *
	 * @param customers serviço de aplicação que implementa os casos de uso
	 *     administrativos de clientes
	 */
	public AdminCustomerController(CustomerAdminService customers) {
		this.customers = customers;
	}

	/**
	 * Lista/pesquisa clientes de forma paginada
	 * ({@code GET /api/v1/admin/customers}).
	 *
	 * @param name filtro opcional por nome (busca parcial)
	 * @param active filtro opcional por status ativo/inativo
	 * @param page número da página, começando em zero
	 * @param size tamanho da página, entre 1 e 100
	 * @return {@code 200 OK} com a página de {@link CustomerAdminResponse}
	 *     correspondente aos critérios informados
	 */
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

	/**
	 * Obtém o detalhe operacional mínimo de um cliente
	 * ({@code GET /api/v1/admin/customers/{customerId}}).
	 *
	 * @param customerId identificador do cliente consultado
	 * @return {@code 200 OK} com o {@link CustomerAdminResponse}
	 *     correspondente; {@code 404 NOT_FOUND} se o cliente não existir
	 */
	@GetMapping("/{customerId}")
	public ResponseEntity<CustomerAdminResponse> get(@PathVariable UUID customerId) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(CustomerAdminResponse.from(customers.get(customerId)));
	}
}
