package com.spacefit.customer.api.admin;

import com.spacefit.customer.api.common.CustomerExceptionHandler;
import com.spacefit.customer.application.CustomerAdminService;
import com.spacefit.customer.application.model.CustomerAdminView;
import com.spacefit.customer.application.model.PageResult;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminCustomerControllerTest {

	private static final Instant NOW = Instant.parse("2026-09-02T12:00:00Z");

	@Test
	void listsAndGetsCustomersWithoutIdentitySecurityData() throws Exception {
		CustomerAdminService service = mock(CustomerAdminService.class);
		CustomerAdminView view = customer();
		when(service.list(any(), any())).thenReturn(new PageResult<>(List.of(view), 0, 20, 1));
		when(service.get(view.id())).thenReturn(view);
		MockMvc mvc = MockMvcBuilders.standaloneSetup(new AdminCustomerController(service))
				.setControllerAdvice(new CustomerExceptionHandler(Clock.fixed(NOW, ZoneOffset.UTC))).build();

		mvc.perform(get("/api/v1/admin/customers?name=Maria&active=true&page=0&size=20"))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "no-store"))
				.andExpect(jsonPath("$.content[0].id").value(view.id().toString()))
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].passwordHash").doesNotExist())
				.andExpect(jsonPath("$.content[0].roles").doesNotExist());

		mvc.perform(get("/api/v1/admin/customers/{id}", view.id()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.userId").value(view.userId().toString()));
	}

	@Test
	void validatesAdministrativePagination() throws Exception {
		CustomerAdminService service = mock(CustomerAdminService.class);
		MockMvc mvc = MockMvcBuilders.standaloneSetup(new AdminCustomerController(service))
				.setControllerAdvice(new CustomerExceptionHandler(Clock.fixed(NOW, ZoneOffset.UTC))).build();

		mvc.perform(get("/api/v1/admin/customers?page=-1&size=101"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
	}

	private static CustomerAdminView customer() {
		return new CustomerAdminView(UUID.randomUUID(), UUID.randomUUID(), "Maria da Silva", "11999999999",
				true, NOW, NOW, 0);
	}
}
