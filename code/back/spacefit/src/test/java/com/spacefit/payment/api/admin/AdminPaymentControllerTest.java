package com.spacefit.payment.api.admin;

import com.spacefit.payment.PaymentProviderType;
import com.spacefit.payment.PaymentReferenceType;
import com.spacefit.payment.PaymentStatus;
import com.spacefit.payment.PaymentView;
import com.spacefit.payment.application.PaymentAdminDetail;
import com.spacefit.payment.application.PaymentAdminPage;
import com.spacefit.payment.application.PaymentAdminQueryService;
import com.spacefit.payment.domain.payment.PaymentAttemptStatus;
import com.spacefit.payment.domain.payment.PaymentMethod;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringJUnitConfig(AdminPaymentControllerTest.TestConfiguration.class)
@WebAppConfiguration
class AdminPaymentControllerTest {
	private static final UUID ID = UUID.randomUUID();
	private static final Instant NOW = Instant.parse("2026-09-13T12:00:00Z");

	@Autowired WebApplicationContext context;
	@Autowired PaymentAdminQueryService queries;

	@Test
	void adminEndpointsRequirePaymentReadAndReturnOnlySafeFields() throws Exception {
		MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
		PaymentView view = new PaymentView(ID, PaymentReferenceType.ORDER, UUID.randomUUID(),
				PaymentProviderType.FAKE, PaymentStatus.PENDING, new BigDecimal("21.00"),
				"BRL", null, NOW, NOW, 0);
		when(queries.search(any(), eq(0), eq(20)))
				.thenReturn(new PaymentAdminPage(List.of(view), 0, 20, 1, 1));
		when(queries.detail(ID)).thenReturn(Optional.of(new PaymentAdminDetail(view,
				List.of(new PaymentAdminDetail.Attempt(UUID.randomUUID(), PaymentMethod.FAKE,
						PaymentAttemptStatus.QUEUED, null, NOW, NOW)))));

		mvc.perform(get("/api/v1/admin/payments")
				.with(user("operator").authorities(new SimpleGrantedAuthority("SALE_READ"))))
				.andExpect(status().isForbidden());
		mvc.perform(get("/api/v1/admin/payments")
				.with(user("operator").authorities(new SimpleGrantedAuthority("PAYMENT_READ"))))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "no-store"))
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].paymentId").value(ID.toString()));
		mvc.perform(get("/api/v1/admin/payments/{id}", ID)
				.with(user("operator").authorities(new SimpleGrantedAuthority("PAYMENT_READ"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.attempts[0].status").value("QUEUED"))
				.andExpect(jsonPath("$.attempts[0].externalOrderId").doesNotExist())
				.andExpect(jsonPath("$.attempts[0].clientRequestId").doesNotExist());
	}

	@Test
	void missingPaymentAndInvalidDateRangeHaveStableHttpStatuses() throws Exception {
		MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
		when(queries.detail(ID)).thenReturn(Optional.empty());
		var admin = user("operator").authorities(new SimpleGrantedAuthority("PAYMENT_READ"));
		mvc.perform(get("/api/v1/admin/payments/{id}", ID).with(admin))
				.andExpect(status().isNotFound());
		mvc.perform(get("/api/v1/admin/payments")
					.param("createdFrom", "2026-09-14T00:00:00Z")
					.param("createdTo", "2026-09-13T00:00:00Z")
					.with(admin))
				.andExpect(status().isBadRequest());
	}

	@Configuration(proxyBeanMethods = false)
	@EnableWebMvc
	@EnableWebSecurity
	@EnableMethodSecurity
	@Import(AdminPaymentController.class)
	static class TestConfiguration {
		@Bean
		SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
			http.authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated());
			return http.build();
		}

		@Bean
		PaymentAdminQueryService paymentAdminQueryService() {
			return mock(PaymentAdminQueryService.class);
		}
	}
}
