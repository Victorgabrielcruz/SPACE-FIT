package com.spacefit.customer.application.port;

import com.spacefit.customer.application.model.CustomerSearchCriteria;
import com.spacefit.customer.application.model.PageRequest;
import com.spacefit.customer.application.model.PageResult;
import com.spacefit.customer.domain.customer.Customer;

import java.util.Optional;
import java.util.UUID;

/**
 * Port (contrato) hexagonal de persistência de clientes, implementado pelo
 * adapter {@code CustomerRepositoryAdapter} em
 * {@code infrastructure.persistence}.
 */
public interface CustomerRepository {
	/** Serialize creation attempts for the same Identity user, including legacy redelivery. */
	void lockRegistration(UUID userId);

	/**
	 * Localiza um Customer pelo seu identificador comercial.
	 *
	 * @param customerId identificador do Customer
	 * @return o Customer correspondente, se existir
	 */
	Optional<Customer> findById(UUID customerId);

	/**
	 * Localiza um Customer pelo identificador externo do usuário (regra 1: um
	 * {@code userId} corresponde a no máximo um Customer).
	 *
	 * @param userId identificador externo único do usuário no Identity
	 * @return o Customer correspondente, se existir
	 */
	Optional<Customer> findByUserId(UUID userId);

	/**
	 * Localiza um Customer pelo {@code userId} adquirindo bloqueio adequado
	 * para mutações subsequentes, serializando concorrência sobre o mesmo
	 * Customer (por exemplo, ao mutar endereços).
	 *
	 * @param userId identificador externo único do usuário no Identity
	 * @return o Customer correspondente, se existir, já bloqueado para
	 *     atualização
	 */
	Optional<Customer> findByUserIdForUpdate(UUID userId);

	/**
	 * Persiste (insere ou atualiza) um Customer.
	 *
	 * @param customer agregado a persistir
	 * @return o Customer persistido
	 */
	Customer save(Customer customer);

	/**
	 * Pesquisa clientes de forma paginada, para uso administrativo.
	 *
	 * @param criteria critérios de busca
	 * @param pageRequest parâmetros de paginação
	 * @return a página de clientes correspondente aos critérios
	 */
	PageResult<Customer> search(CustomerSearchCriteria criteria, PageRequest pageRequest);
}
