package com.spacefit.customer.api.selfservice;

import com.spacefit.customer.api.common.CustomerCorrelationId;
import com.spacefit.customer.api.common.CustomerExceptionHandler;
import com.spacefit.customer.application.CustomerSelfService;
import com.spacefit.customer.application.model.AddAddressCommand;
import com.spacefit.customer.application.model.AddressView;
import com.spacefit.customer.application.model.UpdateAddressCommand;
import com.spacefit.customer.domain.address.AddressNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CustomerAddressControllerTest {

	private static final Instant NOW = Instant.parse("2026-09-02T12:00:00Z");
	private static final UUID ADDRESS_ID = UUID.fromString("7f72dc86-26b4-4032-bd02-2ac8cb859714");
	private static final UUID CORRELATION_ID = UUID.fromString("27b42f85-9e02-4477-9d63-b238ac558c12");

	@Test
	void exposesAddressCrudAndPrimaryEndpoints() throws Exception {
		CustomerSelfService service = mock(CustomerSelfService.class);
		when(service.listOwnAddresses()).thenReturn(List.of(address()));
		when(service.getOwnAddress(ADDRESS_ID)).thenReturn(address());
		when(service.addAddress(any())).thenReturn(address());
		when(service.updateAddress(any())).thenReturn(address());
		when(service.setPrimaryAddress(ADDRESS_ID, CORRELATION_ID)).thenReturn(address());
		MockMvc mvc = mvc(service);

		mvc.perform(get("/api/v1/customers/me/addresses"))
				.andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(ADDRESS_ID.toString()));
		mvc.perform(get("/api/v1/customers/me/addresses/{id}", ADDRESS_ID))
				.andExpect(status().isOk()).andExpect(jsonPath("$.customerId").doesNotExist());
		mvc.perform(post("/api/v1/customers/me/addresses")
				.contentType(MediaType.APPLICATION_JSON).content(createBody()))
				.andExpect(status().isCreated())
				.andExpect(header().string(CustomerCorrelationId.HEADER_NAME, CORRELATION_ID.toString()));
		mvc.perform(put("/api/v1/customers/me/addresses/{id}", ADDRESS_ID)
				.contentType(MediaType.APPLICATION_JSON).content(updateBody()))
				.andExpect(status().isOk());
		mvc.perform(patch("/api/v1/customers/me/addresses/{id}/primary", ADDRESS_ID))
				.andExpect(status().isOk()).andExpect(jsonPath("$.primary").value(true));
		mvc.perform(delete("/api/v1/customers/me/addresses/{id}", ADDRESS_ID))
				.andExpect(status().isNoContent());

		verify(service).deleteAddress(ADDRESS_ID, CORRELATION_ID);
	}

	@Test
	void mapsBodiesToCommandsWithoutAcceptingOwnershipFields() throws Exception {
		CustomerSelfService service = mock(CustomerSelfService.class);
		when(service.addAddress(any())).thenReturn(address());
		when(service.updateAddress(any())).thenReturn(address());
		MockMvc mvc = mvc(service);

		mvc.perform(post("/api/v1/customers/me/addresses")
				.contentType(MediaType.APPLICATION_JSON).content(createBody()))
				.andExpect(status().isCreated());
		ArgumentCaptor<AddAddressCommand> add = ArgumentCaptor.forClass(AddAddressCommand.class);
		verify(service).addAddress(add.capture());
		assertEquals("01310-100", add.getValue().address().postalCode());
		assertEquals(CORRELATION_ID, add.getValue().correlationId());

		mvc.perform(put("/api/v1/customers/me/addresses/{id}", ADDRESS_ID)
				.contentType(MediaType.APPLICATION_JSON).content(updateBody()))
				.andExpect(status().isOk());
		ArgumentCaptor<UpdateAddressCommand> update = ArgumentCaptor.forClass(UpdateAddressCommand.class);
		verify(service).updateAddress(update.capture());
		assertEquals(ADDRESS_ID, update.getValue().addressId());

		mvc.perform(post("/api/v1/customers/me/addresses")
				.contentType(MediaType.APPLICATION_JSON)
				.content(createBody().replace("\"primary\":true", "\"primary\":true,\"customerId\":\""
						+ UUID.randomUUID() + "\"")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("INVALID_REQUEST"));
	}

	@Test
	void validatesBrazilianAddressFieldsBeforeCallingApplication() throws Exception {
		CustomerSelfService service = mock(CustomerSelfService.class);

		mvc(service).perform(post("/api/v1/customers/me/addresses")
				.contentType(MediaType.APPLICATION_JSON)
				.content(createBody().replace("01310-100", "ABCDE-XYZ").replace("\"BR\"", "\"US\"")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
		verify(service, never()).addAddress(any());
	}

	@Test
	void hidesForeignAddressAsNotFound() throws Exception {
		CustomerSelfService service = mock(CustomerSelfService.class);
		when(service.getOwnAddress(ADDRESS_ID)).thenThrow(new AddressNotFoundException(ADDRESS_ID));

		mvc(service).perform(get("/api/v1/customers/me/addresses/{id}", ADDRESS_ID))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error").value("ADDRESS_NOT_FOUND"))
				.andExpect(jsonPath("$.customerId").doesNotExist());
	}

	private static MockMvc mvc(CustomerSelfService service) {
		CustomerCorrelationId correlation = new CustomerCorrelationId(() -> CORRELATION_ID);
		return MockMvcBuilders.standaloneSetup(new CustomerAddressController(service, correlation))
				.setControllerAdvice(new CustomerExceptionHandler(Clock.fixed(NOW, ZoneOffset.UTC)))
				.build();
	}

	private static AddressView address() {
		return new AddressView(ADDRESS_ID, "Casa", "Maria da Silva", "01310100", "Avenida Paulista",
				"1000", null, "Bela Vista", "São Paulo", "SP", "BR", true, NOW, NOW);
	}

	private static String createBody() {
		return """
				{"label":"Casa","recipientName":"Maria da Silva","postalCode":"01310-100",
				 "street":"Avenida Paulista","number":"1000","complement":null,
				 "neighborhood":"Bela Vista","city":"São Paulo","state":"SP","country":"BR","primary":true}
				""";
	}

	private static String updateBody() {
		return """
				{"label":"Casa","recipientName":"Maria da Silva","postalCode":"01310-100",
				 "street":"Avenida Paulista","number":"1000","complement":null,
				 "neighborhood":"Bela Vista","city":"São Paulo","state":"SP","country":"BR"}
				""";
	}
}
