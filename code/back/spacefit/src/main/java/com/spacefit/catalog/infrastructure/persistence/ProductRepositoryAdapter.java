package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.PageResult;
import com.spacefit.catalog.application.model.ProductSearchCriteria;
import com.spacefit.catalog.application.model.CatalogSummaryView;
import com.spacefit.catalog.application.model.CategoryProductCount;
import com.spacefit.catalog.application.model.CatalogColorCount;
import com.spacefit.catalog.application.model.SortDirection;
import com.spacefit.catalog.application.port.ProductRepository;
import com.spacefit.catalog.domain.product.Product;
import jakarta.persistence.criteria.JoinType;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;

/**
 * Adapter (Hexagonal Architecture) que implementa o port {@link ProductRepository} da camada de
 * application usando Spring Data JPA/JPQL e {@link Specification} (Criteria API) para consultas
 * dinâmicas, isolando a camada de aplicação dos detalhes de persistência e traduzindo violações
 * de integridade em exceções de domínio via {@link CatalogConstraintTranslator}.
 */
@Repository
class ProductRepositoryAdapter implements ProductRepository {
	private final SpringDataProductRepository products;
	private final SpringDataCategoryRepository categories;
	/**
	 * @param products repositório Spring Data de produtos
	 * @param categories repositório Spring Data de categorias
	 */
	ProductRepositoryAdapter(SpringDataProductRepository products, SpringDataCategoryRepository categories) { this.products = products; this.categories = categories; }

	/**
	 * Implementa {@link ProductRepository#findById(UUID)} buscando o produto sem bloqueio.
	 *
	 * @param id identificador do produto
	 * @return o produto encontrado, ou vazio se não existir
	 */
	@Override @Transactional(readOnly = true)
	public Optional<Product> findById(UUID id) { return products.findById(id).map(CatalogPersistenceMapper::toDomain); }
	/**
	 * Implementa {@link ProductRepository#findByIdForUpdate(UUID)} buscando o produto com
	 * bloqueio pessimista para atualização.
	 *
	 * @param id identificador do produto
	 * @return o produto encontrado, ou vazio se não existir
	 */
	@Override @Transactional
	public Optional<Product> findByIdForUpdate(UUID id) { return products.findByIdForUpdate(id).map(CatalogPersistenceMapper::toDomain); }
	/**
	 * Implementa {@link ProductRepository#findByVariantId(UUID)}, localizando o produto dono da
	 * variante informada.
	 *
	 * @param variantId identificador da variante de produto
	 * @return o produto encontrado, ou vazio se a variante não existir
	 */
	@Override @Transactional(readOnly = true)
	public Optional<Product> findByVariantId(UUID variantId) { return products.findByVariantId(variantId).map(CatalogPersistenceMapper::toDomain); }
	/**
	 * Implementa {@link ProductRepository#findByVariantIdForUpdate(UUID)}, localizando com
	 * bloqueio pessimista o produto dono da variante informada.
	 *
	 * @param variantId identificador da variante de produto
	 * @return o produto encontrado, ou vazio se a variante não existir
	 */
	@Override @Transactional
	public Optional<Product> findByVariantIdForUpdate(UUID variantId) { return products.findByVariantIdForUpdate(variantId).map(CatalogPersistenceMapper::toDomain); }
	/**
	 * Implementa {@link ProductRepository#findBySku(String)}.
	 *
	 * @param sku SKU da variante a buscar
	 * @return o produto dono da variante com o SKU informado, ou vazio se não existir
	 */
	@Override @Transactional(readOnly = true)
	public Optional<Product> findBySku(String sku) { return products.findBySku(sku).map(CatalogPersistenceMapper::toDomain); }
	/**
	 * Implementa {@link ProductRepository#findByBarcode(String)}.
	 *
	 * @param barcode código de barras da variante a buscar
	 * @return o produto dono da variante com o código de barras informado, ou vazio se não existir
	 */
	@Override @Transactional(readOnly = true)
	public Optional<Product> findByBarcode(String barcode) { return products.findByBarcode(barcode).map(CatalogPersistenceMapper::toDomain); }
	/**
	 * Implementa {@link ProductRepository#findByVariantIds(Collection)}.
	 *
	 * @param ids identificadores de variantes a buscar; se vazio ou {@code null}, retorna lista
	 *            vazia sem consultar o banco
	 * @return lista (sem duplicatas) dos produtos donos das variantes informadas
	 */
	@Override @Transactional(readOnly = true)
	public List<Product> findByVariantIds(Collection<UUID> ids) { return ids == null || ids.isEmpty() ? List.of() : products.findByVariantIds(ids).stream().map(CatalogPersistenceMapper::toDomain).toList(); }
	/**
	 * Implementa {@link ProductRepository#existsActiveByCategoryId(UUID)}.
	 *
	 * @param categoryId identificador da categoria
	 * @return {@code true} se existir ao menos um produto ativo na categoria informada
	 */
	@Override @Transactional(readOnly = true)
	public boolean existsActiveByCategoryId(UUID categoryId) { return products.existsByCategoryIdAndActiveTrue(categoryId); }
	/**
	 * Implementa {@link ProductRepository#existsByCategoryId(UUID)}.
	 *
	 * @param categoryId identificador da categoria
	 * @return {@code true} se existir ao menos um produto (ativo ou não) na categoria informada
	 */
	@Override @Transactional(readOnly = true)
	public boolean existsByCategoryId(UUID categoryId) { return products.existsByCategoryId(categoryId); }
	/**
	 * Implementa {@link ProductRepository#countByCategoryIds(Collection)}, agregando a
	 * quantidade total e ativa de produtos por categoria.
	 *
	 * @param categoryIds identificadores de categorias; se vazio ou {@code null}, retorna mapa
	 *                    vazio sem consultar o banco
	 * @return mapa de identificador de categoria para a contagem correspondente de produtos
	 */
	@Override @Transactional(readOnly = true)
	public Map<UUID, CategoryProductCount> countByCategoryIds(Collection<UUID> categoryIds) {
		if (categoryIds == null || categoryIds.isEmpty()) return Map.of();
		return products.countByCategoryIds(categoryIds).stream().collect(Collectors.toUnmodifiableMap(
				CategoryProductCountProjection::getCategoryId,
				row -> new CategoryProductCount(row.getTotal(), row.getActive())));
	}

