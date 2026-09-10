package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.NotNull;

/**
 * Payload enviado pelo administrador para ativar ou desativar uma variante de produto no catálogo.
 *
 * @param active {@code true} para ativar a variante, {@code false} para desativá-la
 */
public record VariantStatusRequest(@NotNull Boolean active) {}
