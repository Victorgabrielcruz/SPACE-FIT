package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.category.Category;

import java.time.Instant;
import java.text.Normalizer;
import java.util.Locale;
import java.util.UUID;

/**
 * View de leitura completa de uma categoria do catálogo, incluindo dados de exibição pública
 * (caminho amigável para navegação/SEO) e contadores de produtos associados.
 *
 * @param id identificador único da categoria
 * @param name nome exibido da categoria
 * @param description descrição textual da categoria
 * @param imageUrl URL da imagem associada à categoria
 * @param imageAlt texto alternativo (acessibilidade/SEO) da imagem da categoria
 * @param parentId identificador da categoria pai, ou {@code null} quando se trata de uma categoria raiz
 * @param position posição de ordenação da categoria entre suas irmãs
 * @param publicPath caminho público (slug) utilizado para navegação e SEO da categoria
 * @param productCount quantidade total de produtos associados à categoria
 * @param activeProductCount quantidade de produtos ativos associados à categoria
 * @param active indica se a categoria está ativa
 * @param publiclyVisible indica se a categoria deve ser exibida na vitrine pública da loja
 * @param createdAt instante de criação da categoria
 * @param updatedAt instante da última atualização da categoria
 */
public record CategoryView(UUID id, String name, String description, String imageUrl, String imageAlt, UUID parentId,
		int position, String publicPath, long productCount, long activeProductCount,
		boolean active, boolean publiclyVisible, Instant createdAt, Instant updatedAt) {

	/**
	 * Construtor de conveniência para categorias sem imagem, contadores ou caminho público calculados.
	 *
	 * @param id identificador único da categoria
	 * @param name nome exibido da categoria
	 * @param description descrição textual da categoria
	 * @param parentId identificador da categoria pai, ou {@code null} quando se trata de uma categoria raiz
	 * @param active indica se a categoria está ativa
	 * @param publiclyVisible indica se a categoria deve ser exibida na vitrine pública da loja
	 * @param createdAt instante de criação da categoria
	 * @param updatedAt instante da última atualização da categoria
	 */
	public CategoryView(UUID id, String name, String description, UUID parentId,
			boolean active, boolean publiclyVisible, Instant createdAt, Instant updatedAt) {
		this(id, name, description, null, null, parentId, 0, null, 0, 0,
				active, publiclyVisible, createdAt, updatedAt);
	}

	/**
	 * Cria uma {@code CategoryView} a partir de uma entidade de domínio, sem contadores de produtos.
	 *
	 * @param category entidade de categoria do domínio a ser convertida
	 * @return view correspondente com {@link CategoryProductCount#ZERO} como contagem de produtos
	 */
	public static CategoryView from(Category category) {
		return from(category, CategoryProductCount.ZERO);
	}

	/**
	 * Cria uma {@code CategoryView} a partir de uma entidade de domínio, incluindo os contadores
	 * de produtos previamente calculados.
	 *
	 * @param category entidade de categoria do domínio a ser convertida
	 * @param products contagem de produtos (total e ativos) associados à categoria
	 * @return view correspondente com o caminho público calculado e os contadores informados
	 */
	public static CategoryView from(Category category, CategoryProductCount products) {
		return new CategoryView(category.id(), category.name(), category.description(),
				category.imageUrl(), category.imageAlt(), category.parentId(),
				category.position(), publicPath(category), products.total(), products.active(), category.active(),
				category.publiclyVisible(), category.createdAt(), category.updatedAt());
	}

	/**
	 * Monta recursivamente o caminho público da categoria a partir de seus ancestrais.
	 *
	 * @param category categoria cujo caminho será calculado
	 * @return caminho público hierárquico iniciado por {@code /categoria}
	 */
	private static String publicPath(Category category) {
		String current = slug(category.name(), category.id());
		return category.parent() == null ? "/categoria/" + current
				: publicPath(category.parent()) + "/" + current;
	}

	/**
	 * Converte um nome em segmento de URL estável e seguro.
	 *
	 * @param value nome a normalizar
	 * @param fallback identificador usado quando o nome não produz caracteres válidos
	 * @return segmento de URL sem acentos, em minúsculas e separado por hífens
	 */
	private static String slug(String value, UUID fallback) {
		String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
				.replaceAll("\\p{M}+", "")
				.toLowerCase(Locale.ROOT)
				.replaceAll("[^a-z0-9]+", "-")
				.replaceAll("(^-|-$)", "");
		return normalized.isBlank() ? fallback.toString() : normalized;
	}
}
