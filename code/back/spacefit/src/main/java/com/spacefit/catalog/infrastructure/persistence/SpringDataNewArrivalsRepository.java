package com.spacefit.catalog.infrastructure.persistence;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

interface SpringDataNewArrivalsRepository extends Repository<ProductEntity, UUID> {

	@Query(value = NewArrivalsSql.QUERY, nativeQuery = true)
	List<NewArrivalRowProjection> findSellableProducts(
			@Param("createdFrom") Instant createdFrom,
			@Param("referenceTime") Instant referenceTime,
			@Param("limit") int limit);

	@Query(value = NewArrivalsSql.BY_IDS_QUERY, nativeQuery = true)
	List<NewArrivalRowProjection> findSellableProductsByIds(
			@Param("productIds") Collection<UUID> productIds,
			@Param("referenceTime") Instant referenceTime);

	@Query(value = NewArrivalsSql.CATEGORIES_BY_IDS_QUERY, nativeQuery = true)
	List<StorefrontCategoryRowProjection> findPublicCategoriesByIds(
			@Param("categoryIds") Collection<UUID> categoryIds);

	@Query(value = NewArrivalsSql.CATEGORIES_QUERY, nativeQuery = true)
	List<StorefrontCategoryRowProjection> findPublicCategories();
}

interface StorefrontCategoryRowProjection {
	UUID getCategoryId();
	String getCategoryName();
	String getPublicPath();
	String getImageUrl();
	String getImageAlt();
	UUID getParentId();
	Integer getCategoryPosition();
}

interface NewArrivalRowProjection {
	UUID getProductId();
	UUID getCategoryId();
	String getProductName();
	String getProductDescription();
	String getProductBrand();
	BigDecimal getProductPrice();
	BigDecimal getPromotionalPrice();
	boolean getProductFeatured();
	String getProductTag();
	UUID getVariantId();
	String getVariantSku();
	String getVariantColor();
	String getVariantSize();
	String getVariantBarcode();
	BigDecimal getVariantPrice();
	UUID getImageId();
	String getImageUrl();
	Integer getImagePosition();
	Boolean getImagePrimary();
}

final class NewArrivalsSql {
	private NewArrivalsSql() {}

	static final String QUERY = """
			with recursive category_ancestry as (
				select c.id as origin_id, c.id, c.parent_id, c.active
				from catalog.category c
				union all
				select child.origin_id, parent.id, parent.parent_id, parent.active
				from category_ancestry child
				join catalog.category parent on parent.id = child.parent_id
			), public_categories as (
				select origin_id as id
				from category_ancestry
				group by origin_id
				having bool_and(active)
			), selected_products as (
				select p.id
				from catalog.product p
				join public_categories category on category.id = p.category_id
				where p.active = true
				  and p.created_at <= cast(:referenceTime as timestamptz)
				  and (cast(:createdFrom as timestamptz) is null
				       or p.created_at >= cast(:createdFrom as timestamptz))
				  and exists (
					select 1
					from catalog.product_variant sellable_variant
					join catalog.stock sellable_stock
					  on sellable_stock.product_variant_id = sellable_variant.id
					where sellable_variant.product_id = p.id
					  and sellable_variant.active = true
					  and sellable_stock.quantity - sellable_stock.reserved_quantity > 0
				  )
				order by p.created_at desc, p.id asc
				limit :limit
			)
			select p.id as "productId",
			       p.category_id as "categoryId",
			       p.name as "productName",
			       p.description as "productDescription",
			       p.brand as "productBrand",
			       p.price as "productPrice",
			       p.promotional_price as "promotionalPrice",
			       p.featured as "productFeatured",
			       tag.tag as "productTag",
			       variant.id as "variantId",
			       variant.sku as "variantSku",
			       variant.color as "variantColor",
			       variant.size as "variantSize",
			       variant.barcode as "variantBarcode",
			       coalesce(variant.price, p.promotional_price, p.price) as "variantPrice",
			       image.id as "imageId",
			       image.url as "imageUrl",
			       image.position as "imagePosition",
			       image.is_primary as "imagePrimary"
			from selected_products selected
			join catalog.product p on p.id = selected.id
			join catalog.product_variant variant
			  on variant.product_id = p.id and variant.active = true
			left join catalog.product_image image on image.product_id = p.id
			left join catalog.product_tag tag on tag.product_id = p.id
			order by p.created_at desc, p.id asc, variant.id asc,
			         image.position asc nulls last, image.id asc, tag.tag asc
			""";

