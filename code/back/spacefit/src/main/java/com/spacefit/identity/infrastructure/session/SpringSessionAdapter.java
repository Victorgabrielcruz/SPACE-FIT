package com.spacefit.identity.infrastructure.session;

import com.spacefit.identity.application.model.AuthSessionView;
import com.spacefit.identity.application.port.SessionPort;
import com.spacefit.identity.domain.user.User;
import com.spacefit.identity.infrastructure.security.IdentityPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador de infraestrutura que implementa a porta de saída {@link SessionPort} usando sessões
 * HTTP server-side persistidas via Spring Session (JDBC).
 *
 * <p>Gerencia todo o ciclo de vida da sessão de autenticação: criação/rotação da sessão no login
 * (com proteção contra fixação de sessão, trocando o identificador de sessão ao autenticar um
 * usuário em uma sessão HTTP já existente), armazenamento do {@link SecurityContext} e do
 * identificador de cliente ({@code customerId}) associado como atributos de sessão, consulta da
 * sessão atual e invalidação — seja da sessão corrente (logout), seja de todas as sessões de um
 * principal (por exemplo, ao desativar um usuário), usando
 * {@link FindByIndexNameSessionRepository} para localizar sessões por nome de principal.</p>
 */
@Component
final class SpringSessionAdapter implements SessionPort {

	static final String CUSTOMER_ID_ATTRIBUTE = "SPACEFIT_CUSTOMER_ID";

	private final Clock clock;
	private final FindByIndexNameSessionRepository<? extends Session> sessionRepository;

	/**
	 * Cria o adaptador de sessão.
	 *
	 * @param clock relógio usado para avaliar o status de bloqueio do usuário ao construir o
	 *        principal da sessão
	 * @param sessionRepository repositório Spring Session usado para localizar e invalidar
	 *        sessões por nome de principal
	 */
	SpringSessionAdapter(Clock clock, FindByIndexNameSessionRepository<? extends Session> sessionRepository) {
		this.clock = clock;
		this.sessionRepository = sessionRepository;
	}

	/**
	 * Estabelece uma nova sessão autenticada para o usuário informado, ou rotaciona o
	 * identificador de uma sessão HTTP já existente (proteção contra fixação de sessão),
	 * associando o {@link SecurityContext} resultante e o identificador de cliente informado.
	 *
	 * @param user agregado de domínio do usuário autenticado
	 * @param customerId identificador do cliente associado à sessão, ou {@code null} caso o
	 *        usuário ainda não possua um cliente vinculado
	 * @return a visão da sessão de autenticação recém-estabelecida
	 * @throws IllegalStateException se não houver uma requisição HTTP associada à thread atual
	 */
	@Override
	public AuthSessionView establishOrRotate(User user, UUID customerId) {
		HttpServletRequest request = currentRequest();
		HttpSession session = request.getSession(false);
		if (session == null) {
			session = request.getSession(true);
		} else {
			request.changeSessionId();
		}

		IdentityPrincipal principal = IdentityPrincipal.from(user, clock).withoutCredentials();
		Authentication authentication = new UsernamePasswordAuthenticationToken(
				principal, null, principal.getAuthorities());
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
		session.setAttribute(FindByIndexNameSessionRepository.PRINCIPAL_NAME_INDEX_NAME, principal.getUsername());
		if (customerId == null) {
			session.removeAttribute(CUSTOMER_ID_ATTRIBUTE);
		} else {
			session.setAttribute(CUSTOMER_ID_ATTRIBUTE, customerId);
		}
		return view(principal, customerId);
	}

	/**
	 * Invalida todas as sessões ativas associadas ao nome de principal (e-mail) informado.
	 *
	 * <p>Usado, por exemplo, ao desativar um usuário ou revogar seu acesso administrativamente,
	 * garantindo que sessões já estabelecidas em outros dispositivos/navegadores deixem de ser
	 * válidas imediatamente.</p>
	 *
	 * @param principalName nome do principal (e-mail) cujas sessões devem ser invalidadas
	 * @throws IllegalArgumentException se {@code principalName} for {@code null} ou vazio
	 */
	@Override
	public void invalidateAllForPrincipal(String principalName) {
		if (principalName == null || principalName.isBlank()) {
			throw new IllegalArgumentException("Principal name is required");
		}
		sessionRepository.findByPrincipalName(principalName).keySet().forEach(sessionRepository::deleteById);
	}

	/**
	 * Retorna a visão da sessão de autenticação atualmente ativa, se houver.
	 *
	 * @return um {@link Optional} contendo a {@link AuthSessionView} da sessão atual, ou
	 *         {@link Optional#empty()} caso não haja usuário autenticado
	 */
	@Override
	public Optional<AuthSessionView> current() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !authentication.isAuthenticated()
				|| !(authentication.getPrincipal() instanceof IdentityPrincipal principal)) {
			return Optional.empty();
		}
		HttpSession session = currentRequest().getSession(false);
		UUID customerId = session != null && session.getAttribute(CUSTOMER_ID_ATTRIBUTE) instanceof UUID id ? id : null;
		return Optional.of(view(principal, customerId));
	}

	/**
	 * Invalida a sessão HTTP corrente (logout) e limpa o {@link SecurityContext} da thread atual.
	 */
	@Override
	public void invalidate() {
		ServletRequestAttributes attributes = requestAttributes();
		if (attributes != null) {
			HttpSession session = attributes.getRequest().getSession(false);
			if (session != null) {
				session.invalidate();
			}
		}
		SecurityContextHolder.clearContext();
	}

	/**
	 * Constrói a visão de sessão de autenticação a partir de um principal e do identificador de
	 * cliente associado.
	 *
	 * @param principal principal autenticado da sessão
	 * @param customerId identificador do cliente associado, ou {@code null} se não houver
	 * @return a {@link AuthSessionView} correspondente
	 */
	private static AuthSessionView view(IdentityPrincipal principal, UUID customerId) {
		return new AuthSessionView(principal.userId(), customerId, principal.roles(), principal.permissions(), true);
	}

	/**
	 * Retorna a requisição HTTP associada à thread atual.
	 *
	 * @return a requisição HTTP corrente
	 * @throws IllegalStateException se não houver uma requisição HTTP associada à thread atual
	 */
	private static HttpServletRequest currentRequest() {
		ServletRequestAttributes attributes = requestAttributes();
		if (attributes == null) {
			throw new IllegalStateException("An HTTP request is required to manage an identity session");
		}
		return attributes.getRequest();
	}

	/**
	 * Retorna os atributos da requisição servlet associada à thread atual, se houver.
	 *
	 * @return os {@link ServletRequestAttributes} correntes, ou {@code null} se não houver
	 *         requisição HTTP associada
	 */
	private static ServletRequestAttributes requestAttributes() {
		return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes servlet ? servlet : null;
	}
}
