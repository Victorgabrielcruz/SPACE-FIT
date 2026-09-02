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

@Component
final class SpringSessionAdapter implements SessionPort {

	private static final String CUSTOMER_ID_ATTRIBUTE = "SPACEFIT_CUSTOMER_ID";

	private final Clock clock;
	private final FindByIndexNameSessionRepository<? extends Session> sessionRepository;

	SpringSessionAdapter(Clock clock, FindByIndexNameSessionRepository<? extends Session> sessionRepository) {
		this.clock = clock;
		this.sessionRepository = sessionRepository;
	}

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

	@Override
	public void invalidateAllForPrincipal(String principalName) {
		if (principalName == null || principalName.isBlank()) {
			throw new IllegalArgumentException("Principal name is required");
		}
		sessionRepository.findByPrincipalName(principalName).keySet().forEach(sessionRepository::deleteById);
	}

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

	private static AuthSessionView view(IdentityPrincipal principal, UUID customerId) {
		return new AuthSessionView(principal.userId(), customerId, principal.roles(), principal.permissions(), true);
	}

	private static HttpServletRequest currentRequest() {
		ServletRequestAttributes attributes = requestAttributes();
		if (attributes == null) {
			throw new IllegalStateException("An HTTP request is required to manage an identity session");
		}
		return attributes.getRequest();
	}

	private static ServletRequestAttributes requestAttributes() {
		return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes servlet ? servlet : null;
	}
}
