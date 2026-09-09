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

final class CatalogPersistenceMapper {
	private CatalogPersistenceMapper() {}
	static Category toDomain(CategoryEntity entity) { return Category.restore(entity.id(), entity.name(), entity.description(), entity.imageUrl(), entity.imageAlt(), entity.parent() == null ? null : toDomain(entity.parent()), entity.position(), entity.active(), entity.createdAt(), entity.updatedAt()); }
	static Product toDomain(ProductEntity entity) { return Product.restore(entity.id(), toDomain(entity.category()), entity.name(), entity.description(), entity.brand(), entity.price(), entity.promotionalPrice(), entity.tags(), entity.active(), entity.featured(), entity.createdAt(), entity.updatedAt(), entity.version(), entity.variants().stream().map(CatalogPersistenceMapper::toDomain).toList(), entity.images().stream().map(CatalogPersistenceMapper::toDomain).toList()); }
	static ProductVariant toDomain(ProductVariantEntity entity) { return ProductVariant.restore(entity.id(), entity.productId(), entity.sku(), entity.color(), entity.size(), entity.barcode(), entity.cost(), entity.price(), entity.primary(), entity.active(), entity.version()); }
	static ProductImage toDomain(ProductImageEntity entity) { return ProductImage.restore(entity.id(), entity.productId(), entity.url(), entity.position(), entity.primary()); }
	static Stock toDomain(StockEntity entity) { return Stock.restore(entity.id(), entity.productVariantId(), entity.quantity(), entity.reservedQuantity(), entity.minimumStock(), entity.updatedAt()); }
	static StockMovement toDomain(StockMovementEntity entity) { return StockMovement.record(entity.id(), entity.productVariantId(), entity.type(), entity.quantity(), entity.previousQuantity(), entity.newQuantity(), entity.previousReservedQuantity(), entity.newReservedQuantity(), entity.referenceType(), entity.referenceId(), entity.reason(), entity.createdBy(), entity.createdAt()); }
	static StockReservation toDomain(StockReservationEntity entity) { return StockReservation.restore(entity.id(), new StockReference(entity.referenceType(), entity.referenceId()), entity.status(), entity.createdAt(), entity.consumedAt(), entity.releasedAt(), entity.items().stream().map(item -> new StockReservationItem(item.productVariantId(), item.quantity())).toList()); }
	static Label toDomain(LabelEntity entity) { return Label.restore(entity.id(), entity.productVariantId(), new LabelCode(entity.code()), entity.barcode(), entity.active(), entity.createdAt()); }
}
