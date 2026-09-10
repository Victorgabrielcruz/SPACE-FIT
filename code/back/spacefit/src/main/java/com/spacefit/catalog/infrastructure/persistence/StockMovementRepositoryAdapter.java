package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.application.model.MovementSearchCriteria;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.PageResult;
import com.spacefit.catalog.application.port.StockMovementRepository;
import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockReference;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter (Hexagonal Architecture) que implementa o port {@link StockMovementRepository} da
 * camada de application usando Spring Data JPA e {@link Specification} (Criteria API) para
 * consultas dinâmicas do histórico auditável de movimentações de estoque.
 */
@Repository
class StockMovementRepositoryAdapter implements StockMovementRepository {
	private final SpringDataStockMovementRepository movements;
	/** @param movements repositório Spring Data do ledger de estoque */
	StockMovementRepositoryAdapter(SpringDataStockMovementRepository movements) { this.movements = movements; }

	/**
	 * Implementa {@link StockMovementRepository#findById(UUID)}.
	 *
	 * @param id identificador da movimentação de estoque
	 * @return a movimentação encontrada, ou vazio se não existir
	 */
	@Override @Transactional(readOnly = true)
	public Optional<StockMovement> findById(UUID id) {
		return movements.findById(id).map(CatalogPersistenceMapper::toDomain);
	}

	/**
	 * Implementa {@link StockMovementRepository#save(StockMovement)}, persistindo uma nova
	 * movimentação imutável de estoque.
	 *
	 * @param movement movimentação de estoque a ser persistida
	 * @return a movimentação persistida
	 */
	@Override @Transactional
	public StockMovement save(StockMovement movement) { return CatalogPersistenceMapper.toDomain(movements.saveAndFlush(new StockMovementEntity(movement))); }

	/**
	 * Implementa {@link StockMovementRepository#saveAll(Collection)}, persistindo em lote as
	 * movimentações informadas.
	 *
	 * @param source movimentações de estoque a serem persistidas
	 * @return lista das movimentações persistidas
	 */
	@Override @Transactional
	public List<StockMovement> saveAll(Collection<StockMovement> source) {
		return movements.saveAllAndFlush(source.stream().map(StockMovementEntity::new).toList()).stream().map(CatalogPersistenceMapper::toDomain).toList();
	}

	/**
	 * Implementa {@link StockMovementRepository#findByReference(StockReference)}, retornando o
	 * histórico de movimentações associado à referência externa informada, ordenado por
	 * variante de produto.
	 *
	 * @param reference referência externa (tipo e identificador) que originou as movimentações
	 * @return lista de movimentações associadas à referência
	 */
	@Override @Transactional(readOnly = true)
	public List<StockMovement> findByReference(StockReference reference) {
		return movements.findByReferenceTypeAndReferenceIdOrderByProductVariantId(reference.type(), reference.id()).stream().map(CatalogPersistenceMapper::toDomain).toList();
	}

	/**
	 * Implementa {@link StockMovementRepository#search(MovementSearchCriteria, PageRequest)},
	 * montando dinamicamente uma {@link Specification} com os filtros informados (variante,
	 * tipo de movimentação, tipo e identificador de referência externa, e janela de datas de
	 * criação) e retornando os resultados paginados, ordenados por data de criação decrescente.
	 *
	 * @param criteria critérios de filtro da busca; pode ser {@code null}, resultando em busca
	 *                 sem filtros
	 * @param request  paginação solicitada (página e tamanho)
	 * @return página de movimentações de estoque que atendem aos critérios informados
	 */
	@Override @Transactional(readOnly = true)
	public PageResult<StockMovement> search(MovementSearchCriteria criteria, PageRequest request) {
		Specification<StockMovementEntity> specification = Specification.unrestricted();
		if (criteria != null && criteria.variantId() != null) specification = specification.and((root, query, builder) -> builder.equal(root.get("productVariantId"), criteria.variantId()));
		if (criteria != null && criteria.type() != null) specification = specification.and((root, query, builder) -> builder.equal(root.get("type"), criteria.type()));
		if (criteria != null && criteria.referenceType() != null) specification = specification.and((root, query, builder) -> builder.equal(root.get("referenceType"), criteria.referenceType().strip().toUpperCase(java.util.Locale.ROOT)));
		if (criteria != null && criteria.referenceId() != null) specification = specification.and((root, query, builder) -> builder.equal(root.get("referenceId"), criteria.referenceId()));
		if (criteria != null && criteria.from() != null) specification = specification.and((root, query, builder) -> builder.greaterThanOrEqualTo(root.get("createdAt"), criteria.from()));
		if (criteria != null && criteria.to() != null) specification = specification.and((root, query, builder) -> builder.lessThanOrEqualTo(root.get("createdAt"), criteria.to()));
		var pageable = org.springframework.data.domain.PageRequest.of(request.page(), request.size(), Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id")));
		Page<StockMovementEntity> result = movements.findAll(specification, pageable);
		return new PageResult<>(result.getContent().stream().map(CatalogPersistenceMapper::toDomain).toList(), result.getNumber(), result.getSize(), result.getTotalElements());
	}
}
