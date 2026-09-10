package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.NotNull;

/**
 * Payload enviado pelo administrador para ativar ou desativar uma etiqueta (label) no catálogo.
 *
 * @param active {@code true} para ativar a etiqueta, {@code false} para desativá-la
 */
public record LabelStatusRequest(@NotNull Boolean active) {}
