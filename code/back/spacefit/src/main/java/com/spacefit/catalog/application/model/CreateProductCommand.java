package com.spacefit.catalog.application.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Comando de entrada para criação de um novo produto no catálogo, incluindo suas variantes
 * (SKUs) iniciais.
 *
 * <p>O construtor compacto normaliza as listas para versões imutáveis: {@code variants} é
 * copiada quando não nula, e {@code tags} nunca é {@code null}, assumindo lista vazia quando
 * omitida.</p>
 *
 * @param categoryId identificador da categoria à qual o produto pertence
 * @param name nome do produto
 * @param description descrição textual do produto
 * @param brand marca do produto
 * @param price preço de venda padrão do produto
 * @param promotionalPrice preço promocional do produto, quando aplicável
 * @param tags lista de tags/etiquetas usadas para busca e categorização do produto
 * @param variants lista das variantes (SKUs) iniciais a serem criadas junto com o produto
 */
public record CreateProductCommand(UUID categoryId, String name, String description, String brand,
		BigDecimal price, BigDecimal promotionalPrice, List<String> tags, List<VariantInput> variants) {

	/**
	 * Construtor de conveniência para criação de produto sem tags iniciais.
	 *
	 * @param categoryId identificador da categoria à qual o produto pertence
	 * @param name nome do produto
	 * @param description descrição textual do produto
	 * @param brand marca do produto
	 * @param price preço de venda padrão do produto
	 * @param promotionalPrice preço promocional do produto, quando aplicável
	 * @param variants lista das variantes (SKUs) iniciais a serem criadas junto com o produto
	 */
	public CreateProductCommand(UUID categoryId, String name, String description, String brand,
			BigDecimal price, BigDecimal promotionalPrice, List<VariantInput> variants) {
		this(categoryId, name, description, brand, price, promotionalPrice, List.of(), variants);
	}

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public CreateProductCommand {
		variants = variants == null ? null : List.copyOf(variants);
		tags = tags == null ? List.of() : List.copyOf(tags);
	}
}
