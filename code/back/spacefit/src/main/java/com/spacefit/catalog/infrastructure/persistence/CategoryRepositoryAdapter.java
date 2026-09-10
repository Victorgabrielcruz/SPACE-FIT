package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.application.port.CategoryRepository;
import com.spacefit.catalog.domain.category.Category;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter (Hexagonal Architecture) que implementa o port {@link CategoryRepository} da camada
 * de application usando Spring Data JPA, isolando a camada de aplicação dos detalhes de JPA e
 * traduzindo violações de integridade do banco em exceções de domínio via
 * {@link CatalogConstraintTranslator}.
 */
@Repository
class CategoryRepositoryAdapter implements CategoryRepository {
	private final SpringDataCategoryRepository categories;
	/** @param categories repositório Spring Data de categorias */
	CategoryRepositoryAdapter(SpringDataCategoryRepository categories) { this.categories = categories; }

	/**
	 * Implementa {@link CategoryRepository#findById(UUID)} buscando a categoria sem bloqueio.
	 *
	 * @param id identificador da categoria
	 * @return a categoria encontrada, ou vazio se não existir
	 */
	@Override @Transactional(readOnly = true)
	public Optional<Category> findById(UUID id) { return categories.findById(id).map(CatalogPersistenceMapper::toDomain); }
	/**
	 * Implementa {@link CategoryRepository#findByIdForUpdate(UUID)} buscando a categoria com
	 * bloqueio pessimista para atualização.
	 *
	 * @param id identificador da categoria
	 * @return a categoria encontrada, ou vazio se não existir
	 */
	@Override @Transactional
	public Optional<Category> findByIdForUpdate(UUID id) { return categories.findByIdForUpdate(id).map(CatalogPersistenceMapper::toDomain); }
	/**
	 * Implementa {@link CategoryRepository#findSiblings(UUID)}, retornando as categorias que
	 * compartilham o mesmo pai (ou as categorias raiz, quando {@code parentId} é {@code null}).
	 *
	 * @param parentId identificador da categoria pai, ou {@code null} para categorias raiz
	 * @return lista de categorias irmãs
	 */
	@Override @Transactional(readOnly = true)
	public List<Category> findSiblings(UUID parentId) { return categories.findSiblings(parentId).stream().map(CatalogPersistenceMapper::toDomain).toList(); }
	/**
	 * Implementa {@link CategoryRepository#findAll()}, retornando todas as categorias
	 * cadastradas.
	 *
	 * @return lista com todas as categorias
	 */
	@Override @Transactional(readOnly = true)
	public List<Category> findAll() { return categories.findAll().stream().map(CatalogPersistenceMapper::toDomain).toList(); }
	/**
	 * Implementa {@link CategoryRepository#existsActiveChild(UUID)}, verificando se existe ao
	 * menos uma subcategoria ativa para a categoria informada.
	 *
	 * @param categoryId identificador da categoria pai
	 * @return {@code true} se houver ao menos uma subcategoria ativa
	 */
	@Override @Transactional(readOnly = true)
	public boolean existsActiveChild(UUID categoryId) { return categories.existsByParentIdAndActiveTrue(categoryId); }
	/**
	 * Implementa {@link CategoryRepository#existsChild(UUID)}, verificando se existe ao menos
	 * uma subcategoria (ativa ou não) para a categoria informada.
	 *
	 * @param categoryId identificador da categoria pai
	 * @return {@code true} se houver ao menos uma subcategoria
	 */
	@Override @Transactional(readOnly = true)
	public boolean existsChild(UUID categoryId) { return categories.existsByParentId(categoryId); }
	/**
	 * Implementa {@link CategoryRepository#delete(Category)}, removendo a categoria e
	 * sincronizando imediatamente a exclusão com o banco.
	 *
	 * @param category categoria a ser removida
	 * @throws RuntimeException traduzida por {@link CatalogConstraintTranslator} quando a
	 *                          exclusão viola uma restrição de integridade (por exemplo, quando
	 *                          a categoria ainda possui produtos ou subcategorias associadas)
	 */
	@Override @Transactional
	public void delete(Category category) {
		try {
			categories.deleteById(category.id());
			categories.flush();
		} catch (DataIntegrityViolationException failure) {
			throw CatalogConstraintTranslator.translate(failure);
		}
	}

	/**
	 * Implementa {@link CategoryRepository#save(Category)}, inserindo ou atualizando a entidade
	 * correspondente, resolvendo a referência para a categoria pai quando aplicável.
	 *
	 * @param category categoria a ser persistida
	 * @return a categoria persistida, com seu estado atualizado
	 * @throws RuntimeException traduzida por {@link CatalogConstraintTranslator} quando a
	 *                          persistência viola uma restrição de integridade (por exemplo,
	 *                          nome duplicado entre categorias irmãs)
	 */
	@Override @Transactional
	public Category save(Category category) {
		CategoryEntity parent = category.parentId() == null ? null : categories.getReferenceById(category.parentId());
		CategoryEntity entity = categories.findById(category.id()).map(existing -> { existing.apply(category, parent); return existing; })
				.orElseGet(() -> new CategoryEntity(category, parent));
		try { return CatalogPersistenceMapper.toDomain(categories.saveAndFlush(entity)); }
		catch (DataIntegrityViolationException failure) { throw CatalogConstraintTranslator.translate(failure); }
	}

	/**
	 * Implementa {@link CategoryRepository#saveAll(List)}, persistindo cada categoria
	 * individualmente através de {@link #save(Category)}.
	 *
	 * @param values categorias a serem persistidas
	 * @return lista das categorias persistidas, na mesma ordem informada
	 */
	@Override @Transactional
	public List<Category> saveAll(List<Category> values) {
		return values.stream().map(this::save).toList();
	}
}