	static final String BY_IDS_QUERY = """
			with recursive category_ancestry as (
				select c.id as origin_id, c.id, c.parent_id, c.active
				from catalog.category c
					union all
				select child.origin_id, parent.id, parent.parent_id, parent.active
				from category_ancestry child
				join catalog.category parent on parent.id = child.parent_id
			), public_categories as (
				select origin_id as id
				from category_ancestry
				group by origin_id
				having bool_and(active)
			), selected_products as (
				select p.id
				from catalog.product p
				join public_categories category on category.id = p.category_id
				where p.id in (:productIds)
				  and p.active = true
				  and p.created_at <= cast(:referenceTime as timestamptz)
				  and exists (
					select 1
					from catalog.product_variant sellable_variant
					join catalog.stock sellable_stock
					  on sellable_stock.product_variant_id = sellable_variant.id
					where sellable_variant.product_id = p.id
					  and sellable_variant.active = true
					  and sellable_stock.quantity - sellable_stock.reserved_quantity > 0
				  )
			)
			select p.id as "productId",
			       p.category_id as "categoryId",
			       p.name as "productName",
			       p.description as "productDescription",
			       p.brand as "productBrand",
			       p.price as "productPrice",
			       p.promotional_price as "promotionalPrice",
			       p.featured as "productFeatured",
			       tag.tag as "productTag",
			       variant.id as "variantId",
			       variant.sku as "variantSku",
			       variant.color as "variantColor",
			       variant.size as "variantSize",
			       variant.barcode as "variantBarcode",
			       coalesce(variant.price, p.promotional_price, p.price) as "variantPrice",
			       image.id as "imageId",
			       image.url as "imageUrl",
			       image.position as "imagePosition",
			       image.is_primary as "imagePrimary"
			from selected_products selected
			join catalog.product p on p.id = selected.id
			join catalog.product_variant variant
			  on variant.product_id = p.id and variant.active = true
			left join catalog.product_image image on image.product_id = p.id
			left join catalog.product_tag tag on tag.product_id = p.id
			order by p.id asc, variant.id asc, image.position asc nulls last, image.id asc, tag.tag asc
			""";

	static final String CATEGORIES_BY_IDS_QUERY = """
			with recursive category_ancestry as (
				select c.id as origin_id, c.id, c.parent_id, c.active
				from catalog.category c
				where c.id in (:categoryIds)
					union all
				select child.origin_id, parent.id, parent.parent_id, parent.active
				from category_ancestry child
				join catalog.category parent on parent.id = child.parent_id
			), public_categories as (
				select origin_id as id
				from category_ancestry
				group by origin_id
				having bool_and(active)
			)
			select category.id as "categoryId",
			       category.name as "categoryName",
			       '/categories/' || category.id as "publicPath",
			       category.image_url as "imageUrl",
			       category.image_alt as "imageAlt",
			       category.parent_id as "parentId",
			       category.position as "categoryPosition"
			from catalog.category category
			join public_categories visible on visible.id = category.id
			order by case when category.parent_id is null then 0 else 1 end,
			         category.position asc, category.name asc, category.id asc
			""";

	static final String CATEGORIES_QUERY = """
			with recursive category_ancestry as (
				select c.id as origin_id, c.id, c.parent_id, c.active
				from catalog.category c
					union all
				select child.origin_id, parent.id, parent.parent_id, parent.active
				from category_ancestry child
				join catalog.category parent on parent.id = child.parent_id
			), public_categories as (
				select origin_id as id
				from category_ancestry
				group by origin_id
				having bool_and(active)
			)
			select category.id as "categoryId",
			       category.name as "categoryName",
			       '/categories/' || category.id as "publicPath",
			       category.image_url as "imageUrl",
			       category.image_alt as "imageAlt",
			       category.parent_id as "parentId",
			       category.position as "categoryPosition"
			from catalog.category category
			join public_categories visible on visible.id = category.id
			order by case when category.parent_id is null then 0 else 1 end,
			         category.position asc, category.name asc, category.id asc
			""";
}
