package com.spacefit.cart.api;

import com.spacefit.cart.application.CartApplicationService;
import com.spacefit.cart.application.CartPermissions;
import com.spacefit.cart.application.model.CartView;
import com.spacefit.shared.CurrentCustomer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringJUnitConfig(CartEndpointSecurityTest.TestConfiguration.class)
@WebAppConfiguration
class CartEndpointSecurityTest {

	private final MockMvc mvc;

	@Autowired
	CartEndpointSecurityTest(WebApplicationContext context) {
		mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
	}

	@Test
	void cartRequiresManageOwnPermission() throws Exception {
		mvc.perform(get("/api/v1/cart").with(user("customer")))
				.andExpect(status().isForbidden());
		mvc.perform(get("/api/v1/cart").with(user("customer").authorities(
				new SimpleGrantedAuthority(CartPermissions.CART_MANAGE_OWN))))
				.andExpect(status().isOk());
	}

	@Test
	void everyCartEndpointDeclaresManageOwnPolicy() throws Exception {
		assertPolicy(CartController.class.getMethod("get"));
		assertPolicy(CartController.class.getMethod("add", AddCartItemRequest.class));
		assertPolicy(CartController.class.getMethod("update", UUID.class, UpdateCartItemRequest.class));
		assertPolicy(CartController.class.getMethod("remove", UUID.class));
		assertPolicy(CartController.class.getMethod("clear"));
	}

	private static void assertPolicy(Method method) {
		assertEquals(CartPermissions.HAS_CART_MANAGE_OWN,
				method.getAnnotation(PreAuthorize.class).value());
	}

	@Configuration(proxyBeanMethods = false)
	@EnableWebMvc
	@EnableWebSecurity
	@EnableMethodSecurity
	@Import(CartController.class)
	static class TestConfiguration {

		@Bean
		SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
			http.authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated());
			return http.build();
		}

		@Bean
		CartApplicationService cartApplicationService() {
			CartApplicationService service = mock(CartApplicationService.class);
			when(service.getCart(org.mockito.ArgumentMatchers.any())).thenReturn(new CartView(
					UUID.randomUUID(), List.of(), new BigDecimal("0.00"), "BRL", Instant.EPOCH, 0));
			return service;
		}

		@Bean
		CurrentCustomer currentCustomer() {
			UUID customerId = UUID.randomUUID();
			return () -> Optional.of(customerId);
		}
	}
}
