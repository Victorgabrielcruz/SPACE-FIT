package com.spacefit.catalog.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.math.BigDecimal;

/**
 * Repositório Spring Data JPA para {@link CategoryEntity}, com consultas customizadas para
 * hierarquia de categorias, busca de irmãs e bloqueio pessimista para atualização.
 */
interface SpringDataCategoryRepository extends JpaRepository<CategoryEntity, UUID> {
	/**
	 * Retorna, via CTE recursiva nativa, os identificadores da categoria informada e de toda a
	 * sua subárvore (descendentes diretos e indiretos).
	 *
	 * @param categoryId identificador da categoria raiz da busca
	 * @return lista de identificadores da categoria e de todas as suas descendentes
	 */
	@Query(value = """
			with recursive category_tree(id) as (
				select id from catalog.category where id = :categoryId
				union
				select child.id
				from catalog.category child
				join category_tree parent on child.parent_id = parent.id
			)
			select id from category_tree
			""", nativeQuery = true)
	List<UUID> findHierarchyIds(@Param("categoryId") UUID categoryId);

	/**
	 * Busca a categoria pelo identificador aplicando bloqueio pessimista de escrita.
	 *
	 * @param id identificador da categoria
	 * @return a categoria encontrada, ou vazio se não existir
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from CategoryEntity c where c.id = :id")
	Optional<CategoryEntity> findByIdForUpdate(@Param("id") UUID id);

	/**
	 * Busca as categorias irmãs (mesmo pai) da categoria pai informada, ou as categorias raiz
	 * quando {@code parentId} é {@code null}.
	 *
	 * @param parentId identificador da categoria pai, ou {@code null} para categorias raiz
	 * @return lista de categorias irmãs
	 */
	@Query("select c from CategoryEntity c where (:parentId is null and c.parent is null) or c.parent.id = :parentId")
	List<CategoryEntity> findSiblings(@Param("parentId") UUID parentId);

	/**
	 * @param parentId identificador da categoria pai
	 * @return se existe filha ativa
	 */
	boolean existsByParentIdAndActiveTrue(UUID parentId);
	/**
	 * @param parentId identificador da categoria pai
	 * @return se existe alguma filha
	 */
	boolean existsByParentId(UUID parentId);
}

/**
 * Repositório Spring Data JPA para {@link ProductEntity}, combinando derivação de consultas,
 * JPQL customizado, {@link EntityGraph} para carregamento antecipado de associações e suporte a
 * {@link JpaSpecificationExecutor} para buscas dinâmicas.
 */
interface SpringDataProductRepository extends JpaRepository<ProductEntity, UUID>, JpaSpecificationExecutor<ProductEntity> {
	/**
	 * Sobrescreve a busca padrão por identificador para carregar antecipadamente categoria,
	 * variantes, imagens e tags do produto.
	 *
	 * @param id identificador do produto
	 * @return o produto encontrado, ou vazio se não existir
	 */
	@Override
	@EntityGraph(attributePaths = {"category", "variants", "images", "tags"})
	Optional<ProductEntity> findById(UUID id);

	/**
	 * Busca o produto pelo identificador aplicando bloqueio pessimista de escrita.
	 *
	 * @param id identificador do produto
	 * @return o produto encontrado, ou vazio se não existir
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from ProductEntity p where p.id = :id")
	Optional<ProductEntity> findByIdForUpdate(@Param("id") UUID id);

	/**
	 * Localiza o produto dono da variante informada, carregando antecipadamente suas
	 * associações.
	 *
	 * @param variantId identificador da variante de produto
	 * @return o produto encontrado, ou vazio se a variante não existir
	 */
	@EntityGraph(attributePaths = {"category", "variants", "images", "tags"})
	@Query("select distinct p from ProductEntity p join p.variants v where v.id = :variantId")
	Optional<ProductEntity> findByVariantId(@Param("variantId") UUID variantId);

