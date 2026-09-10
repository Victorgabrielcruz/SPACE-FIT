package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.user.CustomerRegistrationStatus;

import java.util.UUID;

/**
 * Projeção representando o estado atual de uma solicitação de registro de
 * cliente (customer), retornada aos consumidores externos (ex.: API web)
 * durante e após o processo de autoatendimento de cadastro.
 *
 * @param requestId  identificador da solicitação de registro (atualmente
 *                   igual ao id do usuário criado)
 * @param userId     identificador do usuário criado para o cliente
 * @param customerId identificador do cadastro de cliente propriamente dito,
 *                   criado de forma assíncrona em outro módulo; {@code null}
 *                   enquanto o cadastro completo ainda não foi concluído
 * @param status     status atual do processo de registro do cliente
 */
public record CustomerRegistrationView(UUID requestId, UUID userId, UUID customerId,
		CustomerRegistrationStatus status) {
}
