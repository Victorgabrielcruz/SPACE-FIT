package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.domain.category.Category;
import com.spacefit.catalog.domain.label.Label;
import com.spacefit.catalog.domain.label.LabelCode;
import com.spacefit.catalog.domain.product.Product;
import com.spacefit.catalog.domain.product.ProductImage;
import com.spacefit.catalog.domain.product.ProductVariant;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockReference;
import com.spacefit.catalog.domain.stock.StockReservation;
import com.spacefit.catalog.domain.stock.StockReservationItem;

/**
 * Mapper bidirecional entre as entidades JPA do módulo {@code catalog} e os objetos de domínio
 * ricos correspondentes.
 *
 * <p>Cada método {@code toDomain} reconstrói (via os respectivos métodos estáticos de fábrica,
 * como {@code restore}) um objeto de domínio a partir do estado persistido em uma entidade JPA,
 * incluindo suas associações (por exemplo, variantes e imagens de um produto, ou itens de uma
 * reserva de estoque). A conversão de domínio para entidade é feita diretamente pelos
 * construtores e pelo método {@code apply} de cada entidade.</p>
 */
final class CatalogPersistenceMapper {
	/** Impede instanciação de uma classe composta exclusivamente por operações estáticas. */
	private CatalogPersistenceMapper() {}
	/**
	 * Reconstrói uma {@link Category} de domínio a partir da entidade JPA correspondente,
	 * convertendo recursivamente a categoria pai, se existir.
	 *
	 * @param entity entidade JPA de categoria
	 * @return categoria de domínio equivalente
	 */
	static Category toDomain(CategoryEntity entity) { return Category.restore(entity.id(), entity.name(), entity.description(), entity.imageUrl(), entity.imageAlt(), entity.parent() == null ? null : toDomain(entity.parent()), entity.position(), entity.active(), entity.createdAt(), entity.updatedAt()); }
	/**
	 * Reconstrói um {@link Product} de domínio a partir da entidade JPA correspondente,
	 * incluindo sua categoria, variantes e imagens.
	 *
	 * @param entity entidade JPA de produto
	 * @return produto de domínio equivalente
	 */
	static Product toDomain(ProductEntity entity) { return Product.restore(entity.id(), toDomain(entity.category()), entity.name(), entity.description(), entity.brand(), entity.price(), entity.promotionalPrice(), entity.tags(), entity.active(), entity.featured(), entity.createdAt(), entity.updatedAt(), entity.version(), entity.variants().stream().map(CatalogPersistenceMapper::toDomain).toList(), entity.images().stream().map(CatalogPersistenceMapper::toDomain).toList()); }
	/**
	 * Reconstrói uma {@link ProductVariant} de domínio a partir da entidade JPA correspondente.
	 *
	 * @param entity entidade JPA de variante de produto
	 * @return variante de produto de domínio equivalente
	 */
	static ProductVariant toDomain(ProductVariantEntity entity) { return ProductVariant.restore(entity.id(), entity.productId(), entity.sku(), entity.color(), entity.size(), entity.barcode(), entity.cost(), entity.price(), entity.primary(), entity.active(), entity.version()); }
	/**
	 * Reconstrói uma {@link ProductImage} de domínio a partir da entidade JPA correspondente.
	 *
	 * @param entity entidade JPA de imagem de produto
	 * @return imagem de produto de domínio equivalente
	 */
	static ProductImage toDomain(ProductImageEntity entity) { return ProductImage.restore(entity.id(), entity.productId(), entity.url(), entity.position(), entity.primary()); }
	/**
	 * Reconstrói um {@link Stock} de domínio a partir da entidade JPA correspondente.
	 *
	 * @param entity entidade JPA de estoque
	 * @return estoque de domínio equivalente
	 */
	static Stock toDomain(StockEntity entity) { return Stock.restore(entity.id(), entity.productVariantId(), entity.quantity(), entity.reservedQuantity(), entity.minimumStock(), entity.updatedAt()); }
	/**
	 * Reconstrói um {@link StockMovement} de domínio a partir da entidade JPA correspondente.
	 *
	 * @param entity entidade JPA de movimentação de estoque
	 * @return movimentação de estoque de domínio equivalente
	 */
    static StockMovement toDomain(StockMovementEntity entity) { return StockMovement.restore(entity.id(), entity.productVariantId(), entity.type(), entity.quantity(), entity.previousQuantity(), entity.newQuantity(), entity.previousReservedQuantity(), entity.newReservedQuantity(), entity.referenceType(), entity.referenceId(), entity.reason(), entity.createdBy(), entity.createdAt(), entity.originalMovementId()); }
	/**
	 * Reconstrói uma {@link StockReservation} de domínio a partir da entidade JPA correspondente,
	 * incluindo seus itens reservados.
	 *
	 * @param entity entidade JPA de reserva de estoque
	 * @return reserva de estoque de domínio equivalente
	 */
	static StockReservation toDomain(StockReservationEntity entity) { return StockReservation.restore(entity.id(), new StockReference(entity.referenceType(), entity.referenceId()), entity.status(), entity.createdAt(), entity.consumedAt(), entity.releasedAt(), entity.items().stream().map(item -> new StockReservationItem(item.productVariantId(), item.quantity())).toList()); }
	/**
	 * Reconstrói um {@link Label} de domínio a partir da entidade JPA correspondente.
	 *
	 * @param entity entidade JPA de etiqueta
	 * @return etiqueta de domínio equivalente
	 */
	static Label toDomain(LabelEntity entity) { return Label.restore(entity.id(), entity.productVariantId(), new LabelCode(entity.code()), entity.barcode(), entity.active(), entity.createdAt()); }
}
