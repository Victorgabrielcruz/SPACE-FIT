package com.spacefit.identity.api.auth;

import com.spacefit.identity.application.model.CustomerRegistrationView;
import com.spacefit.identity.domain.user.CustomerRegistrationStatus;

import java.util.UUID;

/**
 * DTO de resposta que representa o status de um processo de registro de cliente, permitindo ao
 * cliente consultar o andamento assíncrono da criação da conta.
 *
 * @param requestId identificador único da solicitação de registro
 * @param userId identificador do usuário criado (ou em criação) a partir do registro
 * @param customerId identificador do cliente criado (ou em criação) a partir do registro, ou
 *                   {@code null} caso ainda não tenha sido concluído
 * @param status status atual do processo de registro (ex.: pendente, concluído, falhou)
 */
public record CustomerRegistrationResponse(UUID requestId, UUID userId, UUID customerId,
		CustomerRegistrationStatus status) {

	/**
	 * Converte uma visão de aplicação {@link CustomerRegistrationView} para o DTO de resposta da
	 * API.
	 *
	 * @param view visão de aplicação contendo os dados do processo de registro
	 * @return novo {@link CustomerRegistrationResponse} com os dados copiados de {@code view}
	 */
	static CustomerRegistrationResponse from(CustomerRegistrationView view) {
		return new CustomerRegistrationResponse(view.requestId(), view.userId(), view.customerId(), view.status());
	}
}
