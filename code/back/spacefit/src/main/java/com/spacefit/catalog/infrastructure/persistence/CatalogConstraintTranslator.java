package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.application.DuplicateCatalogValueException;
import com.spacefit.catalog.domain.category.DuplicateCategoryNameException;
import com.spacefit.catalog.domain.stock.ReservationConflictException;
import com.spacefit.catalog.domain.CatalogConflictException;

import java.util.Locale;

final class CatalogConstraintTranslator {
	private CatalogConstraintTranslator() {}

	static RuntimeException translate(Throwable failure) {
		String constraint = messages(failure);
		if (contains(constraint, "uk_category_parent_name", "category_root_name")) return new DuplicateCategoryNameException();
		if (contains(constraint, "uk_product_variant_sku", "product_variant_sku_key")) return new DuplicateCatalogValueException("SKU");
		if (contains(constraint, "uk_product_variant_barcode", "product_variant_barcode_key")) return new DuplicateCatalogValueException("barcode");
		if (contains(constraint, "uk_product_image_position")) return new DuplicateCatalogValueException("image position");
		if (contains(constraint, "uk_stock_variant", "stock_product_variant_id_key")) return new DuplicateCatalogValueException("variant stock");
		if (contains(constraint, "uk_label_variant", "label_product_variant_id_key")) return new DuplicateCatalogValueException("variant label");
		if (contains(constraint, "uk_label_code", "label_code_key")) return new DuplicateCatalogValueException("label code");
		if (contains(constraint, "uk_label_barcode", "label_barcode_key")) return new DuplicateCatalogValueException("label barcode");
		if (contains(constraint, "uk_reservation_reference", "stock_reservation_reference")) return new ReservationConflictException("Reservation reference already exists");
		if (contains(constraint, "fk_catalog_stock_movement_variant", "fk_catalog_stock_reservation_item_variant",
				"fk_catalog_label_variant")) return new CatalogConflictException(
						"The variant has operational history or an issued label and cannot be deleted");
		if (contains(constraint, "fk_catalog_product_category", "fk_catalog_category_parent")) return new CatalogConflictException(
						"The category has associated products or subcategories and cannot be deleted");
		return failure instanceof RuntimeException runtime ? runtime : new IllegalStateException(failure);
	}

	private static String messages(Throwable failure) {
		StringBuilder result = new StringBuilder();
		for (Throwable current = failure; current != null; current = current.getCause()) {
			if (current.getMessage() != null) result.append(' ').append(current.getMessage().toLowerCase(Locale.ROOT));
		}
		return result.toString();
	}

	private static boolean contains(String text, String... values) {
		for (String value : values) if (text.contains(value)) return true;
		return false;
	}
}