	/**
	 * Localiza, com bloqueio pessimista de escrita, o produto dono da variante informada.
	 *
	 * @param variantId identificador da variante de produto
	 * @return o produto encontrado, ou vazio se a variante não existir
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select distinct p from ProductEntity p join p.variants v where v.id = :variantId")
	Optional<ProductEntity> findByVariantIdForUpdate(@Param("variantId") UUID variantId);

	/**
	 * Localiza o produto dono da variante com o SKU informado, carregando antecipadamente suas
	 * associações.
	 *
	 * @param sku SKU da variante
	 * @return o produto encontrado, ou vazio se não existir variante com o SKU informado
	 */
	@EntityGraph(attributePaths = {"category", "variants", "images", "tags"})
	@Query("select distinct p from ProductEntity p join p.variants v where v.sku = :sku")
	Optional<ProductEntity> findBySku(@Param("sku") String sku);

	/**
	 * Localiza o produto dono da variante com o código de barras informado, carregando
	 * antecipadamente suas associações.
	 *
	 * @param barcode código de barras da variante
	 * @return o produto encontrado, ou vazio se não existir variante com o código informado
	 */
	@EntityGraph(attributePaths = {"category", "variants", "images", "tags"})
	@Query("select distinct p from ProductEntity p join p.variants v where v.barcode = :barcode")
	Optional<ProductEntity> findByBarcode(@Param("barcode") String barcode);

	/**
	 * Localiza os produtos donos das variantes informadas, carregando antecipadamente suas
	 * associações.
	 *
	 * @param variantIds identificadores das variantes de produto
	 * @return lista (sem duplicatas) dos produtos donos das variantes informadas
	 */
	@EntityGraph(attributePaths = {"category", "variants", "images", "tags"})
	@Query("select distinct p from ProductEntity p join p.variants v where v.id in :variantIds")
	List<ProductEntity> findByVariantIds(@Param("variantIds") Collection<UUID> variantIds);

	/**
	 * @param categoryId identificador da categoria
	 * @return se existe produto ativo associado
	 */
	boolean existsByCategoryIdAndActiveTrue(UUID categoryId);
	/**
	 * @param categoryId identificador da categoria
	 * @return se existe qualquer produto associado
	 */
	boolean existsByCategoryId(UUID categoryId);

	/**
	 * Agrega, para cada categoria informada, o total de produtos e a quantidade de produtos
	 * ativos.
	 *
	 * @param categoryIds identificadores das categorias a agregar
	 * @return lista de projeções com a contagem total e ativa por categoria
	 */
	@Query("""
			select p.category.id as categoryId, count(p.id) as total,
			       sum(case when p.active = true then 1 else 0 end) as active
			from ProductEntity p
			where p.category.id in :categoryIds
			group by p.category.id
			""")
	List<CategoryProductCountProjection> countByCategoryIds(@Param("categoryIds") Collection<UUID> categoryIds);

	/**
	 * Agrega as cores das variantes ativas pertencentes a produtos ativos nas categorias
	 * públicas informadas.
	 *
	 * @param categoryIds categorias consideradas na vitrine
	 * @return cores e quantidade de produtos distintos que oferecem cada uma
	 */
	@Query("""
			select v.color as value, count(distinct p.id) as productCount
			from ProductEntity p join p.variants v
			where p.active = true and v.active = true
			  and p.category.id in :categoryIds
			group by v.color
			order by v.color
			""")
	List<CatalogColorCountProjection> countActiveColorsByCategoryIds(
			@Param("categoryIds") Collection<UUID> categoryIds);
	/** @return quantidade de produtos ativos */
	long countByActiveTrue();
	/** @return quantidade de produtos destacados */
	long countByFeaturedTrue();
	/**
	 * @param createdFrom limite inicial inclusivo
	 * @return quantidade criada desde o limite
	 */
	long countByCreatedAtGreaterThanEqual(Instant createdFrom);

	/**
	 * Conta o total de variantes de produto cadastradas.
	 *
	 * @return quantidade total de variantes de produto
	 */
	@Query("select count(v) from ProductVariantEntity v")
	long countVariants();

