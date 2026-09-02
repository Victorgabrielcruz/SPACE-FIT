package com.spacefit.customer.api;

import com.spacefit.customer.api.admin.AdminCustomerController;
import com.spacefit.customer.api.common.CustomerCorrelationId;
import com.spacefit.customer.api.selfservice.CreateAddressRequest;
import com.spacefit.customer.api.selfservice.CustomerAddressController;
import com.spacefit.customer.api.selfservice.CustomerProfileController;
import com.spacefit.customer.api.selfservice.UpdateAddressRequest;
import com.spacefit.customer.api.selfservice.UpdateCustomerProfileRequest;
import com.spacefit.customer.application.CustomerAdminService;
import com.spacefit.customer.application.CustomerPermissions;
import com.spacefit.customer.application.CustomerSelfService;
import com.spacefit.customer.application.model.AddressView;
import com.spacefit.customer.application.model.CustomerProfileView;
import com.spacefit.shared.CorrelationContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringJUnitConfig(CustomerEndpointSecurityTest.TestConfiguration.class)
@WebAppConfiguration
class CustomerEndpointSecurityTest {

	private static final UUID ID = UUID.fromString("ed614bec-e910-45bb-ab9f-f7156af56b03");
	private static final Instant NOW = Instant.parse("2026-09-02T12:00:00Z");

	private final MockMvc mvc;
	private final CustomerSelfService selfService;
	private final CustomerAdminService adminService;

	@Autowired
	CustomerEndpointSecurityTest(WebApplicationContext context, CustomerSelfService selfService,
			CustomerAdminService adminService) {
		this.mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
		this.selfService = selfService;
		this.adminService = adminService;
	}

	@Test
	void profileReadAndUpdateRequireTheirOwnPermissions() throws Exception {
		when(selfService.getOwnProfile()).thenReturn(profile());
		when(selfService.updateOwnProfile(any())).thenReturn(profile());

		mvc.perform(get("/api/v1/customers/me")
				.with(userWith(CustomerPermissions.ADDRESS_MANAGE_OWN)))
				.andExpect(status().isForbidden());
		mvc.perform(get("/api/v1/customers/me")
				.with(userWith(CustomerPermissions.CUSTOMER_READ_OWN)))
				.andExpect(status().isOk());

		String body = "{\"fullName\":\"Maria Souza\",\"phone\":null}";
		mvc.perform(put("/api/v1/customers/me").with(csrf())
				.with(userWith(CustomerPermissions.CUSTOMER_READ_OWN))
				.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isForbidden());
		mvc.perform(put("/api/v1/customers/me").with(csrf())
				.with(userWith(CustomerPermissions.CUSTOMER_UPDATE_OWN))
				.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk());
	}

	@Test
	void addressMutationRequiresManageOwnPermission() throws Exception {
		when(selfService.addAddress(any())).thenReturn(address());
		String body = """
				{"label":"Casa","recipientName":"Maria da Silva","postalCode":"01310-100",
				 "street":"Avenida Paulista","number":"1000","complement":null,
				 "neighborhood":"Bela Vista","city":"Sao Paulo","state":"SP","country":"BR",
				 "primary":true}
				""";

		mvc.perform(post("/api/v1/customers/me/addresses").with(csrf())
				.with(userWith(CustomerPermissions.CUSTOMER_READ_OWN))
				.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isForbidden());
		mvc.perform(post("/api/v1/customers/me/addresses").with(csrf())
				.with(userWith(CustomerPermissions.ADDRESS_MANAGE_OWN))
				.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated());
	}

	@Test
	void administrativeEndpointsRequireReadAllPermission() throws Exception {
		when(adminService.list(any(), any())).thenReturn(
				new com.spacefit.customer.application.model.PageResult<>(java.util.List.of(), 0, 20, 0));

		mvc.perform(get("/api/v1/admin/customers")
				.with(userWith(CustomerPermissions.CUSTOMER_READ_OWN)))
				.andExpect(status().isForbidden());
		mvc.perform(get("/api/v1/admin/customers")
				.with(userWith(CustomerPermissions.CUSTOMER_READ_ALL)))
				.andExpect(status().isOk());
	}

	@Test
	void everyCustomerControllerDeclaresTheDocumentedPolicy() throws Exception {
		assertPolicy(CustomerProfileController.class.getMethod("get"),
				CustomerPermissions.HAS_CUSTOMER_READ_OWN);
		assertPolicy(CustomerProfileController.class.getMethod("update", UpdateCustomerProfileRequest.class),
				CustomerPermissions.HAS_CUSTOMER_UPDATE_OWN);
		assertPolicy(CustomerAddressController.class.getMethod("list"),
				CustomerPermissions.HAS_CUSTOMER_READ_OWN);
		assertPolicy(CustomerAddressController.class.getMethod("get", UUID.class),
				CustomerPermissions.HAS_CUSTOMER_READ_OWN);
		assertPolicy(CustomerAddressController.class.getMethod("create", CreateAddressRequest.class),
				CustomerPermissions.HAS_ADDRESS_MANAGE_OWN);
		assertPolicy(CustomerAddressController.class.getMethod("update", UUID.class, UpdateAddressRequest.class),
				CustomerPermissions.HAS_ADDRESS_MANAGE_OWN);
		assertPolicy(CustomerAddressController.class.getMethod("setPrimary", UUID.class),
				CustomerPermissions.HAS_ADDRESS_MANAGE_OWN);
		assertPolicy(CustomerAddressController.class.getMethod("delete", UUID.class),
				CustomerPermissions.HAS_ADDRESS_MANAGE_OWN);
		assertEquals(CustomerPermissions.HAS_CUSTOMER_READ_ALL,
				AdminCustomerController.class.getAnnotation(PreAuthorize.class).value());
	}

	private static void assertPolicy(Method method, String expression) {
		assertEquals(expression, method.getAnnotation(PreAuthorize.class).value());
	}

	private static RequestPostProcessor userWith(String authority) {
		return user("customer").authorities(new SimpleGrantedAuthority(authority));
	}

	private static CustomerProfileView profile() {
		return new CustomerProfileView(ID, "Maria da Silva", null, true, NOW, NOW, 0);
	}

	private static AddressView address() {
		return new AddressView(ID, "Casa", "Maria da Silva", "01310100", "Avenida Paulista",
				"1000", null, "Bela Vista", "Sao Paulo", "SP", "BR", true, NOW, NOW);
	}

	@Configuration(proxyBeanMethods = false)
	@EnableWebMvc
	@EnableWebSecurity
	@EnableMethodSecurity
	@Import({CustomerProfileController.class, CustomerAddressController.class, AdminCustomerController.class})
	static class TestConfiguration {

		@Bean
		SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
			http.authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated());
			return http.build();
		}

		@Bean
		CustomerSelfService customerSelfService() {
			return mock(CustomerSelfService.class);
		}

		@Bean
		CustomerAdminService customerAdminService() {
			return mock(CustomerAdminService.class);
		}

		@Bean
		CorrelationContext correlationContext() {
			return () -> ID;
		}

		@Bean
		CustomerCorrelationId customerCorrelationId(CorrelationContext correlations) {
			return new CustomerCorrelationId(correlations);
		}
	}
}
