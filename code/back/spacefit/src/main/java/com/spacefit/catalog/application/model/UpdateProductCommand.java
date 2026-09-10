package com.spacefit.catalog.application.model;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.List;

/**
 * Comando de entrada para atualização dos dados cadastrais de um produto existente.
 *
 * <p>O construtor compacto garante que {@code tags} nunca seja {@code null}, assumindo lista
 * vazia quando omitida, e torna a lista imutável.</p>
 *
 * @param categoryId identificador da categoria à qual o produto passa a pertencer
 * @param name nome do produto
 * @param description descrição textual do produto
 * @param brand marca do produto
 * @param price preço de venda padrão do produto
 * @param promotionalPrice preço promocional do produto, quando aplicável
 * @param tags lista de tags/etiquetas usadas para busca e categorização do produto
 */
public record UpdateProductCommand(UUID categoryId, String name, String description, String brand,
		BigDecimal price, BigDecimal promotionalPrice, List<String> tags) {

	/**
	 * Construtor de conveniência para atualização de produto sem alteração das tags.
	 *
	 * @param categoryId identificador da categoria à qual o produto passa a pertencer
	 * @param name nome do produto
	 * @param description descrição textual do produto
	 * @param brand marca do produto
	 * @param price preço de venda padrão do produto
	 * @param promotionalPrice preço promocional do produto, quando aplicável
	 */
	public UpdateProductCommand(UUID categoryId, String name, String description, String brand,
			BigDecimal price, BigDecimal promotionalPrice) {
		this(categoryId, name, description, brand, price, promotionalPrice, List.of());
	}

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public UpdateProductCommand {
		tags = tags == null ? List.of() : List.copyOf(tags);
	}
}
