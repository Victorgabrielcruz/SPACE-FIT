package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.VariantInput;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Payload enviado pelo administrador para atualizar os dados de uma variante de produto existente
 * (por exemplo, uma combinação específica de cor e tamanho).
 *
 * @param sku código SKU (identificador interno) único da variante do produto
 * @param color cor da variante do produto
 * @param size tamanho da variante do produto
 * @param barcode código de barras da variante do produto; pode ser {@code null} quando não informado
 * @param cost custo de aquisição da variante do produto
 * @param price preço de venda da variante do produto; pode ser {@code null} quando não informado
 */
public record UpdateVariantRequest(
		@NotBlank @Size(max = 64) @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9._-]*") String sku,
		@NotBlank @Size(max = 80) String color,
		@NotBlank @Size(max = 40) String size,
		@Size(max = 128) @Pattern(regexp = "[A-Za-z0-9._-]*") String barcode,
		@NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal cost,
		@DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal price) {

	/**
	 * Converte esta requisição no modelo de entrada {@link VariantInput} utilizado pela camada de aplicação.
	 *
	 * @return instância de {@link VariantInput} com os dados desta requisição
	 */
	VariantInput toInput() {
		return new VariantInput(sku, color, size, barcode, cost, price);
	}
}
