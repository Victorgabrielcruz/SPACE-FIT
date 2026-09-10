package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.UpdateProductCommand;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.List;

/**
 * Payload enviado pelo administrador para atualizar os dados de um produto existente no catálogo.
 *
 * @param categoryId identificador da categoria à qual o produto pertence
 * @param name nome do produto
 * @param description descrição detalhada do produto
 * @param brand marca do produto
 * @param price preço regular do produto
 * @param promotionalPrice preço promocional do produto; pode ser {@code null} quando não há promoção
 * @param tags lista de tags/etiquetas associadas ao produto, utilizadas para busca e categorização
 */
public record UpdateProductRequest(
		@NotNull UUID categoryId,
		@NotBlank @Size(max = 180) String name,
		@Size(max = 10_000) String description,
		@Size(max = 120) String brand,
		@NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal price,
		@DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal promotionalPrice,
		@Size(max = 20) List<@NotBlank @Size(max = 50) String> tags) {

	/**
	 * Cria a requisição sem tags, mantendo compatibilidade com clientes que não informam esse campo.
	 *
	 * @param categoryId identificador da categoria à qual o produto pertence
	 * @param name nome do produto
	 * @param description descrição detalhada do produto
	 * @param brand marca do produto
	 * @param price preço regular do produto
	 * @param promotionalPrice preço promocional do produto; pode ser {@code null} quando não há promoção
	 */
	public UpdateProductRequest(UUID categoryId, String name, String description, String brand,
			BigDecimal price, BigDecimal promotionalPrice) {
		this(categoryId, name, description, brand, price, promotionalPrice, List.of());
	}

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public UpdateProductRequest {
		tags = tags == null ? List.of() : List.copyOf(tags);
	}

	/**
	 * Converte esta requisição no comando {@link UpdateProductCommand} utilizado pela camada de aplicação.
	 *
	 * @return instância de {@link UpdateProductCommand} com os dados desta requisição
	 */
	UpdateProductCommand toCommand() {
		return new UpdateProductCommand(categoryId, name, description, brand, price, promotionalPrice, tags);
	}
}
