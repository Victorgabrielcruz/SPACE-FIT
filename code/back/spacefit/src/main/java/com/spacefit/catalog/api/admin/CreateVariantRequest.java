package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.VariantInput;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Payload enviado pelo administrador para criar uma nova variante de produto (ex: combinação
 * de cor e tamanho), normalmente aninhado dentro de {@link CreateProductRequest}.
 *
 * @param sku     código SKU da variante, obrigatório, alfanumérico com separadores permitidos,
 *                limitado a 64 caracteres
 * @param color   cor da variante, obrigatória e limitada a 80 caracteres
 * @param size    tamanho da variante, obrigatório e limitado a 40 caracteres
 * @param barcode código de barras da variante, limitado a 128 caracteres
 * @param cost    custo de aquisição/produção da variante, não negativo, com até 2 casas decimais
 * @param price   preço de venda específico da variante, não negativo, com até 2 casas decimais
 * @param initialQuantity quantidade física inicial da variante, não negativa; ausente no JSON equivale a zero
 */
public record CreateVariantRequest(
		@NotBlank @Size(max = 64) @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9._-]*") String sku,
		@NotBlank @Size(max = 80) String color,
		@NotBlank @Size(max = 40) String size,
		@Size(max = 128) @Pattern(regexp = "[A-Za-z0-9._-]*") String barcode,
		@NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal cost,
		@DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal price,
		@PositiveOrZero Long initialQuantity) {

	/** A ausência do saldo inicial no JSON preserva a criação da variante com estoque zero. */
	public CreateVariantRequest {
		initialQuantity = initialQuantity == null ? 0L : initialQuantity;
	}

	/** Mantém compatibilidade com clientes que omitem o saldo inicial. */
	public CreateVariantRequest(String sku, String color, String size, String barcode,
			BigDecimal cost, BigDecimal price) {
		this(sku, color, size, barcode, cost, price, 0L);
	}

	/**
	 * Converte esta requisição no objeto de entrada de aplicação {@link VariantInput} usado
	 * para criar a variante.
	 *
	 * @return objeto de entrada com os dados da variante a ser criada
	 */
	VariantInput toInput() {
		return new VariantInput(sku, color, size, barcode, cost, price, initialQuantity);
	}
}
