package com.spacefit.catalog.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Payload do evento {@link ProductCreatedEvent}, carregando os dados essenciais de um
 * produto recém-criado para consumo assíncrono por outros módulos, sem expor a entidade JPA
 * nem informações de custo.
 *
 * @param productId identificador do produto criado
 * @param categoryId identificador da categoria à qual o produto pertence
 * @param name nome do produto
 * @param brand marca do produto
 * @param active indica se o produto foi criado já ativo
 * @param aggregateVersion versão do agregado do produto no momento da criação
 * @param createdAt instante em que a criação foi confirmada
 */
public record ProductCreatedPayload(UUID productId, UUID categoryId, String name, String brand,
		boolean active, long aggregateVersion, Instant createdAt) {
	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public ProductCreatedPayload {
		productId = CatalogEventSupport.required(productId, "Product id is required");
		categoryId = CatalogEventSupport.required(categoryId, "Category id is required");
		name = Objects.requireNonNull(name, "Product name is required");
		if (aggregateVersion < 0) throw new IllegalArgumentException("Aggregate version cannot be negative");
		createdAt = CatalogEventSupport.required(createdAt, "Product creation timestamp is required");
	}
}
