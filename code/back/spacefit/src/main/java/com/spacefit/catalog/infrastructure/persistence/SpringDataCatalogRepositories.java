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

interface SpringDataCategoryRepository extends JpaRepository<CategoryEntity, UUID> {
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

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from CategoryEntity c where c.id = :id")
	Optional<CategoryEntity> findByIdForUpdate(@Param("id") UUID id);

	@Query("select c from CategoryEntity c where (:parentId is null and c.parent is null) or c.parent.id = :parentId")
	List<CategoryEntity> findSiblings(@Param("parentId") UUID parentId);

	boolean existsByParentIdAndActiveTrue(UUID parentId);
	boolean existsByParentId(UUID parentId);
}

interface SpringDataProductRepository extends JpaRepository<ProductEntity, UUID>, JpaSpecificationExecutor<ProductEntity> {
	@Override
	@EntityGraph(attributePaths = {"category", "variants", "images", "tags"})
	Optional<ProductEntity> findById(UUID id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from ProductEntity p where p.id = :id")
	Optional<ProductEntity> findByIdForUpdate(@Param("id") UUID id);

	@EntityGraph(attributePaths = {"category", "variants", "images", "tags"})
	@Query("select distinct p from ProductEntity p join p.variants v where v.id = :variantId")
	Optional<ProductEntity> findByVariantId(@Param("variantId") UUID variantId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select distinct p from ProductEntity p join p.variants v where v.id = :variantId")
	Optional<ProductEntity> findByVariantIdForUpdate(@Param("variantId") UUID variantId);

	@EntityGraph(attributePaths = {"category", "variants", "images", "tags"})
	@Query("select distinct p from ProductEntity p join p.variants v where v.sku = :sku")
	Optional<ProductEntity> findBySku(@Param("sku") String sku);

	@EntityGraph(attributePaths = {"category", "variants", "images", "tags"})
	@Query("select distinct p from ProductEntity p join p.variants v where v.barcode = :barcode")
	Optional<ProductEntity> findByBarcode(@Param("barcode") String barcode);

	@EntityGraph(attributePaths = {"category", "variants", "images", "tags"})
	@Query("select distinct p from ProductEntity p join p.variants v where v.id in :variantIds")
	List<ProductEntity> findByVariantIds(@Param("variantIds") Collection<UUID> variantIds);

	boolean existsByCategoryIdAndActiveTrue(UUID categoryId);
	boolean existsByCategoryId(UUID categoryId);

	@Query("""
			select p.category.id as categoryId, count(p.id) as total,
			       sum(case when p.active = true then 1 else 0 end) as active
			from ProductEntity p
			where p.category.id in :categoryIds
			group by p.category.id
			""")
	List<CategoryProductCountProjection> countByCategoryIds(@Param("categoryIds") Collection<UUID> categoryIds);
	long countByActiveTrue();
	long countByFeaturedTrue();
	long countByCreatedAtGreaterThanEqual(Instant createdFrom);

	@Query("select count(v) from ProductVariantEntity v")
	long countVariants();

	@Query("select avg(p.price) from ProductEntity p")
	BigDecimal averagePrice();

	@Query("select count(v) > 0 from ProductVariantEntity v where v.sku = :sku and (:excludedId is null or v.id <> :excludedId)")
	boolean existsSku(@Param("sku") String sku, @Param("excludedId") UUID excludedId);

	@Query("select count(v) > 0 from ProductVariantEntity v where v.barcode = :barcode and (:excludedId is null or v.id <> :excludedId)")
	boolean existsBarcode(@Param("barcode") String barcode, @Param("excludedId") UUID excludedId);

	@Modifying(flushAutomatically = true)
	@Query("update ProductVariantEntity v set v.primary = false where v.id = :variantId")
	int clearPrimaryVariant(@Param("variantId") UUID variantId);
}

interface CategoryProductCountProjection {
	UUID getCategoryId();
	long getTotal();
	long getActive();
}

interface SpringDataStockRepository extends JpaRepository<StockEntity, UUID> {
	Optional<StockEntity> findByProductVariantId(UUID productVariantId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from StockEntity s where s.productVariantId = :variantId")
	Optional<StockEntity> findByVariantIdForUpdate(@Param("variantId") UUID variantId);

	List<StockEntity> findByProductVariantIdIn(Collection<UUID> variantIds);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from StockEntity s where s.productVariantId in :variantIds order by s.productVariantId")
	List<StockEntity> findByVariantIdsForUpdate(@Param("variantIds") Collection<UUID> variantIds);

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

interface StockSnapshotProjection {
	UUID getId();
	UUID getProductVariantId();
	long getQuantity();
	long getReservedQuantity();
	long getMinimumStock();
	Instant getUpdatedAt();
}

interface SpringDataStockMovementRepository extends JpaRepository<StockMovementEntity, UUID>, JpaSpecificationExecutor<StockMovementEntity> {
	List<StockMovementEntity> findByReferenceTypeAndReferenceIdOrderByProductVariantId(String referenceType, UUID referenceId);
}

interface SpringDataStockReservationRepository extends JpaRepository<StockReservationEntity, UUID> {
	@EntityGraph(attributePaths = "items")
	Optional<StockReservationEntity> findByReferenceTypeAndReferenceId(String referenceType, UUID referenceId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select r from StockReservationEntity r where r.id = :id")
	Optional<StockReservationEntity> findByIdForUpdate(@Param("id") UUID id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select r from StockReservationEntity r where r.referenceType = :type and r.referenceId = :id")
	Optional<StockReservationEntity> findByReferenceForUpdate(@Param("type") String type, @Param("id") UUID id);
}

interface SpringDataLabelRepository extends JpaRepository<LabelEntity, UUID> {
	Optional<LabelEntity> findByProductVariantId(UUID productVariantId);
	Optional<LabelEntity> findByCode(String code);
	Optional<LabelEntity> findByBarcode(String barcode);
}
