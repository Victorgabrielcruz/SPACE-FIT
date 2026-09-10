package com.spacefit.catalog.application.port;

import com.spacefit.catalog.domain.stock.StockReference;
import com.spacefit.catalog.domain.stock.StockReservation;

import java.util.Optional;
import java.util.UUID;

/**
 * Port de saída (outbound) que abstrai a persistência de reservas de estoque, implementado
 * por um adapter JPA na camada de infraestrutura.
 */
public interface StockReservationRepository {

	/**
	 * Busca uma reserva de estoque pelo identificador, aplicando bloqueio pessimista para
	 * garantir consistência em operações concorrentes de consumo/liberação.
	 *
	 * @param id identificador da reserva
	 * @return a reserva encontrada, ou {@link Optional#empty()} caso não exista
	 */
	Optional<StockReservation> findByIdForUpdate(UUID id);

	/**
	 * Busca a reserva de estoque associada a um documento de referência externo.
	 *
	 * @param reference referência do documento externo que originou a reserva
	 * @return a reserva encontrada, ou {@link Optional#empty()} caso não exista
	 */
	Optional<StockReservation> findByReference(StockReference reference);

	/**
	 * Busca a reserva de estoque associada a um documento de referência externo, aplicando
	 * bloqueio pessimista para garantir consistência em operações concorrentes.
	 *
	 * @param reference referência do documento externo que originou a reserva
	 * @return a reserva encontrada, ou {@link Optional#empty()} caso não exista
	 */
	Optional<StockReservation> findByReferenceForUpdate(StockReference reference);

	/**
	 * Persiste (cria ou atualiza) uma reserva de estoque.
	 *
	 * @param reservation reserva a ser persistida
	 * @return a reserva persistida, com seus dados atualizados
	 */
	StockReservation save(StockReservation reservation);
}
