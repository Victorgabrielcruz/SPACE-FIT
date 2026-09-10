package com.spacefit.customer.application;

import com.spacefit.customer.application.model.AddAddressCommand;
import com.spacefit.customer.application.model.AddressInput;
import com.spacefit.customer.application.model.AddressView;
import com.spacefit.customer.application.model.CustomerProfileView;
import com.spacefit.customer.application.model.UpdateAddressCommand;
import com.spacefit.customer.application.model.UpdateCustomerProfileCommand;
import com.spacefit.customer.application.port.AddressRepository;
import com.spacefit.customer.application.port.CustomerIdGenerator;
import com.spacefit.customer.application.port.CustomerRepository;
import com.spacefit.customer.domain.address.Address;
import com.spacefit.customer.domain.address.AddressNotFoundException;
import com.spacefit.customer.domain.address.BrazilianState;
import com.spacefit.customer.domain.address.PostalCode;
import com.spacefit.customer.domain.customer.Customer;
import com.spacefit.customer.domain.customer.PhoneNumber;
import com.spacefit.shared.CurrentActorView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Serviço de aplicação que orquestra os casos de uso self-service de perfil e
 * endereços do próprio cliente autenticado.
 *
 * <p>Orquestra os ports {@link CustomerRepository} e {@link AddressRepository},
 * exigindo em cada operação a authority apropriada
 * ({@link CustomerPermissions#CUSTOMER_READ_OWN},
 * {@link CustomerPermissions#CUSTOMER_UPDATE_OWN} ou
 * {@link CustomerPermissions#ADDRESS_MANAGE_OWN}) através de
 * {@link CustomerActorAuthorization}. O cliente é sempre resolvido pelo
 * {@code userId} do ator autenticado — nenhum método aceita
 * {@code customerId} como parâmetro externo, prevenindo IDOR entre clientes
 * distintos (regra 5).</p>
 */
@Service
public class CustomerSelfService {

	private final CustomerRepository customers;
	private final AddressRepository addresses;
	private final CustomerActorAuthorization authorization;
	private final CustomerIdGenerator ids;
	private final Clock clock;

	/**
	 * Constrói o serviço com os ports e colaboradores necessários às
	 * operações self-service.
	 *
	 * @param customers port de persistência de clientes
	 * @param addresses port de persistência de endereços
	 * @param authorization verificador de authority do ator autenticado
	 * @param ids gerador de identificadores de endereço
	 * @param clock relógio usado para os timestamps das mutações
	 */
	public CustomerSelfService(CustomerRepository customers, AddressRepository addresses,
			CustomerActorAuthorization authorization, CustomerIdGenerator ids, Clock clock) {
		this.customers = customers;
		this.addresses = addresses;
		this.authorization = authorization;
		this.ids = ids;
		this.clock = clock;
	}

	/**
	 * Consulta o perfil do cliente associado ao ator autenticado
	 * ({@code GetOwnCustomerProfile}).
	 *
	 * @return a {@link CustomerProfileView} do cliente autenticado
	 * @throws CustomerAccessDeniedException se o ator não possuir
	 *     {@code CUSTOMER_READ_OWN}
	 * @throws CustomerNotFoundException se não existir Customer para o ator
	 */
	@Transactional(readOnly = true)
	public CustomerProfileView getOwnProfile() {
		CurrentActorView actor = authorization.require(CustomerPermissions.CUSTOMER_READ_OWN);
		return CustomerProfileView.from(currentCustomer(actor.userId()));
	}

	/**
	 * Atualiza o nome completo e/ou telefone do cliente autenticado
	 * ({@code UpdateOwnCustomerProfile}).
	 *
	 * @param command dados de atualização do perfil
	 * @return a {@link CustomerProfileView} atualizada
	 * @throws CustomerAccessDeniedException se o ator não possuir
	 *     {@code CUSTOMER_UPDATE_OWN}
	 * @throws CustomerNotFoundException se não existir Customer para o ator
	 * @throws com.spacefit.customer.domain.DomainValidationException se os
	 *     novos dados violarem alguma invariante de domínio
	 */
	@Transactional
	public CustomerProfileView updateOwnProfile(UpdateCustomerProfileCommand command) {
		Objects.requireNonNull(command, "Profile update command is required");
		CurrentActorView actor = authorization.require(CustomerPermissions.CUSTOMER_UPDATE_OWN);
		Customer customer = currentCustomerForUpdate(actor.userId());
		customer.updateProfile(command.fullName(), optionalPhone(command.phone()), clock.instant());
		return CustomerProfileView.from(customers.save(customer));
	}

	/**
	 * Lista todos os endereços do cliente autenticado
	 * ({@code ListOwnAddresses}).
	 *
	 * @return a lista de {@link AddressView} do cliente autenticado
	 * @throws CustomerAccessDeniedException se o ator não possuir
	 *     {@code CUSTOMER_READ_OWN}
	 * @throws CustomerNotFoundException se não existir Customer para o ator
	 */
	@Transactional(readOnly = true)
	public List<AddressView> listOwnAddresses() {
		CurrentActorView actor = authorization.require(CustomerPermissions.CUSTOMER_READ_OWN);
		Customer customer = currentCustomer(actor.userId());
		return addresses.findAllByCustomerId(customer.id()).stream().map(AddressView::from).toList();
	}

	/**
	 * Obtém o detalhe de um endereço específico do cliente autenticado
	 * ({@code GetOwnAddress}).
	 *
	 * @param addressId identificador do endereço consultado
	 * @return a {@link AddressView} correspondente
	 * @throws CustomerAccessDeniedException se o ator não possuir
	 *     {@code CUSTOMER_READ_OWN}
	 * @throws CustomerNotFoundException se não existir Customer para o ator
	 * @throws com.spacefit.customer.domain.address.AddressNotFoundException
	 *     se o endereço não existir ou não pertencer ao cliente autenticado
	 */
	@Transactional(readOnly = true)
	public AddressView getOwnAddress(UUID addressId) {
		CurrentActorView actor = authorization.require(CustomerPermissions.CUSTOMER_READ_OWN);
		Customer customer = currentCustomer(actor.userId());
		return AddressView.from(scopedAddress(customer.id(), addressId));
	}

	/**
	 * Adiciona um novo endereço ao cliente autenticado ({@code AddAddress}),
	 * respeitando a promoção automática/opcional a principal (regras 7 e 8).
	 *
	 * @param command dados do endereço a adicionar
	 * @return a {@link AddressView} do endereço criado
	 * @throws CustomerAccessDeniedException se o ator não possuir
	 *     {@code ADDRESS_MANAGE_OWN}
	 * @throws CustomerNotFoundException se não existir Customer para o ator
	 * @throws com.spacefit.customer.domain.DomainValidationException se os
	 *     dados do endereço violarem alguma invariante de domínio
	 */
	@Transactional
	public AddressView addAddress(AddAddressCommand command) {
		Objects.requireNonNull(command, "Add address command is required");
		CurrentActorView actor = authorization.require(CustomerPermissions.ADDRESS_MANAGE_OWN);
		Customer customer = hydratedCurrentCustomerForUpdate(actor.userId());
		Instant now = clock.instant();
		Address address = createAddress(ids.generate(), customer.id(), command.address(), now);
		customer.addAddress(address, command.primary(), now);
		addresses.saveAll(customer.addresses());
		customers.save(customer);
		return AddressView.from(address);
	}

	/**
	 * Atualiza os dados cadastrais de um endereço existente do cliente
	 * autenticado ({@code UpdateAddress}), preservando seu status de
	 * principal.
	 *
	 * @param command dados de atualização do endereço
	 * @return a {@link AddressView} do endereço atualizado
	 * @throws CustomerAccessDeniedException se o ator não possuir
	 *     {@code ADDRESS_MANAGE_OWN}
	 * @throws CustomerNotFoundException se não existir Customer para o ator
	 * @throws com.spacefit.customer.domain.address.AddressNotFoundException
	 *     se o endereço não existir ou não pertencer ao cliente autenticado
	 * @throws com.spacefit.customer.domain.DomainValidationException se os
	 *     novos dados violarem alguma invariante de domínio
	 */
	@Transactional
	public AddressView updateAddress(UpdateAddressCommand command) {
		Objects.requireNonNull(command, "Update address command is required");
		CurrentActorView actor = authorization.require(CustomerPermissions.ADDRESS_MANAGE_OWN);
		Customer customer = currentCustomerForUpdate(actor.userId());
		Address address = scopedAddress(customer.id(), command.addressId());
		updateAddress(address, command.address(), clock.instant());
		return AddressView.from(addresses.save(address));
	}

	/**
	 * Remove um endereço do cliente autenticado ({@code DeleteAddress}),
	 * promovendo automaticamente o endereço remanescente mais antigo quando o
	 * removido era o principal (regra 9).
	 *
	 * @param addressId identificador do endereço a remover
	 * @param correlationId identificador de correlação da requisição, usado
	 *     para rastreabilidade
	 * @throws CustomerAccessDeniedException se o ator não possuir
	 *     {@code ADDRESS_MANAGE_OWN}
	 * @throws CustomerNotFoundException se não existir Customer para o ator
	 * @throws com.spacefit.customer.domain.address.AddressNotFoundException
	 *     se o endereço não existir ou não pertencer ao cliente autenticado
	 */
	@Transactional
	public void deleteAddress(UUID addressId, UUID correlationId) {
		Objects.requireNonNull(correlationId, "Correlation id is required");
		CurrentActorView actor = authorization.require(CustomerPermissions.ADDRESS_MANAGE_OWN);
		Customer customer = hydratedCurrentCustomerForUpdate(actor.userId());
		customer.removeAddress(addressId, clock.instant());
		addresses.deleteByCustomerIdAndId(customer.id(), addressId);
		addresses.saveAll(customer.addresses());
		customers.save(customer);
	}

	/**
	 * Define um endereço do cliente autenticado como principal
	 * ({@code SetPrimaryAddress}), despromovendo qualquer outro endereço
	 * principal anterior (regra 7).
	 *
	 * @param addressId identificador do endereço a se tornar principal
	 * @param correlationId identificador de correlação da requisição, usado
	 *     para rastreabilidade
	 * @return a {@link AddressView} do endereço promovido
	 * @throws CustomerAccessDeniedException se o ator não possuir
	 *     {@code ADDRESS_MANAGE_OWN}
	 * @throws CustomerNotFoundException se não existir Customer para o ator
	 * @throws com.spacefit.customer.domain.address.AddressNotFoundException
	 *     se o endereço não existir ou não pertencer ao cliente autenticado
	 */
	@Transactional
	public AddressView setPrimaryAddress(UUID addressId, UUID correlationId) {
		Objects.requireNonNull(correlationId, "Correlation id is required");
		CurrentActorView actor = authorization.require(CustomerPermissions.ADDRESS_MANAGE_OWN);
		Customer customer = hydratedCurrentCustomerForUpdate(actor.userId());
		customer.setPrimaryAddress(addressId, clock.instant());
		addresses.saveAll(customer.addresses());
		customers.save(customer);
		return AddressView.from(customer.address(addressId));
	}

	/**
	 * Localiza o Customer do usuário autenticado para operações de leitura.
	 *
	 * @param userId identificador externo único do usuário autenticado
	 * @return o agregado {@link Customer} correspondente
	 * @throws CustomerNotFoundException se não existir Customer para o
	 *     usuário
	 */
	private Customer currentCustomer(UUID userId) {
		return customers.findByUserId(userId).orElseThrow(CustomerNotFoundException::forCurrentUser);
	}

	/**
	 * Localiza o Customer do usuário autenticado para operações de escrita,
	 * usando bloqueio adequado à mutação (ver {@code CustomerRepository}).
	 *
	 * @param userId identificador externo único do usuário autenticado
	 * @return o agregado {@link Customer} correspondente
	 * @throws CustomerNotFoundException se não existir Customer para o
	 *     usuário
	 */
	private Customer currentCustomerForUpdate(UUID userId) {
		return customers.findByUserIdForUpdate(userId).orElseThrow(CustomerNotFoundException::forCurrentUser);
	}

	/**
	 * Localiza o Customer do usuário autenticado para mutações de endereço,
	 * reidratando o agregado com a coleção completa de endereços já
	 * carregada, necessária para que as invariantes de {@code Customer}
	 * sobre endereço principal sejam corretamente reavaliadas.
	 *
	 * @param userId identificador externo único do usuário autenticado
	 * @return o agregado {@link Customer} reidratado com seus endereços
	 * @throws CustomerNotFoundException se não existir Customer para o
	 *     usuário
	 */
	private Customer hydratedCurrentCustomerForUpdate(UUID userId) {
		Customer customer = currentCustomerForUpdate(userId);
		return Customer.restore(customer.id(), customer.userId(), customer.fullName(), customer.phone(),
				customer.active(), customer.createdAt(), customer.updatedAt(), customer.version(),
				addresses.findAllByCustomerId(customer.id()));
	}

	/**
	 * Localiza um endereço garantindo que ele pertence ao cliente informado
	 * (regra 5), prevenindo IDOR.
	 *
	 * @param customerId identificador do cliente proprietário esperado
	 * @param addressId identificador do endereço procurado
	 * @return o {@link Address} encontrado
	 * @throws com.spacefit.customer.domain.address.AddressNotFoundException
	 *     se o endereço não existir ou não pertencer ao cliente informado
	 */
	private Address scopedAddress(UUID customerId, UUID addressId) {
		Objects.requireNonNull(addressId, "Address id is required");
		return addresses.findByCustomerIdAndId(customerId, addressId)
				.orElseThrow(() -> new AddressNotFoundException(addressId));
	}

	/**
	 * Constrói um novo {@link Address} de domínio a partir dos dados de
	 * entrada informados pelo cliente.
	 *
	 * @param addressId identificador gerado para o novo endereço
	 * @param customerId identificador do cliente proprietário
	 * @param input dados de entrada do endereço
	 * @param now instante atual da criação
	 * @return o novo {@link Address}
	 */
	private static Address createAddress(UUID addressId, UUID customerId, AddressInput input, Instant now) {
		return Address.create(addressId, customerId, input.label(), input.recipientName(),
				PostalCode.of(input.postalCode()), input.street(), input.number(), input.complement(),
				input.neighborhood(), input.city(), BrazilianState.from(input.state()), input.country(), now);
	}

	/**
	 * Aplica os dados de entrada informados a um {@link Address} existente.
	 *
	 * @param address endereço a ser atualizado
	 * @param input novos dados de entrada do endereço
	 * @param now instante atual da atualização
	 */
	private static void updateAddress(Address address, AddressInput input, Instant now) {
		address.update(input.label(), input.recipientName(), PostalCode.of(input.postalCode()), input.street(),
				input.number(), input.complement(), input.neighborhood(), input.city(),
				BrazilianState.from(input.state()), input.country(), now);
	}

	/**
	 * Converte um telefone opcional em {@link PhoneNumber}, retornando
	 * {@code null} quando não informado.
	 *
	 * @param value telefone bruto, pode ser nulo ou vazio
	 * @return o {@link PhoneNumber} normalizado, ou {@code null}
	 */
	private static PhoneNumber optionalPhone(String value) {
		return value == null || value.isBlank() ? null : PhoneNumber.of(value);
	}
}
