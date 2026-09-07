package com.spacefit.identity.infrastructure.session;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpringSessionCurrentCustomerTest {

	@AfterEach
	void clearContexts() {
		SecurityContextHolder.clearContext();
		RequestContextHolder.resetRequestAttributes();
	}

	@Test
	void exposesCustomerIdOnlyFromAnAuthenticatedRequestSession() {
		UUID customerId = UUID.randomUUID();
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.getSession().setAttribute(SpringSessionAdapter.CUSTOMER_ID_ATTRIBUTE, customerId);
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
		SpringSessionCurrentCustomer currentCustomer = new SpringSessionCurrentCustomer();

		assertTrue(currentCustomer.findCustomerId().isEmpty());

		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken("customer", null, List.of()));

		assertEquals(customerId, currentCustomer.findCustomerId().orElseThrow());
	}

	@Test
	void ignoresMissingOrUntrustedSessionCustomerValues() {
		SpringSessionCurrentCustomer currentCustomer = new SpringSessionCurrentCustomer();
		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken("customer", null, List.of()));

		assertTrue(currentCustomer.findCustomerId().isEmpty());

		MockHttpServletRequest request = new MockHttpServletRequest();
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
		assertTrue(currentCustomer.findCustomerId().isEmpty());

		request.getSession().setAttribute(SpringSessionAdapter.CUSTOMER_ID_ATTRIBUTE,
				UUID.randomUUID().toString());
		assertTrue(currentCustomer.findCustomerId().isEmpty());
	}
}