	@Override @Transactional(readOnly = true)
	public List<CatalogColorCount> countActiveColorsByCategoryIds(Collection<UUID> categoryIds) {
		if (categoryIds == null || categoryIds.isEmpty()) return List.of();
		return products.countActiveColorsByCategoryIds(categoryIds).stream()
				.map(row -> new CatalogColorCount(row.getValue(), row.getProductCount()))
				.toList();
	}
	/**
	 * Implementa {@link ProductRepository#existsSku(String, UUID)}, verificando a existência de
	 * uma variante com o SKU informado, ignorando a variante excluída (usada em cenários de
	 * atualização).
	 *
	 * @param sku               SKU a verificar
	 * @param excludedVariantId identificador da variante a ignorar na verificação, ou
	 *                          {@code null} para não excluir nenhuma
	 * @return {@code true} se já existir outra variante com o SKU informado
	 */
	@Override @Transactional(readOnly = true)
	public boolean existsSku(String sku, UUID excludedVariantId) { return products.existsSku(sku, excludedVariantId); }
	/**
	 * Implementa {@link ProductRepository#existsBarcode(String, UUID)}, verificando a
	 * existência de uma variante com o código de barras informado, ignorando a variante
	 * excluída (usada em cenários de atualização).
	 *
	 * @param barcode           código de barras a verificar
	 * @param excludedVariantId identificador da variante a ignorar na verificação, ou
	 *                          {@code null} para não excluir nenhuma
	 * @return {@code true} se já existir outra variante com o código de barras informado
	 */
	@Override @Transactional(readOnly = true)
	public boolean existsBarcode(String barcode, UUID excludedVariantId) { return products.existsBarcode(barcode, excludedVariantId); }

	/**
	 * Implementa {@link ProductRepository#save(Product)}, inserindo ou atualizando a entidade
	 * correspondente, resolvendo a referência para a categoria e verificando previamente o
	 * bloqueio otimista de versão.
	 *
	 * @param product produto a ser persistido
	 * @return o produto persistido, com seu estado atualizado
	 * @throws org.springframework.dao.OptimisticLockingFailureException se o produto tiver sido
	 *         modificado concorrentemente (versão divergente da versão persistida)
	 * @throws RuntimeException traduzida por {@link CatalogConstraintTranslator} quando a
	 *                          persistência viola uma restrição de integridade (por exemplo,
	 *                          SKU ou código de barras duplicado)
	 */
	@Override @Transactional
	public Product save(Product product) {
		CategoryEntity category = categories.getReferenceById(product.categoryId());
		ProductEntity entity = products.findById(product.id()).map(existing -> {
			if (existing.version() != product.version()) throw new OptimisticLockingFailureException("Product was concurrently modified: " + product.id());
			existing.apply(product, category); return existing;
		}).orElseGet(() -> new ProductEntity(product, category));
		try { return CatalogPersistenceMapper.toDomain(products.saveAndFlush(entity)); }
		catch (DataIntegrityViolationException failure) { throw CatalogConstraintTranslator.translate(failure); }
	}

