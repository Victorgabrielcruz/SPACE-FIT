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

@Repository
class StockReservationRepositoryAdapter implements StockReservationRepository {
	private final SpringDataStockReservationRepository reservations;
	private final EntityManager entityManager;
	StockReservationRepositoryAdapter(SpringDataStockReservationRepository reservations, EntityManager entityManager) { this.reservations = reservations; this.entityManager = entityManager; }
	@Override @Transactional public Optional<StockReservation> findByIdForUpdate(UUID id) { return reservations.findByIdForUpdate(id).map(CatalogPersistenceMapper::toDomain); }
	@Override @Transactional(readOnly = true) public Optional<StockReservation> findByReference(StockReference reference) { return reservations.findByReferenceTypeAndReferenceId(reference.type(), reference.id()).map(CatalogPersistenceMapper::toDomain); }
	@Override @Transactional public Optional<StockReservation> findByReferenceForUpdate(StockReference reference) {
		entityManager.createNativeQuery("select pg_advisory_xact_lock(hashtextextended(:key, 0))")
				.setParameter("key", reference.type() + ':' + reference.id()).getSingleResult();
		return reservations.findByReferenceForUpdate(reference.type(), reference.id()).map(CatalogPersistenceMapper::toDomain);
	}
	@Override @Transactional
	public StockReservation save(StockReservation reservation) {
		StockReservationEntity entity = reservations.findById(reservation.id()).map(existing -> { existing.apply(reservation); return existing; }).orElseGet(() -> new StockReservationEntity(reservation));
		try { return CatalogPersistenceMapper.toDomain(reservations.saveAndFlush(entity)); }
		catch (DataIntegrityViolationException failure) { throw CatalogConstraintTranslator.translate(failure); }
	}
}
