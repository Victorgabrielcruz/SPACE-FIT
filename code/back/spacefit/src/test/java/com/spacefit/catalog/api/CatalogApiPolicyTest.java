package com.spacefit.catalog.api;

import com.spacefit.catalog.api.admin.AdminCategoryController;
import com.spacefit.catalog.api.admin.AdminImageController;
import com.spacefit.catalog.api.admin.AdminLabelController;
import com.spacefit.catalog.api.admin.AdminProductController;
import com.spacefit.catalog.api.admin.AdminStockController;
import com.spacefit.catalog.api.publiccatalog.PublicProductResponse;
import com.spacefit.catalog.api.publiccatalog.PublicVariantResponse;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class CatalogApiPolicyTest {

	@Test
	void everyAdministrativeOperationDeclaresAnExplicitPermission() {
		for (Class<?> controller : adminControllers()) {
			for (Method method : controller.getDeclaredMethods()) {
				if (!Modifier.isPublic(method.getModifiers())) {
					continue;
				}
				assertNotNull(method.getAnnotation(PreAuthorize.class),
						() -> controller.getSimpleName() + "." + method.getName() + " has no permission policy");
			}
		}
	}

	@Test
	void publicDtosNeverDeclareCostOrInternalState() {
		assertNoFields(PublicProductResponse.class,
				Set.of("cost", "active", "createdAt", "updatedAt", "version", "reservedQuantity"));
		assertNoFields(PublicVariantResponse.class,
				Set.of("cost", "active", "version", "reservedQuantity"));
	}

	@Test
	void restSurfaceDoesNotExposeReservationOrConsumptionCommands() {
		for (Class<?> controller : adminControllers()) {
			RequestMapping mapping = controller.getAnnotation(RequestMapping.class);
			String root = mapping == null ? "" : String.join(" ", mapping.value());
			String methods = Arrays.stream(controller.getDeclaredMethods()).map(Method::getName)
					.reduce("", (left, right) -> left + " " + right);
			String surface = (root + methods).toLowerCase(Locale.ROOT);
			assertFalse(surface.contains("reservation"));
			assertFalse(surface.contains("consume"));
		}
	}

	private static Set<Class<?>> adminControllers() {
		return Set.of(AdminCategoryController.class, AdminProductController.class, AdminImageController.class,
				AdminStockController.class, AdminLabelController.class);
	}

	private static void assertNoFields(Class<?> responseType, Set<String> forbidden) {
		Set<String> names = Arrays.stream(responseType.getRecordComponents()).map(RecordComponent::getName)
				.collect(java.util.stream.Collectors.toSet());
		forbidden.forEach(name -> assertFalse(names.contains(name),
				() -> responseType.getSimpleName() + " exposes " + name));
	}
}
