package com.spacefit.identity.application.port;

import com.spacefit.identity.application.model.AuthSessionView;
import com.spacefit.identity.domain.user.User;

import java.util.Optional;
import java.util.UUID;

/**
 * Porta (arquitetura hexagonal) que define o contrato de gerenciamento de
 * sessões de autenticação. A implementação de infraestrutura é responsável
 * por criar, rotacionar, consultar e invalidar sessões (ex.: usando cookies
 * de sessão HTTP, tokens ou armazenamento em servidor), abstraindo o
 * mecanismo concreto de sessão da camada de aplicação.
 */
public interface SessionPort {

	/**
	 * Estabelece uma nova sessão para o usuário informado, ou rotaciona a
	 * sessão existente (por exemplo, para mitigar ataques de fixação de
	 * sessão após um login bem-sucedido).
	 *
	 * @param user       usuário autenticado para o qual a sessão será estabelecida
	 * @param customerId identificador do cliente associado ao usuário, quando aplicável
	 * @return a projeção da sessão recém-criada/rotacionada
	 */
	AuthSessionView establishOrRotate(User user, UUID customerId);

	/**
	 * Invalida todas as sessões ativas associadas ao principal informado
	 * (tipicamente usado ao desativar a conta de um usuário).
	 *
	 * @param principalName identificador do principal (ex.: e-mail do usuário)
	 *                      cujas sessões devem ser invalidadas
	 */
	void invalidateAllForPrincipal(String principalName);

	/**
	 * Recupera a sessão atualmente ativa no contexto da requisição corrente.
	 *
	 * @return um {@link Optional} contendo a projeção da sessão atual, ou vazio
	 *         caso não haja sessão ativa
	 */
	Optional<AuthSessionView> current();

	/**
	 * Invalida a sessão atual no contexto da requisição corrente (logout).
	 */
	void invalidate();
}
