package com.spacefit.customer.application.port;

import com.spacefit.customer.domain.address.Address;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port (contrato) hexagonal de persistência de endereços, implementado pelo
 * adapter {@code AddressRepositoryAdapter} em {@code infrastructure.persistence}.
 *
 * <p>Todas as consultas e mutações são sempre escopadas por
 * {@code customerId}, garantindo que um Customer nunca acesse endereços de
 * outro (regra 5).</p>
 */
public interface AddressRepository {

	/**
	 * Lista todos os endereços de um Customer.
	 *
	 * @param customerId identificador do Customer proprietário
	 * @return os endereços associados ao Customer
	 */
	List<Address> findAllByCustomerId(UUID customerId);

	/**
	 * Localiza um endereço específico de um Customer, prevenindo IDOR ao
	 * exigir sempre a combinação de {@code customerId} e {@code addressId}.
	 *
	 * @param customerId identificador do Customer proprietário esperado
	 * @param addressId identificador do endereço procurado
	 * @return o endereço correspondente, se existir e pertencer ao Customer
	 */
	Optional<Address> findByCustomerIdAndId(UUID customerId, UUID addressId);

	/**
	 * Persiste (insere ou atualiza) um único endereço.
	 *
	 * @param address endereço a persistir
	 * @return o endereço persistido
	 */
	Address save(Address address);

	/**
	 * Persiste em lote uma coleção de endereços, tipicamente usada ao
	 * reavaliar o endereço principal de um Customer.
	 *
	 * @param addresses endereços a persistir
	 * @return os endereços persistidos
	 */
	List<Address> saveAll(List<Address> addresses);

	/**
	 * Remove um endereço específico de um Customer.
	 *
	 * @param customerId identificador do Customer proprietário esperado
	 * @param addressId identificador do endereço a remover
	 */
	void deleteByCustomerIdAndId(UUID customerId, UUID addressId);
}
