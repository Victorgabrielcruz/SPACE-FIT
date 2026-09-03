package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.application.port.LabelRepository;
import com.spacefit.catalog.domain.label.Label;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Repository
class LabelRepositoryAdapter implements LabelRepository {
	private final SpringDataLabelRepository labels;
	LabelRepositoryAdapter(SpringDataLabelRepository labels) { this.labels = labels; }
	@Override @Transactional(readOnly = true) public Optional<Label> findById(UUID id) { return labels.findById(id).map(CatalogPersistenceMapper::toDomain); }
	@Override @Transactional(readOnly = true) public Optional<Label> findByProductVariantId(UUID id) { return labels.findByProductVariantId(id).map(CatalogPersistenceMapper::toDomain); }
	@Override @Transactional(readOnly = true) public Optional<Label> findByCode(String code) { return labels.findByCode(code).map(CatalogPersistenceMapper::toDomain); }
	@Override @Transactional(readOnly = true) public Optional<Label> findByBarcode(String barcode) { return labels.findByBarcode(barcode).map(CatalogPersistenceMapper::toDomain); }
	@Override @Transactional
	public Label save(Label label) {
		LabelEntity entity = labels.findById(label.id()).map(existing -> { existing.apply(label); return existing; }).orElseGet(() -> new LabelEntity(label));
		try { return CatalogPersistenceMapper.toDomain(labels.saveAndFlush(entity)); }
		catch (DataIntegrityViolationException failure) { throw CatalogConstraintTranslator.translate(failure); }
	}
}
