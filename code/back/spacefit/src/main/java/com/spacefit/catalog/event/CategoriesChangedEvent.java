package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Evento interno publicado quando uma ou mais categorias do catálogo são alteradas
 * (criação, atualização ou reordenação), sinalizando que o Storefront deve atualizar
 * as visões dependentes de categoria.
 *
 * @param correlationId identificador de correlação da operação que originou a mudança
 * @param changedAt instante em que a mudança de categoria foi confirmada
 */
public record CategoriesChangedEvent(UUID correlationId, Instant changedAt) {
	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public CategoriesChangedEvent {
		Objects.requireNonNull(correlationId, "Correlation id is required");
		Objects.requireNonNull(changedAt, "Category change timestamp is required");
	}
}
