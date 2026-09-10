package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.application.DuplicateCatalogValueException;
import com.spacefit.catalog.domain.category.DuplicateCategoryNameException;
import com.spacefit.catalog.domain.stock.ReservationConflictException;
import com.spacefit.catalog.domain.CatalogConflictException;

import java.util.Locale;

/**
 * Tradutor de falhas de integridade do banco de dados para exceções de domínio/aplicação.
 *
 * <p>Inspeciona a cadeia de causas de uma {@link org.springframework.dao.DataIntegrityViolationException}
 * (ou de qualquer {@link Throwable}) em busca do nome de constraints violadas (chaves únicas e
 * chaves estrangeiras do schema {@code catalog}, como {@code uk_category_parent_name},
 * {@code uk_product_variant_sku}, {@code uk_product_variant_barcode}, {@code uk_label_code} e
 * {@code fk_catalog_product_category}) e as converte em exceções específicas, como
 * {@link DuplicateCategoryNameException}, {@link DuplicateCatalogValueException} e
 * {@link CatalogConflictException}, evitando vazar detalhes de implementação de persistência
 * para as camadas superiores.</p>
 */
final class CatalogConstraintTranslator {
	/** Impede instanciação de uma classe composta exclusivamente por operações estáticas. */
	private CatalogConstraintTranslator() {}

	/**
	 * Traduz a falha recebida em uma exceção de domínio/aplicação apropriada, com base no nome
	 * da constraint identificado nas mensagens da cadeia de causas.
	 *
	 * @param failure exceção original lançada pela camada de persistência (tipicamente uma
	 *                {@link org.springframework.dao.DataIntegrityViolationException})
	 * @return a exceção de domínio/aplicação correspondente à constraint violada; se nenhuma
	 *         constraint conhecida for identificada, retorna a própria falha (quando já é uma
	 *         {@link RuntimeException}) ou uma {@link IllegalStateException} envolvendo-a
	 */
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

	/**
	 * Concatena as mensagens de toda a cadeia de causas da falha, em minúsculas, para permitir
	 * a busca textual pelo nome das constraints violadas.
	 *
	 * @param failure exceção original cuja cadeia de causas será percorrida
	 * @return texto com todas as mensagens concatenadas em minúsculas, separadas por espaço
	 */
	private static String messages(Throwable failure) {
		StringBuilder result = new StringBuilder();
		for (Throwable current = failure; current != null; current = current.getCause()) {
			if (current.getMessage() != null) result.append(' ').append(current.getMessage().toLowerCase(Locale.ROOT));
		}
		return result.toString();
	}

	/**
	 * Verifica se o texto contém ao menos um dos valores informados.
	 *
	 * @param text   texto onde a busca será realizada
	 * @param values valores candidatos a serem procurados no texto
	 * @return {@code true} se algum dos valores estiver contido no texto
	 */
	private static boolean contains(String text, String... values) {
		for (String value : values) if (text.contains(value)) return true;
		return false;
	}
}
