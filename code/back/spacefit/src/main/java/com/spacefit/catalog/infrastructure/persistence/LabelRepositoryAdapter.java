package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.application.port.LabelRepository;
import com.spacefit.catalog.domain.label.Label;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Adapter (Hexagonal Architecture) que implementa o port {@link LabelRepository} da camada de
 * application usando Spring Data JPA para persistência das etiquetas de variantes de produto.
 */
@Repository
class LabelRepositoryAdapter implements LabelRepository {
	private final SpringDataLabelRepository labels;
	/** @param labels repositório Spring Data de etiquetas */
	LabelRepositoryAdapter(SpringDataLabelRepository labels) { this.labels = labels; }
	/**
	 * Implementa {@link LabelRepository#findById(UUID)}.
	 *
	 * @param id identificador da etiqueta
	 * @return a etiqueta encontrada, ou vazio se não existir
	 */
	@Override @Transactional(readOnly = true) public Optional<Label> findById(UUID id) { return labels.findById(id).map(CatalogPersistenceMapper::toDomain); }
	/**
	 * Implementa {@link LabelRepository#findByProductVariantId(UUID)}.
	 *
	 * @param id identificador da variante de produto
	 * @return a etiqueta associada à variante, ou vazio se não existir
	 */
	@Override @Transactional(readOnly = true) public Optional<Label> findByProductVariantId(UUID id) { return labels.findByProductVariantId(id).map(CatalogPersistenceMapper::toDomain); }
	/**
	 * Implementa {@link LabelRepository#findByCode(String)}.
	 *
	 * @param code código único da etiqueta
	 * @return a etiqueta correspondente, ou vazio se não existir
	 */
	@Override @Transactional(readOnly = true) public Optional<Label> findByCode(String code) { return labels.findByCode(code).map(CatalogPersistenceMapper::toDomain); }
	/**
	 * Implementa {@link LabelRepository#findByBarcode(String)}.
	 *
	 * @param barcode código de barras único da etiqueta
	 * @return a etiqueta correspondente, ou vazio se não existir
	 */
	@Override @Transactional(readOnly = true) public Optional<Label> findByBarcode(String barcode) { return labels.findByBarcode(barcode).map(CatalogPersistenceMapper::toDomain); }
	/**
	 * Implementa {@link LabelRepository#save(Label)}, inserindo ou atualizando a entidade
	 * correspondente.
	 *
	 * @param label etiqueta a ser persistida
	 * @return a etiqueta persistida, com seu estado atualizado
	 * @throws RuntimeException traduzida por {@link CatalogConstraintTranslator} quando a
	 *                          persistência viola uma restrição de integridade (por exemplo,
	 *                          código ou código de barras duplicado)
	 */
	@Override @Transactional
	public Label save(Label label) {
		LabelEntity entity = labels.findById(label.id()).map(existing -> { existing.apply(label); return existing; }).orElseGet(() -> new LabelEntity(label));
		try { return CatalogPersistenceMapper.toDomain(labels.saveAndFlush(entity)); }
		catch (DataIntegrityViolationException failure) { throw CatalogConstraintTranslator.translate(failure); }
	}
}
