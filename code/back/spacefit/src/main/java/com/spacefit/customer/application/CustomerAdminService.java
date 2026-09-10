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

/**
 * Serviço de aplicação que expõe os casos de uso administrativos de consulta
 * de clientes, restritos a atores com a authority
 * {@link CustomerPermissions#CUSTOMER_READ_ALL}.
 *
 * <p>Orquestra o port {@link CustomerRepository} e traduz o agregado de
 * domínio {@code Customer} para o DTO {@link CustomerAdminView}, garantindo
 * que dados excessivos ou sensíveis (senha, roles, permissions) nunca sejam
 * expostos ao operador administrativo.</p>
 */
@Service
public class CustomerAdminService {

	private final CustomerRepository customers;
	private final CustomerActorAuthorization authorization;

	/**
	 * Constrói o serviço com o repositório de clientes e o verificador de
	 * authority utilizados pelos casos de uso administrativos.
	 *
	 * @param customers port de persistência de clientes
	 * @param authorization verificador de authority do ator autenticado
	 */
	public CustomerAdminService(CustomerRepository customers, CustomerActorAuthorization authorization) {
		this.customers = customers;
		this.authorization = authorization;
	}

	/**
	 * Lista/pesquisa clientes de forma paginada para uso administrativo
	 * ({@code ListCustomersAdmin}).
	 *
	 * @param criteria critérios de busca (nome, status ativo, etc.)
	 * @param pageRequest parâmetros de paginação
	 * @return página de {@link CustomerAdminView} correspondente aos critérios
	 * @throws CustomerAccessDeniedException se o ator não possuir
	 *     {@code CUSTOMER_READ_ALL}
	 */
	@Transactional(readOnly = true)
	public PageResult<CustomerAdminView> list(CustomerSearchCriteria criteria, PageRequest pageRequest) {
		authorization.require(CustomerPermissions.CUSTOMER_READ_ALL);
		Objects.requireNonNull(criteria, "Customer search criteria is required");
		Objects.requireNonNull(pageRequest, "Page request is required");
		PageResult<com.spacefit.customer.domain.customer.Customer> result = customers.search(criteria, pageRequest);
		return new PageResult<>(result.content().stream().map(CustomerAdminView::from).toList(),
				result.page(), result.size(), result.totalElements());
	}

	/**
	 * Obtém o detalhe operacional mínimo de um cliente para uso
	 * administrativo ({@code GetCustomerAdmin}).
	 *
	 * @param customerId identificador do cliente consultado
	 * @return a {@link CustomerAdminView} correspondente
	 * @throws CustomerAccessDeniedException se o ator não possuir
	 *     {@code CUSTOMER_READ_ALL}
	 * @throws CustomerNotFoundException se não existir cliente com esse
	 *     identificador
	 */
	@Transactional(readOnly = true)
	public CustomerAdminView get(UUID customerId) {
		authorization.require(CustomerPermissions.CUSTOMER_READ_ALL);
		Objects.requireNonNull(customerId, "Customer id is required");
		return customers.findById(customerId).map(CustomerAdminView::from)
				.orElseThrow(() -> new CustomerNotFoundException(customerId));
	}
}
