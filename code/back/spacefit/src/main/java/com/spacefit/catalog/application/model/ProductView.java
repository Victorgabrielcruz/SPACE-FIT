package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.product.Product;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * View de leitura completa de um produto do catálogo, incluindo suas variantes (SKUs) e imagens.
 *
 * <p>O construtor compacto torna imutáveis as listas {@code variants}, {@code images} e
 * {@code tags} através de {@link List#copyOf(java.util.Collection)}.</p>
 *
 * @param id identificador único do produto
 * @param categoryId identificador da categoria à qual o produto pertence
 * @param name nome do produto
 * @param description descrição textual do produto
 * @param brand marca do produto
 * @param price preço de venda padrão do produto
 * @param promotionalPrice preço promocional do produto, quando aplicável
 * @param tags lista de tags/etiquetas usadas para busca e categorização do produto
 * @param active indica se o produto está ativo (disponível para venda)
 * @param featured indica se o produto está marcado como destaque
 * @param createdAt instante de criação do produto
 * @param updatedAt instante da última atualização do produto
 * @param version número de versão utilizado para controle de concorrência otimista
 * @param variants lista das variantes (SKUs) do produto
 * @param images lista das imagens associadas ao produto
 */
public record ProductView(UUID id, UUID categoryId, String name, String description, String brand,
		BigDecimal price, BigDecimal promotionalPrice, List<String> tags, boolean active, boolean featured,
		Instant createdAt, Instant updatedAt, long version, List<VariantView> variants,
		List<ImageView> images) {

	/**
	 * Construtor de conveniência para produtos sem tags.
	 *
	 * @param id identificador único do produto
	 * @param categoryId identificador da categoria à qual o produto pertence
	 * @param name nome do produto
	 * @param description descrição textual do produto
	 * @param brand marca do produto
	 * @param price preço de venda padrão do produto
	 * @param promotionalPrice preço promocional do produto, quando aplicável
	 * @param active indica se o produto está ativo (disponível para venda)
	 * @param featured indica se o produto está marcado como destaque
	 * @param createdAt instante de criação do produto
	 * @param updatedAt instante da última atualização do produto
	 * @param version número de versão utilizado para controle de concorrência otimista
	 * @param variants lista das variantes (SKUs) do produto
	 * @param images lista das imagens associadas ao produto
	 */
	public ProductView(UUID id, UUID categoryId, String name, String description, String brand,
			BigDecimal price, BigDecimal promotionalPrice, boolean active, boolean featured,
			Instant createdAt, Instant updatedAt, long version, List<VariantView> variants,
			List<ImageView> images) {
		this(id, categoryId, name, description, brand, price, promotionalPrice, List.of(), active,
				featured, createdAt, updatedAt, version, variants, images);
	}

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public ProductView {
		variants = List.copyOf(variants);
		images = List.copyOf(images);
		tags = List.copyOf(tags);
	}

	/**
	 * Cria uma {@code ProductView} a partir de uma entidade de domínio {@link Product}, convertendo
	 * suas variantes e imagens para as respectivas views (com tags ordenadas alfabeticamente).
	 *
	 * @param product entidade de produto do domínio a ser convertida
	 * @return view correspondente ao produto informado
	 */
	public static ProductView from(Product product) {
		return new ProductView(product.id(), product.categoryId(), product.name(), product.description(),
				product.brand(), product.price(), product.promotionalPrice(), product.tags().stream().sorted().toList(), product.active(),
				product.featured(), product.createdAt(), product.updatedAt(), product.version(),
				product.variants().stream().map(VariantView::from).toList(),
				product.images().stream().map(ImageView::from).toList());
	}
}
