package com.spacefit.catalog.infrastructure.persistence;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Repositório Spring Data JPA para {@link ProductEntity} usado especificamente pela vitrine de
 * novidades (new arrivals), expondo apenas consultas SQL nativas somente leitura definidas em
 * {@link NewArrivalsSql}. Estende {@link Repository} (não {@code CrudRepository}) porque não
 * expõe operações genéricas de escrita, apenas as consultas customizadas abaixo.
 */
interface SpringDataNewArrivalsRepository extends Repository<ProductEntity, UUID> {

	/**
	 * Busca produtos vendáveis publicados dentro da janela de datas informada.
	 *
	 * @param createdFrom   início (inclusivo) da janela de criação, ou {@code null} para não
	 *                      limitar o início
	 * @param referenceTime instante de referência (limite superior, inclusivo) usado para
	 *                      considerar apenas produtos já publicados
	 * @param limit         quantidade máxima de produtos a retornar
	 * @return linhas planas (produto x variante x imagem x tag) dos produtos selecionados
	 */
	@Query(value = NewArrivalsSql.QUERY, nativeQuery = true)
	List<NewArrivalRowProjection> findSellableProducts(
			@Param("createdFrom") Instant createdFrom,
			@Param("referenceTime") Instant referenceTime,
			@Param("limit") int limit);

	/**
	 * Busca, dentre os identificadores informados, os produtos vendáveis publicados até o
	 * instante de referência.
	 *
	 * @param productIds    identificadores de produtos a filtrar
	 * @param referenceTime instante de referência usado para considerar apenas produtos já
	 *                      publicados
	 * @return linhas planas (produto x variante x imagem x tag) dos produtos selecionados
	 */
	@Query(value = NewArrivalsSql.BY_IDS_QUERY, nativeQuery = true)
	List<NewArrivalRowProjection> findSellableProductsByIds(
			@Param("productIds") Collection<UUID> productIds,
			@Param("referenceTime") Instant referenceTime);

	/**
	 * Busca, dentre os identificadores informados, as categorias públicas (com toda a cadeia de
	 * ancestrais ativa).
	 *
	 * @param categoryIds identificadores de categorias a filtrar
	 * @return linhas de categorias públicas dentre os identificadores informados
	 */
	@Query(value = NewArrivalsSql.CATEGORIES_BY_IDS_QUERY, nativeQuery = true)
	List<StorefrontCategoryRowProjection> findPublicCategoriesByIds(
			@Param("categoryIds") Collection<UUID> categoryIds);

	/**
	 * Busca todas as categorias públicas (com toda a cadeia de ancestrais ativa).
	 *
	 * @return linhas com todas as categorias públicas
	 */
	@Query(value = NewArrivalsSql.CATEGORIES_QUERY, nativeQuery = true)
	List<StorefrontCategoryRowProjection> findPublicCategories();
}

/** Projeção de leitura de uma categoria pública para a vitrine da loja. */
interface StorefrontCategoryRowProjection {
	UUID getCategoryId();
	String getCategoryName();
	String getPublicPath();
	String getImageUrl();
	String getImageAlt();
	UUID getParentId();
	Integer getCategoryPosition();
}

/**
 * Projeção de leitura de uma linha plana da consulta de novidades, combinando dados de produto,
 * variante, imagem e tag; múltiplas linhas com o mesmo {@code productId} são agrupadas pelo
 * adapter em um único {@code StorefrontProductView}.
 */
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

/**
 * Constantes com o SQL nativo (PostgreSQL) usado pelas consultas de novidades e categorias
 * públicas, utilizando CTEs recursivas para determinar a visibilidade pública de categorias
 * (uma categoria só é pública se toda a sua cadeia de ancestrais estiver ativa) e produtos
 * vendáveis (produto ativo com ao menos uma variante ativa com estoque disponível).
 */
final class NewArrivalsSql {
	private NewArrivalsSql() {}

	/** Busca produtos vendáveis publicados dentro de uma janela de datas, mais recentes primeiro. */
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

	/** Busca, dentre identificadores de produtos informados, os que estão vendáveis. */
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

	/** Busca, dentre identificadores de categorias informados, as categorias públicas. */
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

	/** Busca todas as categorias públicas do catálogo. */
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
