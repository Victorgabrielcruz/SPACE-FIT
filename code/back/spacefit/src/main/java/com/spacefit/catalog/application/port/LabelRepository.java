package com.spacefit.catalog.application.port;

import com.spacefit.catalog.domain.label.Label;

import java.util.Optional;
import java.util.UUID;

/**
 * Port de saída (outbound) que abstrai a persistência de etiquetas (labels) de variantes de
 * produto, implementado por um adapter JPA na camada de infraestrutura.
 */
public interface LabelRepository {

	/**
	 * Busca uma etiqueta pelo identificador.
	 *
	 * @param id identificador da etiqueta
	 * @return a etiqueta encontrada, ou {@link Optional#empty()} caso não exista
	 */
	Optional<Label> findById(UUID id);

	/**
	 * Busca a etiqueta associada a uma variante de produto.
	 *
	 * @param productVariantId identificador da variante (SKU)
	 * @return a etiqueta encontrada, ou {@link Optional#empty()} caso não exista
	 */
	Optional<Label> findByProductVariantId(UUID productVariantId);

	/**
	 * Busca uma etiqueta pelo seu código legível.
	 *
	 * @param code código da etiqueta
	 * @return a etiqueta encontrada, ou {@link Optional#empty()} caso não exista
	 */
	Optional<Label> findByCode(String code);

	/**
	 * Busca uma etiqueta pelo seu código de barras.
	 *
	 * @param barcode código de barras da etiqueta
	 * @return a etiqueta encontrada, ou {@link Optional#empty()} caso não exista
	 */
	Optional<Label> findByBarcode(String barcode);

	/**
	 * Persiste (cria ou atualiza) uma etiqueta.
	 *
	 * @param label etiqueta a ser persistida
	 * @return a etiqueta persistida, com seus dados atualizados
	 */
	Label save(Label label);
}
