package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.ProductView;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Resposta retornada ao administrador com os dados completos de um produto, incluindo suas
 * variantes e imagens associadas.
 *
 * @param id               identificador único (UUID) do produto
 * @param categoryId       identificador (UUID) da categoria à qual o produto pertence
 * @param name             nome do produto
 * @param description      descrição detalhada do produto
 * @param brand            marca do produto
 * @param price             preço padrão do produto
 * @param promotionalPrice preço promocional do produto, quando aplicável
 * @param tags             lista de tags/etiquetas associadas ao produto
 * @param active           indica se o produto está ativo
 * @param featured         indica se o produto está marcado como destaque
 * @param createdAt        instante de criação do produto
 * @param updatedAt        instante da última atualização do produto
 * @param version          versão do produto usada para controle de concorrência otimista
 * @param variants         lista de variantes cadastradas para o produto
 * @param images           lista de imagens associadas ao produto
 */
public record AdminProductResponse(UUID id, UUID categoryId, String name, String description, String brand,
		BigDecimal price, BigDecimal promotionalPrice, List<String> tags, boolean active, boolean featured,
		Instant createdAt, Instant updatedAt, long version, List<AdminVariantResponse> variants,
		List<AdminImageResponse> images) {

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public AdminProductResponse {
		variants = List.copyOf(variants);
		images = List.copyOf(images);
		tags = List.copyOf(tags);
	}

	/**
	 * Converte a projeção de aplicação {@link ProductView} na resposta de API correspondente,
	 * incluindo suas variantes e imagens.
	 *
	 * @param view projeção com os dados completos do produto
	 * @return resposta de produto pronta para serialização
	 */
	static AdminProductResponse from(ProductView view) {
		return new AdminProductResponse(view.id(), view.categoryId(), view.name(), view.description(), view.brand(),
				view.price(), view.promotionalPrice(), view.tags(), view.active(), view.featured(), view.createdAt(), view.updatedAt(),
				view.version(), view.variants().stream().map(AdminVariantResponse::from).toList(),
				view.images().stream().map(AdminImageResponse::from).toList());
	}
}
