package com.spacefit.customer.api.selfservice;

import com.spacefit.customer.api.common.CustomerCorrelationId;
import com.spacefit.customer.api.common.CustomerExceptionHandler;
import com.spacefit.customer.application.CustomerNotFoundException;
import com.spacefit.customer.application.CustomerSelfService;
import com.spacefit.customer.application.model.CustomerProfileView;
import com.spacefit.customer.application.model.UpdateCustomerProfileCommand;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CustomerProfileControllerTest {

	private static final Instant NOW = Instant.parse("2026-09-02T12:00:00Z");
	private static final UUID CORRELATION_ID = UUID.fromString("27b42f85-9e02-4477-9d63-b238ac558c12");

	@Test
	void getsSafeOwnProfileWithoutAdministrativeFields() throws Exception {
		CustomerSelfService service = mock(CustomerSelfService.class);
		when(service.getOwnProfile()).thenReturn(profile());

		mvc(service).perform(get("/api/v1/customers/me"))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "no-store"))
				.andExpect(jsonPath("$.id").value(profile().id().toString()))
				.andExpect(jsonPath("$.fullName").value("Maria da Silva"))
				.andExpect(jsonPath("$.userId").doesNotExist())
				.andExpect(jsonPath("$.role").doesNotExist());
	}

	@Test
	void updatesProfileAndPropagatesCorrelationId() throws Exception {
		CustomerSelfService service = mock(CustomerSelfService.class);
		when(service.updateOwnProfile(any())).thenReturn(profile());

		mvc(service).perform(put("/api/v1/customers/me")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"fullName":"Maria da Silva","phone":"+55 11 99999-9999"}
						"""))
				.andExpect(status().isOk())
				.andExpect(header().string(CustomerCorrelationId.HEADER_NAME, CORRELATION_ID.toString()));

		ArgumentCaptor<UpdateCustomerProfileCommand> command =
				ArgumentCaptor.forClass(UpdateCustomerProfileCommand.class);
		verify(service).updateOwnProfile(command.capture());
		assertEquals(CORRELATION_ID, command.getValue().correlationId());
	}

	@Test
	void rejectsMassAssignmentAndInvalidFields() throws Exception {
		CustomerSelfService service = mock(CustomerSelfService.class);
		MockMvc mvc = mvc(service);

		mvc.perform(put("/api/v1/customers/me")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"fullName":"Maria da Silva","phone":"11999999999","active":false}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("INVALID_REQUEST"));

		mvc.perform(put("/api/v1/customers/me")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"fullName":"A","phone":"invalid"}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));

		verify(service, never()).updateOwnProfile(any());
	}

	@Test
	void mapsNotFoundAndConcurrentUpdateContracts() throws Exception {
		CustomerSelfService service = mock(CustomerSelfService.class);
		when(service.getOwnProfile()).thenThrow(CustomerNotFoundException.forCurrentUser());
		when(service.updateOwnProfile(any())).thenThrow(new OptimisticLockingFailureException("conflict"));
		MockMvc mvc = mvc(service);

		mvc.perform(get("/api/v1/customers/me"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error").value("CUSTOMER_NOT_FOUND"));

		mvc.perform(put("/api/v1/customers/me")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"fullName":"Maria da Silva","phone":"11999999999"}
						"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.error").value("CUSTOMER_CONFLICT"));
	}

	private static MockMvc mvc(CustomerSelfService service) {
		CustomerCorrelationId correlation = new CustomerCorrelationId(() -> CORRELATION_ID);
		return MockMvcBuilders.standaloneSetup(new CustomerProfileController(service, correlation))
				.setControllerAdvice(new CustomerExceptionHandler(Clock.fixed(NOW, ZoneOffset.UTC)))
				.build();
	}

	private static CustomerProfileView profile() {
		return new CustomerProfileView(UUID.fromString("8f456030-cf88-4219-8fcc-729fb50cc30e"),
				"Maria da Silva", "11999999999", true, NOW, NOW, 0);
	}
}