	/**
	 * Calcula o preço médio dentre todos os produtos cadastrados.
	 *
	 * @return preço médio dos produtos, ou {@code null} se não houver produtos
	 */
	@Query("select avg(p.price) from ProductEntity p")
	BigDecimal averagePrice();

	/**
	 * Verifica se existe alguma variante com o SKU informado, ignorando a variante excluída.
	 *
	 * @param sku        SKU a verificar
	 * @param excludedId identificador da variante a ignorar, ou {@code null} para não excluir
	 *                   nenhuma
	 * @return {@code true} se existir outra variante com o SKU informado
	 */
	@Query("select count(v) > 0 from ProductVariantEntity v where v.sku = :sku and (:excludedId is null or v.id <> :excludedId)")
	boolean existsSku(@Param("sku") String sku, @Param("excludedId") UUID excludedId);

	/**
	 * Verifica se existe alguma variante com o código de barras informado, ignorando a variante
	 * excluída.
	 *
	 * @param barcode    código de barras a verificar
	 * @param excludedId identificador da variante a ignorar, ou {@code null} para não excluir
	 *                   nenhuma
	 * @return {@code true} se existir outra variante com o código de barras informado
	 */
	@Query("select count(v) > 0 from ProductVariantEntity v where v.barcode = :barcode and (:excludedId is null or v.id <> :excludedId)")
	boolean existsBarcode(@Param("barcode") String barcode, @Param("excludedId") UUID excludedId);

	/**
	 * Atualiza em massa (JPQL {@code UPDATE}) a flag de variante primária, desmarcando-a para a
	 * variante informada, com flush automático.
	 *
	 * @param variantId identificador da variante a desmarcar como primária
	 * @return quantidade de linhas afetadas pela atualização
	 */
	@Modifying(flushAutomatically = true)
	@Query("update ProductVariantEntity v set v.primary = false where v.id = :variantId")
	int clearPrimaryVariant(@Param("variantId") UUID variantId);
}

/** Projeção com a contagem total e ativa de produtos de uma categoria. */
interface CategoryProductCountProjection {
	/** @return identificador da categoria */
	UUID getCategoryId();
	/** @return quantidade total de produtos */
	long getTotal();
	/** @return quantidade de produtos ativos */
	long getActive();
}

/** Projeção com uma cor disponível na vitrine e sua contagem de produtos. */
interface CatalogColorCountProjection {
	/** @return nome da cor cadastrada */
	String getValue();
	/** @return quantidade de produtos distintos disponíveis nessa cor */
	long getProductCount();
}

/**
 * Repositório Spring Data JPA para {@link StockEntity}, com consultas para carregamento em lote
 * por variante e bloqueio pessimista para atualização de estoque.
 */
interface SpringDataStockRepository extends JpaRepository<StockEntity, UUID> {
	/**
	 * @param productVariantId identificador da variante
	 * @return estoque encontrado, ou vazio
	 */
	Optional<StockEntity> findByProductVariantId(UUID productVariantId);

	/**
	 * Busca o estoque da variante informada aplicando bloqueio pessimista de escrita.
	 *
	 * @param variantId identificador da variante de produto
	 * @return o estoque encontrado, ou vazio se não existir
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from StockEntity s where s.productVariantId = :variantId")
	Optional<StockEntity> findByVariantIdForUpdate(@Param("variantId") UUID variantId);

	/**
	 * @param variantIds identificadores das variantes
	 * @return estoques correspondentes
	 */
	List<StockEntity> findByProductVariantIdIn(Collection<UUID> variantIds);

