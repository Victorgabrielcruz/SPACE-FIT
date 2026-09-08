package com.spacefit.catalog;

import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.util.Arrays;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogStorefrontContractTest {

	@Test
	void contractLivesOnTheCatalogBoundaryAndAcceptsLimitAndReferenceTime() throws Exception {
		var operation = CatalogStorefrontApi.class.getMethod("getNewArrivals", int.class, Instant.class);

		assertEquals(NewArrivalsView.class, operation.getReturnType());
		assertEquals("com.spacefit.catalog", CatalogStorefrontApi.class.getPackageName());
	}

	@Test
	void publicContractContainsOnlyImmutableProjectionsWithoutEntitiesRepositoriesOrStockInternals() {
		for (Class<?> type : Set.of(NewArrivalsView.class, StorefrontProductView.class,
				StorefrontVariantView.class, StorefrontImageView.class)) {
			assertTrue(type.isRecord(), () -> type.getSimpleName() + " must remain immutable");
			for (RecordComponent component : type.getRecordComponents()) {
				String componentType = component.getGenericType().getTypeName().toLowerCase();
				assertFalse(componentType.contains(".domain."));
				assertFalse(componentType.contains(".infrastructure."));
				assertFalse(componentType.contains("repository"));
				assertFalse(componentType.contains("entity"));
			}
		}
		Set<String> forbidden = Set.of("cost", "quantity", "reservedQuantity", "availableQuantity",
				"active", "createdAt", "updatedAt", "version");
		for (Class<?> type : Set.of(StorefrontProductView.class, StorefrontVariantView.class,
				StorefrontImageView.class)) {
			Set<String> fields = Arrays.stream(type.getRecordComponents()).map(RecordComponent::getName)
					.collect(java.util.stream.Collectors.toSet());
			forbidden.forEach(name -> assertFalse(fields.contains(name),
						() -> type.getSimpleName() + " exposes " + name));
		}
	}
}
