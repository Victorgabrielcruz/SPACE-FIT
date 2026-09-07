package com.spacefit.identity.infrastructure.session;

import com.spacefit.shared.CurrentCustomer;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Optional;
import java.util.UUID;

@Component
final class SpringSessionCurrentCustomer implements CurrentCustomer {

	@Override
	public Optional<UUID> findCustomerId() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !authentication.isAuthenticated()
				|| authentication instanceof AnonymousAuthenticationToken) {
			return Optional.empty();
		}
		if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
			return Optional.empty();
		}
		HttpSession session = attributes.getRequest().getSession(false);
		Object customerId = session == null ? null
				: session.getAttribute(SpringSessionAdapter.CUSTOMER_ID_ATTRIBUTE);
		return customerId instanceof UUID id ? Optional.of(id) : Optional.empty();
	}
}