	/**
	 * Busca, com bloqueio pessimista de escrita, os estoques das variantes informadas,
	 * ordenados por identificador de variante para reduzir o risco de deadlocks.
	 *
	 * @param variantIds identificadores das variantes de produto
	 * @return lista de estoques encontrados, ordenada por identificador de variante
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from StockEntity s where s.productVariantId in :variantIds order by s.productVariantId")
	List<StockEntity> findByVariantIdsForUpdate(@Param("variantIds") Collection<UUID> variantIds);

	/**
	 * Retorna os estoques cuja quantidade disponível (quantidade menos quantidade reservada)
	 * está no limite ou abaixo do estoque mínimo configurado.
	 *
	 * @return lista de projeções de estoque com nível baixo, ordenada por identificador de
	 *         variante
	 */
	@Query("""
			select s.id as id, s.productVariantId as productVariantId, s.quantity as quantity,
			       s.reservedQuantity as reservedQuantity, s.minimumStock as minimumStock,
			       s.updatedAt as updatedAt
			from StockEntity s
			where (s.quantity - s.reservedQuantity) <= s.minimumStock
			order by s.productVariantId
			""")
	List<StockSnapshotProjection> findLowStock();
}

/** Projeção de leitura com o instantâneo de quantidades de um registro de estoque. */
interface StockSnapshotProjection {
	/** @return identificador do registro de estoque */
	UUID getId();
	/** @return identificador da variante */
	UUID getProductVariantId();
	/** @return quantidade física */
	long getQuantity();
	/** @return quantidade reservada */
	long getReservedQuantity();
	/** @return limite mínimo configurado */
	long getMinimumStock();
	/** @return instante da última atualização */
	Instant getUpdatedAt();
}

/**
 * Repositório Spring Data JPA para {@link StockMovementEntity}, com suporte a
 * {@link JpaSpecificationExecutor} para buscas dinâmicas do histórico de movimentações.
 */
interface SpringDataStockMovementRepository extends JpaRepository<StockMovementEntity, UUID>, JpaSpecificationExecutor<StockMovementEntity> {
	/**
	 * @param referenceType tipo da referência externa
	 * @param referenceId identificador da referência externa
	 * @return movimentações relacionadas, ordenadas por variante
	 */
	List<StockMovementEntity> findByReferenceTypeAndReferenceIdOrderByProductVariantId(String referenceType, UUID referenceId);
}

/**
 * Repositório Spring Data JPA para {@link StockReservationEntity}, com bloqueio pessimista para
 * consumo/liberação de reservas e carregamento antecipado dos itens reservados.
 */
interface SpringDataStockReservationRepository extends JpaRepository<StockReservationEntity, UUID> {
	/**
	 * @param referenceType tipo da referência externa
	 * @param referenceId identificador da referência externa
	 * @return reserva e itens encontrados, ou vazio
	 */
	@EntityGraph(attributePaths = "items")
	Optional<StockReservationEntity> findByReferenceTypeAndReferenceId(String referenceType, UUID referenceId);

	/**
	 * Busca a reserva pelo identificador aplicando bloqueio pessimista de escrita.
	 *
	 * @param id identificador da reserva de estoque
	 * @return a reserva encontrada, ou vazio se não existir
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select r from StockReservationEntity r where r.id = :id")
	Optional<StockReservationEntity> findByIdForUpdate(@Param("id") UUID id);

	/**
	 * Busca, com bloqueio pessimista de escrita, a reserva associada à referência externa
	 * informada.
	 *
	 * @param type tipo da referência externa (por exemplo, tipo de pedido)
	 * @param id   identificador da referência externa
	 * @return a reserva encontrada, ou vazio se não existir
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select r from StockReservationEntity r where r.referenceType = :type and r.referenceId = :id")
	Optional<StockReservationEntity> findByReferenceForUpdate(@Param("type") String type, @Param("id") UUID id);
}

/**
 * Repositório Spring Data JPA para {@link LabelEntity}, com consultas de derivação para busca
 * por variante, código e código de barras.
 */
interface SpringDataLabelRepository extends JpaRepository<LabelEntity, UUID> {
	/**
	 * @param productVariantId identificador da variante
	 * @return etiqueta encontrada, ou vazio
	 */
	Optional<LabelEntity> findByProductVariantId(UUID productVariantId);
	/**
	 * @param code código legível
	 * @return etiqueta encontrada, ou vazio
	 */
	Optional<LabelEntity> findByCode(String code);
	/**
	 * @param barcode código de barras
	 * @return etiqueta encontrada, ou vazio
	 */
	Optional<LabelEntity> findByBarcode(String barcode);
}
