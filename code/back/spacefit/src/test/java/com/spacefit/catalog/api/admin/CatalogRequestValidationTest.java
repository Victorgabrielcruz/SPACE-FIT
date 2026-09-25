package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.domain.stock.StockMovementType;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.time.Instant;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogRequestValidationTest {

	private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

	@Test
	void validatesProductAndNestedVariantBoundaries() {
		CreateProductRequest request = new CreateProductRequest(null, " ", "x".repeat(10_001),
				"x".repeat(121), new BigDecimal("-1.00"), new BigDecimal("1.001"),
				List.of(new CreateVariantRequest("invalid sku", "", "", "invalid barcode!",
						new BigDecimal("-1.00"), null)));

		assertFields(request, "categoryId", "name", "description", "brand", "price", "promotionalPrice",
				"variants[0].sku", "variants[0].color", "variants[0].size", "variants[0].barcode",
				"variants[0].cost");
	}

	@Test
	void validatesInventoryRequestsWithoutAcceptingActorFromTheClient() {
		assertFields(new StockMovementRequest(null, null, null, null, 0, "x".repeat(81), null, "x".repeat(501)),
				"requestId", "expectedUpdatedAt", "productVariantId", "type", "quantity", "referenceType", "reason");
		assertFields(new StockAdjustmentRequest(null, null, null, -1, " "),
				"requestId", "expectedUpdatedAt", "productVariantId", "targetQuantity", "reason");
		assertTrue(validator.validate(new StockMovementRequest(UUID.randomUUID(), Instant.now(), UUID.randomUUID(),
				StockMovementType.ENTRY, 10, null, null, null)).isEmpty());
	}

	@Test
	void rejectsNegativeInitialVariantQuantity() {
		var request = new CreateVariantRequest("TOP-P-PRE", "Preto", "P", null,
				BigDecimal.TEN, null, -1L);

		assertFields(request, "initialQuantity");
	}

	@Test
	void omittedInitialVariantQuantityDefaultsToZero() {
		CreateVariantRequest request = new ObjectMapper().readValue("""
				{"sku":"TOP-P-PRE","color":"Preto","size":"P","cost":30.00}
				""", CreateVariantRequest.class);

		assertEquals(0L, request.initialQuantity());
		assertTrue(validator.validate(request).isEmpty());
	}

	private void assertFields(Object request, String... expectedFields) {
		Set<String> fields = validator.validate(request).stream()
				.map(violation -> violation.getPropertyPath().toString()).collect(Collectors.toSet());
		assertEquals(Set.of(expectedFields), fields);
	}
}