	/**
	 * Implementa {@link ProductRepository#clearPrimaryVariant(UUID)}, desmarcando a flag de
	 * variante primária via atualização em massa (JPQL {@code UPDATE}).
	 *
	 * @param variantId identificador da variante a ser desmarcada como primária
	 */
	@Override @Transactional
	public void clearPrimaryVariant(UUID variantId) {
		products.clearPrimaryVariant(variantId);
	}

	/**
	 * Implementa {@link ProductRepository#delete(Product)}, removendo o produto e sincronizando
	 * imediatamente a exclusão com o banco.
	 *
	 * @param product produto a ser removido
	 * @throws RuntimeException traduzida por {@link CatalogConstraintTranslator} quando a
	 *                          exclusão viola uma restrição de integridade
	 */
	@Override @Transactional
	public void delete(Product product) {
		try {
			products.deleteById(product.id());
			products.flush();
		} catch (DataIntegrityViolationException failure) {
			throw CatalogConstraintTranslator.translate(failure);
		}
	}

	/**
	 * Implementa {@link ProductRepository#summary(Instant)}, agregando contagens totais, ativas
	 * e em destaque, total de variantes, preço médio e quantidade de produtos criados a partir
	 * do instante informado.
	 *
	 * @param createdFrom instante inicial (inclusivo) considerado para a contagem de produtos
	 *                    recentes
	 * @return resumo agregado do catálogo de produtos
	 */
	@Override @Transactional(readOnly = true)
	public CatalogSummaryView summary(Instant createdFrom) {
		return new CatalogSummaryView(products.count(), products.countByActiveTrue(),
				products.countByFeaturedTrue(), products.countVariants(), products.averagePrice(),
				products.countByCreatedAtGreaterThanEqual(createdFrom));
	}

	/**
	 * Implementa {@link ProductRepository#search(ProductSearchCriteria, PageRequest)}, montando
	 * dinamicamente uma {@link Specification} com os filtros informados (busca textual em nome,
	 * marca, SKU e tags; categoria, incluindo sua árvore de subcategorias; status ativo; e
	 * destaque) e aplicando a paginação e ordenação solicitadas.
	 *
	 * @param criteria critérios de busca e ordenação; pode ser {@code null}, resultando em
	 *                 busca sem filtros ordenada por data de criação decrescente
	 * @param request  paginação solicitada (página e tamanho)
	 * @return página de produtos que atendem aos critérios informados
	 */
	@Override @Transactional(readOnly = true)
	public PageResult<Product> search(ProductSearchCriteria criteria, PageRequest request) {
		Specification<ProductEntity> specification = Specification.unrestricted();
		if (criteria != null && criteria.query() != null && !criteria.query().isBlank()) {
			String value = "%" + criteria.query().strip().toLowerCase(Locale.ROOT) + "%";
				specification = specification.and((root, query, builder) -> {
				query.distinct(true);
				var variants = root.join("variants", JoinType.LEFT);
				jakarta.persistence.criteria.SetJoin<ProductEntity, String> tags =
						root.joinSet("tags", JoinType.LEFT);
				return builder.or(builder.like(builder.lower(root.get("name")), value),
						builder.like(builder.lower(root.get("brand")), value),
						builder.like(builder.lower(variants.get("sku")), value),
						builder.like(builder.lower(tags), value));
			});
		}
		if (criteria != null && criteria.categoryId() != null) {
			List<UUID> categoryIds = categories.findHierarchyIds(criteria.categoryId());
			specification = specification.and((root, query, builder) ->
					root.get("category").get("id").in(categoryIds));
		}
		if (criteria != null && criteria.active() != null) specification = specification.and((root, query, builder) -> builder.equal(root.get("active"), criteria.active()));
		if (criteria != null && criteria.featured() != null) specification = specification.and((root, query, builder) -> builder.equal(root.get("featured"), criteria.featured()));
		Sort.Direction direction = criteria != null && criteria.sortDirection() == SortDirection.ASC
				? Sort.Direction.ASC : Sort.Direction.DESC;
		String property = criteria == null ? "createdAt" : criteria.sortBy().property();
		var pageable = org.springframework.data.domain.PageRequest.of(request.page(), request.size(),
				Sort.by(direction, property).and(Sort.by(direction, "id")));
		Page<ProductEntity> result = products.findAll(specification, pageable);
		return new PageResult<>(result.getContent().stream().map(CatalogPersistenceMapper::toDomain).toList(), result.getNumber(), result.getSize(), result.getTotalElements());
	}
}
