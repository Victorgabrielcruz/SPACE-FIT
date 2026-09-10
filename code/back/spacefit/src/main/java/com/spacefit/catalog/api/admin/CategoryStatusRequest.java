package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.NotNull;

/**
 * Payload enviado pelo administrador para ativar ou desativar uma categoria.
 *
 * @param active novo status de ativação da categoria ({@code true} para ativa, {@code false} para inativa)
 */
public record CategoryStatusRequest(@NotNull Boolean active) {}
