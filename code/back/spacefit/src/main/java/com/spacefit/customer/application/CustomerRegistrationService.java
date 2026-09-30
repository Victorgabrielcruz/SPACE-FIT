package com.spacefit.customer.application;

import com.spacefit.customer.CustomerRegistrationApi;
import com.spacefit.customer.CustomerRegistrationCommand;
import com.spacefit.customer.CustomerRegistrationResult;
import com.spacefit.customer.application.port.CustomerIdGenerator;
import com.spacefit.customer.application.port.CustomerEventIdGenerator;
import com.spacefit.customer.application.port.CustomerEventPublisher;
import com.spacefit.customer.application.port.CustomerRepository;
import com.spacefit.customer.domain.customer.Customer;
import com.spacefit.customer.domain.customer.PhoneNumber;
import com.spacefit.customer.domain.DomainValidationException;
import com.spacefit.customer.event.CustomerCreatedEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Serviço de aplicação que implementa {@link CustomerRegistrationApi}, o
 * boundary público usado pelo módulo Identity para solicitar o cadastro
 * comercial do cliente.
 *
 * <p>O registro é idempotente por {@code userId} (regra 1): uma repetição
 * com dados compatíveis retorna o Customer já existente sem efeitos
 * colaterais adicionais, enquanto uma repetição com dados divergentes
 * lança {@link CustomerAlreadyExistsException}. O evento
 * {@code CustomerCreated} só é publicado após a persistência bem-sucedida de
 * um novo Customer, nunca em caso de idempotência (retorno do existente) ou
 * de conflito.</p>
 */
@Service
public class CustomerRegistrationService implements CustomerRegistrationApi {

	private final CustomerRepository customers;
	private final CustomerIdGenerator ids;
	private final CustomerEventIdGenerator eventIds;
	private final CustomerEventPublisher events;
	private final Clock clock;

	/**
	 * Constrói o serviço com os ports necessários ao cadastro idempotente e
	 * à publicação do evento de criação.
	 *
	 * @param customers port de persistência de clientes
	 * @param ids gerador de identificadores de Customer
	 * @param eventIds gerador de identificadores de evento
	 * @param events publicador do evento {@code CustomerCreated}
	 * @param clock relógio usado para os timestamps do agregado
	 */
	public CustomerRegistrationService(CustomerRepository customers, CustomerIdGenerator ids,
			CustomerEventIdGenerator eventIds, CustomerEventPublisher events, Clock clock) {
		this.customers = customers;
		this.ids = ids;
		this.eventIds = eventIds;
		this.events = events;
		this.clock = clock;
	}

	/**
	 * Registra um novo Customer para o {@code userId} informado, ou retorna
	 * o Customer já existente quando a requisição é uma repetição idempotente
	 * com os mesmos dados.
	 *
	 * @param command dados do cadastro solicitado
	 * @return o resultado do registro, com o identificador do Customer
	 *     criado ou já existente
	 * @throws CustomerAlreadyExistsException se já existir um Customer para o
	 *     {@code userId} com nome ou telefone divergentes do solicitado
	 * @throws com.spacefit.customer.domain.DomainValidationException se os
	 *     dados do comando violarem alguma invariante de domínio
	 */
	@Override
	@Transactional(noRollbackFor = {DomainValidationException.class, CustomerAlreadyExistsException.class})
	public CustomerRegistrationResult register(CustomerRegistrationCommand command) {
		Objects.requireNonNull(command, "Customer registration command is required");
		customers.lockRegistration(command.userId());
		Instant now = clock.instant();
		PhoneNumber requestedPhone = optionalPhone(command.phone());
		Optional<Customer> existing = customers.findByUserId(command.userId());
		if (existing.isPresent()) {
			Customer persisted = existing.get();
			Customer requested = Customer.create(persisted.id(), command.userId(), command.fullName(),
					requestedPhone, now);
			if (!persisted.fullName().equals(requested.fullName())
					|| !Objects.equals(persisted.phone(), requested.phone())) {
				throw new CustomerAlreadyExistsException(command.userId());
			}
			return new CustomerRegistrationResult(persisted.id(), persisted.userId());
		}

		Customer created = Customer.create(ids.generate(), command.userId(), command.fullName(), requestedPhone, now);
		Customer saved = customers.save(created);
		events.publish(CustomerCreatedEvent.create(eventIds.generate(), command.correlationId(),
				saved.id(), saved.userId(), saved.createdAt()));
		return new CustomerRegistrationResult(saved.id(), saved.userId());
	}

	/**
	 * Localiza o identificador do Customer associado a um usuário do
	 * Identity.
	 *
	 * @param userId identificador externo único do usuário
	 * @return o identificador do Customer correspondente, se existir
	 */
	@Override
	@Transactional(readOnly = true)
	public Optional<UUID> findCustomerIdByUserId(UUID userId) {
		Objects.requireNonNull(userId, "User id is required");
		return customers.findByUserId(userId).map(Customer::id);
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
