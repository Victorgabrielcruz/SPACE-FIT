package com.spacefit.identity.application;

import com.spacefit.identity.application.model.AuthSessionView;
import com.spacefit.identity.application.model.LoginCommand;
import com.spacefit.identity.application.port.AuthenticationPort;
import com.spacefit.identity.application.port.SessionPort;
import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;

/**
 * Serviço de aplicação responsável pelo caso de uso de autenticação de
 * usuários (login/logout) e pela consulta da sessão atual. Implementa a
 * política de bloqueio de conta por tentativas de login inválidas
 * consecutivas (account lockout), mitigando ataques de força bruta.
 */
@Service
public class AuthenticationService {

	private final UserRepository users;
	private final AuthenticationPort authentication;
	private final SessionPort sessions;
	private final Clock clock;
	private final int maximumAttempts;
	private final Duration lockDuration;

	/**
	 * Cria o serviço de autenticação com suas dependências e a política de
	 * bloqueio de conta.
	 *
	 * @param users           porta de persistência de usuários
	 * @param authentication  porta responsável por validar as credenciais
	 *                        (comparação da senha informada com o hash armazenado)
	 * @param sessions        porta responsável por criar/rotacionar/invalidar sessões
	 * @param clock           relógio utilizado para determinar o instante atual,
	 *                        permitindo controle determinístico em testes
	 * @param maximumAttempts número máximo de tentativas de login inválidas
	 *                        permitidas antes de bloquear a conta; deve ser positivo
	 * @param lockDuration    duração do bloqueio da conta após exceder o número
	 *                        máximo de tentativas; deve ser positiva
	 * @throws IllegalArgumentException se {@code maximumAttempts} não for positivo
	 *                                  ou se {@code lockDuration} for {@code null},
	 *                                  zero ou negativa
	 */
	public AuthenticationService(UserRepository users, AuthenticationPort authentication, SessionPort sessions,
			Clock clock, int maximumAttempts, Duration lockDuration) {
		this.users = users;
		this.authentication = authentication;
		this.sessions = sessions;
		this.clock = clock;
		if (maximumAttempts < 1) {
			throw new IllegalArgumentException("Maximum login attempts must be positive");
		}
		if (lockDuration == null || lockDuration.isZero() || lockDuration.isNegative()) {
			throw new IllegalArgumentException("Lock duration must be positive");
		}
		this.maximumAttempts = maximumAttempts;
		this.lockDuration = lockDuration;
	}

	/**
	 * Executa o fluxo de login: valida as credenciais informadas, verifica se a
	 * conta está ativa e não bloqueada, registra sucesso/falha da tentativa e,
	 * em caso de sucesso, estabelece (ou rotaciona) a sessão do usuário.
	 * <p>
	 * A senha em texto puro é sempre limpa da memória (zerada) após o uso,
	 * mesmo em caso de exceção, evitando vazamento de credenciais sensíveis.
	 *
	 * @param command comando contendo o e-mail e a senha informados pelo usuário
	 * @return a projeção da sessão autenticada ({@link AuthSessionView})
	 * @throws InvalidCredentialsException se o usuário não existir, estiver
	 *                                     inativo, estiver bloqueado ou se a
	 *                                     senha informada estiver incorreta
	 *                                     (normalmente resulta em HTTP 401 Unauthorized)
	 */
	@Transactional(noRollbackFor = InvalidCredentialsException.class)
	public AuthSessionView login(LoginCommand command) {
		NormalizedEmail email = NormalizedEmail.of(command.email());
		Optional<User> possibleUser = users.findByEmail(email);
		char[] rawPassword = command.password().copy();
		boolean authenticated;
		try {
			authenticated = authentication.authenticate(email, rawPassword);
		} finally {
			Arrays.fill(rawPassword, '\0');
			command.password().close();
		}
		if (possibleUser.isEmpty()) {
			throw new InvalidCredentialsException();
		}
		User user = possibleUser.get();
		Instant now = clock.instant();
		if (!user.active()) {
			throw new InvalidCredentialsException();
		}
		if (user.isLockedAt(now)) {
			throw new InvalidCredentialsException();
		}
		if (!authenticated) {
			user.recordLoginFailure(now, maximumAttempts, lockDuration);
			users.save(user);
			throw new InvalidCredentialsException();
		}
		user.recordLoginSuccess(now);
		users.save(user);
		return sessions.establishOrRotate(user, user.customerId());
	}

	/**
	 * Encerra a sessão atual do usuário autenticado, invalidando-a.
	 */
	public void logout() {
		sessions.invalidate();
	}

	/**
	 * Recupera a sessão atualmente ativa do usuário autenticado.
	 *
	 * @return a projeção da sessão autenticada atual
	 * @throws UnauthenticatedException se não existir nenhuma sessão ativa
	 *                                   (normalmente resulta em HTTP 401 Unauthorized)
	 */
	public AuthSessionView getCurrentSession() {
		return sessions.current().orElseThrow(UnauthenticatedException::new);
	}
}
