package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.application.port.CategoryRepository;
import com.spacefit.catalog.domain.category.Category;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class CategoryRepositoryAdapter implements CategoryRepository {
	private final SpringDataCategoryRepository categories;
	CategoryRepositoryAdapter(SpringDataCategoryRepository categories) { this.categories = categories; }

	@Override @Transactional(readOnly = true)
	public Optional<Category> findById(UUID id) { return categories.findById(id).map(CatalogPersistenceMapper::toDomain); }
	@Override @Transactional
	public Optional<Category> findByIdForUpdate(UUID id) { return categories.findByIdForUpdate(id).map(CatalogPersistenceMapper::toDomain); }
	@Override @Transactional(readOnly = true)
	public List<Category> findSiblings(UUID parentId) { return categories.findSiblings(parentId).stream().map(CatalogPersistenceMapper::toDomain).toList(); }
	@Override @Transactional(readOnly = true)
	public List<Category> findAll() { return categories.findAll().stream().map(CatalogPersistenceMapper::toDomain).toList(); }
	@Override @Transactional(readOnly = true)
	public boolean existsActiveChild(UUID categoryId) { return categories.existsByParentIdAndActiveTrue(categoryId); }
	@Override @Transactional(readOnly = true)
	public boolean existsChild(UUID categoryId) { return categories.existsByParentId(categoryId); }
	@Override @Transactional
	public void delete(Category category) {
		try {
			categories.deleteById(category.id());
			categories.flush();
		} catch (DataIntegrityViolationException failure) {
			throw CatalogConstraintTranslator.translate(failure);
		}
	}

	@Override @Transactional
	public Category save(Category category) {
		CategoryEntity parent = category.parentId() == null ? null : categories.getReferenceById(category.parentId());
		CategoryEntity entity = categories.findById(category.id()).map(existing -> { existing.apply(category, parent); return existing; })
				.orElseGet(() -> new CategoryEntity(category, parent));
		try { return CatalogPersistenceMapper.toDomain(categories.saveAndFlush(entity)); }
		catch (DataIntegrityViolationException failure) { throw CatalogConstraintTranslator.translate(failure); }
	}

	@Override @Transactional
	public List<Category> saveAll(List<Category> values) {
		return values.stream().map(this::save).toList();
	}
}
