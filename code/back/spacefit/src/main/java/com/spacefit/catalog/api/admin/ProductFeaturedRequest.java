package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.NotNull;

/**
 * Payload enviado pelo administrador para marcar ou desmarcar um produto como destaque (featured)
 * no catálogo.
 *
 * @param featured {@code true} para destacar o produto, {@code false} para removê-lo dos destaques
 */
public record ProductFeaturedRequest(@NotNull Boolean featured) {}
