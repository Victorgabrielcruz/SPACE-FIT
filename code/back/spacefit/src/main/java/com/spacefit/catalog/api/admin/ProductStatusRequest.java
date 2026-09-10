package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.NotNull;

/**
 * Payload enviado pelo administrador para ativar ou desativar um produto no catálogo.
 *
 * @param active {@code true} para ativar o produto, {@code false} para desativá-lo
 */
public record ProductStatusRequest(@NotNull Boolean active) {}
