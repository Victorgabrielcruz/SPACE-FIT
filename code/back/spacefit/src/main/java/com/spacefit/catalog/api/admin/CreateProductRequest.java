package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.CreateProductCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Payload enviado pelo administrador para criar um novo produto no catálogo, incluindo
 * ao menos uma variante inicial.
 *
 * @param categoryId       identificador (UUID) da categoria à qual o produto pertencerá
 * @param name             nome do produto, obrigatório e limitado a 180 caracteres
 * @param description      descrição detalhada do produto, limitada a 10.000 caracteres
 * @param brand            marca do produto, limitada a 120 caracteres
 * @param price             preço padrão do produto, não negativo, com até 2 casas decimais
 * @param promotionalPrice preço promocional do produto, não negativo, com até 2 casas decimais
 * @param tags             lista de tags/etiquetas do produto, limitada a 20 itens de até 50 caracteres cada
 * @param variants         lista de variantes iniciais do produto, deve conter ao menos uma variante válida
 */
public record CreateProductRequest(
		@NotNull UUID categoryId,
		@NotBlank @Size(max = 180) String name,
		@Size(max = 10_000) String description,
		@Size(max = 120) String brand,
		@NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal price,
		@DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal promotionalPrice,
		@Size(max = 20) List<@NotBlank @Size(max = 50) String> tags,
		@NotEmpty List<@Valid @NotNull CreateVariantRequest> variants) {

	/**
	 * Construtor de conveniência para criação de produtos sem tags, mantendo a lista de
	 * tags vazia por padrão.
	 *
	 * @param categoryId       identificador (UUID) da categoria à qual o produto pertencerá
	 * @param name             nome do produto
	 * @param description      descrição detalhada do produto
	 * @param brand            marca do produto
	 * @param price             preço padrão do produto
	 * @param promotionalPrice preço promocional do produto, quando aplicável
	 * @param variants         lista de variantes iniciais do produto
	 */
	public CreateProductRequest(UUID categoryId, String name, String description, String brand,
			BigDecimal price, BigDecimal promotionalPrice, List<CreateVariantRequest> variants) {
		this(categoryId, name, description, brand, price, promotionalPrice, List.of(), variants);
	}

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public CreateProductRequest {
		variants = variants == null ? null : List.copyOf(variants);
		tags = tags == null ? List.of() : List.copyOf(tags);
	}

	/**
	 * Converte esta requisição no comando de aplicação {@link CreateProductCommand} usado
	 * para criar o produto e suas variantes.
	 *
	 * @return comando com os dados do produto e das variantes a serem criados
	 */
	CreateProductCommand toCommand() {
		return new CreateProductCommand(categoryId, name, description, brand, price, promotionalPrice, tags,
				variants.stream().map(CreateVariantRequest::toInput).toList());
	}
}
