package com.spacefit.customer.application;

import com.spacefit.customer.AddressSnapshot;
import com.spacefit.customer.CustomerCheckoutView;
import com.spacefit.customer.CustomerQueryApi;
import com.spacefit.customer.CustomerSummary;
import com.spacefit.customer.application.port.AddressRepository;
import com.spacefit.customer.application.port.CustomerRepository;
import com.spacefit.customer.domain.address.Address;
import com.spacefit.customer.domain.address.AddressNotFoundException;
import com.spacefit.customer.domain.customer.Customer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Serviço de aplicação que implementa {@link CustomerQueryApi}, o boundary
 * público de leitura consumido por outros módulos (por exemplo, Order),
 * orquestrando os ports {@link CustomerRepository} e {@link AddressRepository}
 * sem expor entidades de domínio.
 *
 * <p>Todas as consultas de checkout validam que o Customer está ativo
 * (regra 3) antes de retornar dados, e nunca retornam entidades ou coleções
 * lazy — apenas DTOs mínimos e imutáveis.</p>
 */
@Service
public class CustomerQueryService implements CustomerQueryApi {

	private final CustomerRepository customers;
	private final AddressRepository addresses;

	/**
	 * Constrói o serviço com os ports de persistência de clientes e
	 * endereços.
	 *
	 * @param customers port de persistência de clientes
	 * @param addresses port de persistência de endereços
	 */
	public CustomerQueryService(CustomerRepository customers, AddressRepository addresses) {
		this.customers = customers;
		this.addresses = addresses;
	}

	/**
	 * Localiza o resumo do cliente associado a um usuário do Identity.
	 *
	 * @param userId identificador externo único do usuário
	 * @return o {@link CustomerSummary} correspondente, se existir
	 */
	@Override
	@Transactional(readOnly = true)
	public Optional<CustomerSummary> findByUserId(UUID userId) {
		Objects.requireNonNull(userId, "User id is required");
		return customers.findByUserId(userId)
				.map(customer -> new CustomerSummary(customer.id(), customer.fullName(), customer.active()));
	}

	/**
	 * Obtém os dados mínimos do cliente necessários ao checkout
	 * ({@code GetCustomerForCheckout}).
	 *
	 * @param customerId identificador do cliente
	 * @return a {@link CustomerCheckoutView} correspondente
	 * @throws CustomerNotFoundException se o cliente não existir
	 * @throws com.spacefit.customer.domain.customer.InactiveCustomerException
	 *     se o cliente estiver inativo
	 */
	@Override
	@Transactional(readOnly = true)
	public CustomerCheckoutView getForCheckout(UUID customerId) {
		Customer customer = customer(customerId);
		customer.requireActiveForCheckout();
		return new CustomerCheckoutView(customer.id(), customer.fullName(),
				customer.phone() == null ? null : customer.phone().value());
	}

	/**
	 * Obtém o snapshot imutável de um endereço para uso no checkout
	 * ({@code GetAddressForCheckout}), validando ownership do endereço em
	 * relação ao cliente informado.
	 *
	 * @param customerId identificador do cliente proprietário do endereço
	 * @param addressId identificador do endereço
	 * @return o {@link AddressSnapshot} correspondente
	 * @throws CustomerNotFoundException se o cliente não existir
	 * @throws com.spacefit.customer.domain.customer.InactiveCustomerException
	 *     se o cliente estiver inativo
	 * @throws AddressNotFoundException se o endereço não existir ou não
	 *     pertencer ao cliente informado
	 */
	@Override
	@Transactional(readOnly = true)
	public AddressSnapshot getAddressForCheckout(UUID customerId, UUID addressId) {
		Customer customer = customer(customerId);
		customer.requireActiveForCheckout();
		Address address = addresses.findByCustomerIdAndId(customerId,
				Objects.requireNonNull(addressId, "Address id is required"))
				.orElseThrow(() -> new AddressNotFoundException(addressId));
		return address.snapshot();
	}

	/**
	 * Localiza um cliente pelo identificador, lançando exceção se ausente.
	 *
	 * @param customerId identificador do cliente
	 * @return o agregado {@link Customer} encontrado
	 * @throws CustomerNotFoundException se o cliente não existir
	 */
	private Customer customer(UUID customerId) {
		Objects.requireNonNull(customerId, "Customer id is required");
		return customers.findById(customerId).orElseThrow(() -> new CustomerNotFoundException(customerId));
	}
}
