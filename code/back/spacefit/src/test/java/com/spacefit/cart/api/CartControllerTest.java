package com.spacefit.cart.api;

import com.spacefit.cart.application.CartApplicationService;
import com.spacefit.cart.application.CartConcurrentUpdateException;
import com.spacefit.cart.application.model.CartItemView;
import com.spacefit.cart.application.model.CartView;
import com.spacefit.cart.domain.cart.CartItemNotFoundException;
import com.spacefit.shared.CurrentCustomer;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CartControllerTest {

	private static final UUID CUSTOMER_ID = UUID.fromString("8ce4407b-3c86-468c-887a-99a27a3a3eb7");
	private static final UUID CART_ID = UUID.fromString("5655cb7e-f8d4-49e0-88a8-d351c8d79bf9");
	private static final UUID ITEM_ID = UUID.fromString("f12003a8-5f91-46e7-abde-3fa18b0d725e");
	private static final UUID VARIANT_ID = UUID.fromString("032fef58-8941-4145-8ed7-ce70d8890f65");
	private static final Instant NOW = Instant.parse("2026-09-06T12:00:00Z");

	@Test
	void exposesOwnCartCrudWithCurrentCatalogPresentation() throws Exception {
		Fixtures fixtures = new Fixtures(Optional.of(CUSTOMER_ID));
		when(fixtures.carts.getCart(CUSTOMER_ID)).thenReturn(view());
		when(fixtures.carts.addItem(CUSTOMER_ID, VARIANT_ID, 2)).thenReturn(view());
		when(fixtures.carts.changeItemQuantity(CUSTOMER_ID, ITEM_ID, 3)).thenReturn(view());
		MockMvc mvc = fixtures.mvc();

		mvc.perform(get("/api/v1/cart"))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "no-store"))
				.andExpect(jsonPath("$.id").value(CART_ID.toString()))
				.andExpect(jsonPath("$.subtotal").value(39.80))
				.andExpect(jsonPath("$.items[0].imageUrl").value("https://cdn.example/item.jpg"))
				.andExpect(jsonPath("$.customerId").doesNotExist());

		mvc.perform(post("/api/v1/cart/items").contentType(MediaType.APPLICATION_JSON)
				.content("{\"productVariantId\":\"" + VARIANT_ID + "\",\"quantity\":2}"))
				.andExpect(status().isOk());
		mvc.perform(patch("/api/v1/cart/items/{itemId}", ITEM_ID).contentType(MediaType.APPLICATION_JSON)
				.content("{\"quantity\":3}"))
				.andExpect(status().isOk());
		mvc.perform(delete("/api/v1/cart/items/{itemId}", ITEM_ID))
				.andExpect(status().isNoContent());
		mvc.perform(delete("/api/v1/cart"))
				.andExpect(status().isNoContent());

		verify(fixtures.carts).removeItem(CUSTOMER_ID, ITEM_ID);
		verify(fixtures.carts).clear(CUSTOMER_ID);
	}

	@Test
	void rejectsInvalidOrMassAssignedRequestsBeforeCallingApplication() throws Exception {
		Fixtures fixtures = new Fixtures(Optional.of(CUSTOMER_ID));
		MockMvc mvc = fixtures.mvc();

		mvc.perform(post("/api/v1/cart/items").contentType(MediaType.APPLICATION_JSON)
				.content("{\"productVariantId\":\"" + VARIANT_ID
						+ "\",\"quantity\":0}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
		mvc.perform(post("/api/v1/cart/items").contentType(MediaType.APPLICATION_JSON)
				.content("{\"productVariantId\":\"" + VARIANT_ID
						+ "\",\"quantity\":1,\"customerId\":\"" + UUID.randomUUID()
						+ "\",\"unitPrice\":0.01,\"status\":\"CONVERTED\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("INVALID_REQUEST"));
		mvc.perform(patch("/api/v1/cart/items/{itemId}", ITEM_ID)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"quantity\":1,\"customerId\":\"" + UUID.randomUUID()
						+ "\",\"unitPrice\":0.01}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("INVALID_REQUEST"));
		mvc.perform(post("/api/v1/cart/items").contentType(MediaType.APPLICATION_JSON)
				.content("{\"productVariantId\":\"not-a-uuid\",\"quantity\":1}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("INVALID_REQUEST"));
		mvc.perform(patch("/api/v1/cart/items/not-a-uuid")
				.contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":1}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("INVALID_REQUEST"));

		verify(fixtures.carts, never()).addItem(any(), any(), org.mockito.ArgumentMatchers.anyInt());
		verify(fixtures.carts, never()).changeItemQuantity(any(), any(),
				org.mockito.ArgumentMatchers.anyInt());
	}

	@Test
	void responseExposesAdvisoryAvailabilityWithoutClaimingAReservation() {
		Set<String> fields = java.util.Arrays.stream(CartItemResponse.class.getRecordComponents())
				.map(java.lang.reflect.RecordComponent::getName)
				.collect(java.util.stream.Collectors.toSet());

		assertTrue(fields.containsAll(Set.of("availableQuantity", "sellable")));
		assertTrue(fields.stream().noneMatch(field -> field.toLowerCase().contains("reserv")));
	}

	@Test
	void mapsInvalidAndUnavailableCatalogQuotesToRetryableUpstreamStatuses() throws Exception {
		Fixtures invalid = new Fixtures(Optional.of(CUSTOMER_ID));
		when(invalid.carts.getCart(CUSTOMER_ID))
				.thenThrow(new com.spacefit.cart.application.CatalogQuoteMismatchException("bad quote"));
		invalid.mvc().perform(get("/api/v1/cart"))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.error").value("CATALOG_QUOTE_INVALID"));

		Fixtures unavailable = new Fixtures(Optional.of(CUSTOMER_ID));
		when(unavailable.carts.getCart(CUSTOMER_ID)).thenThrow(
				new com.spacefit.cart.application.CatalogQuoteUnavailableException(
						new IllegalStateException("down")));
		unavailable.mvc().perform(get("/api/v1/cart"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.error").value("CATALOG_UNAVAILABLE"));
	}

	@Test
	void mapsMissingSessionResourcesAndConcurrencyToStableStatuses() throws Exception {
		Fixtures unauthenticated = new Fixtures(Optional.empty());
		unauthenticated.mvc().perform(get("/api/v1/cart"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));

		Fixtures missing = new Fixtures(Optional.of(CUSTOMER_ID));
		when(missing.carts.changeItemQuantity(CUSTOMER_ID, ITEM_ID, 2))
				.thenThrow(new CartItemNotFoundException(ITEM_ID));
		missing.mvc().perform(patch("/api/v1/cart/items/{itemId}", ITEM_ID)
				.contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":2}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error").value("CART_RESOURCE_NOT_FOUND"));

		Fixtures conflict = new Fixtures(Optional.of(CUSTOMER_ID));
		when(conflict.carts.getCart(CUSTOMER_ID))
				.thenThrow(new CartConcurrentUpdateException(CART_ID, 1, 2));
		conflict.mvc().perform(get("/api/v1/cart"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.error").value("CART_CONCURRENTLY_UPDATED"));
	}

	private static CartView view() {
		return new CartView(CART_ID, List.of(new CartItemView(ITEM_ID, UUID.randomUUID(), VARIANT_ID,
				"Camiseta", "SKU-1", "https://cdn.example/item.jpg", 2, new BigDecimal("19.90"),
				new BigDecimal("39.80"), 8, true)), new BigDecimal("39.80"), "BRL", NOW, 3);
	}

	private static final class Fixtures {
		private final CartApplicationService carts = mock(CartApplicationService.class);
		private final CurrentCustomer currentCustomer = mock(CurrentCustomer.class);

		private Fixtures(Optional<UUID> customerId) {
			when(currentCustomer.findCustomerId()).thenReturn(customerId);
		}

		private MockMvc mvc() {
			return MockMvcBuilders.standaloneSetup(new CartController(carts, currentCustomer))
					.setControllerAdvice(new CartExceptionHandler(Clock.fixed(NOW, ZoneOffset.UTC)))
					.build();
		}
	}
}
