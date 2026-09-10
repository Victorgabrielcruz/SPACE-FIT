package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.application.port.StockReservationRepository;
import com.spacefit.catalog.domain.stock.StockReference;
import com.spacefit.catalog.domain.stock.StockReservation;
import jakarta.persistence.EntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Adapter (Hexagonal Architecture) que implementa o port {@link StockReservationRepository} da
 * camada de application usando Spring Data JPA e um bloqueio consultivo transacional do
 * PostgreSQL ({@code pg_advisory_xact_lock}) para serializar operações concorrentes sobre a
 * mesma referência externa antes mesmo de a linha existir no banco.
 */
@Repository
class StockReservationRepositoryAdapter implements StockReservationRepository {
	private final SpringDataStockReservationRepository reservations;
	private final EntityManager entityManager;
	/**
	 * @param reservations repositório Spring Data
	 * @param entityManager contexto JPA usado nas operações em lote
	 */
	StockReservationRepositoryAdapter(SpringDataStockReservationRepository reservations, EntityManager entityManager) { this.reservations = reservations; this.entityManager = entityManager; }
	/**
	 * Implementa {@link StockReservationRepository#findByIdForUpdate(UUID)}, buscando a reserva
	 * com bloqueio pessimista para atualização.
	 *
	 * @param id identificador da reserva de estoque
	 * @return a reserva encontrada, ou vazio se não existir
	 */
	@Override @Transactional public Optional<StockReservation> findByIdForUpdate(UUID id) { return reservations.findByIdForUpdate(id).map(CatalogPersistenceMapper::toDomain); }
	/**
	 * Implementa {@link StockReservationRepository#findByReference(StockReference)}.
	 *
	 * @param reference referência externa (tipo e identificador) associada à reserva
	 * @return a reserva encontrada, ou vazio se não existir
	 */
	@Override @Transactional(readOnly = true) public Optional<StockReservation> findByReference(StockReference reference) { return reservations.findByReferenceTypeAndReferenceId(reference.type(), reference.id()).map(CatalogPersistenceMapper::toDomain); }
	/**
	 * Implementa {@link StockReservationRepository#findByReferenceForUpdate(StockReference)},
	 * primeiro obtendo um bloqueio consultivo transacional do PostgreSQL sobre a chave da
	 * referência externa (para serializar até mesmo a criação da primeira reserva) e, em
	 * seguida, buscando a reserva existente com bloqueio pessimista.
	 *
	 * @param reference referência externa (tipo e identificador) associada à reserva
	 * @return a reserva encontrada, ou vazio se ainda não existir
	 */
	@Override @Transactional public Optional<StockReservation> findByReferenceForUpdate(StockReference reference) {
		entityManager.createNativeQuery("select pg_advisory_xact_lock(hashtextextended(:key, 0))")
				.setParameter("key", reference.type() + ':' + reference.id()).getSingleResult();
		return reservations.findByReferenceForUpdate(reference.type(), reference.id()).map(CatalogPersistenceMapper::toDomain);
	}
	/**
	 * Implementa {@link StockReservationRepository#save(StockReservation)}, inserindo ou
	 * atualizando a entidade correspondente, incluindo seus itens.
	 *
	 * @param reservation reserva de estoque a ser persistida
	 * @return a reserva persistida, com seu estado atualizado
	 * @throws RuntimeException traduzida por {@link CatalogConstraintTranslator} quando a
	 *                          persistência viola uma restrição de integridade (por exemplo,
	 *                          referência de reserva duplicada)
	 */
	@Override @Transactional
	public StockReservation save(StockReservation reservation) {
		StockReservationEntity entity = reservations.findById(reservation.id()).map(existing -> { existing.apply(reservation); return existing; }).orElseGet(() -> new StockReservationEntity(reservation));
		try { return CatalogPersistenceMapper.toDomain(reservations.saveAndFlush(entity)); }
		catch (DataIntegrityViolationException failure) { throw CatalogConstraintTranslator.translate(failure); }
	}
}
