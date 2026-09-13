package com.spacefit.storefrontcontent.application;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Documenta os cenários automatizados de {@code StorefrontSecurityPolicyTest}. */
class StorefrontSecurityPolicyTest {

	/** Verifica o comportamento descrito pelo cenário {@code protectsEveryAdministrativeUseCaseWithItsSpecificPermission}. */
	@Test
	void protectsEveryAdministrativeUseCaseWithItsSpecificPermission() {
		assertPermissions(HeroApplicationService.class, Map.of(
				"createDraft", StorefrontContentPermissions.MANAGE,
				"updateDraft", StorefrontContentPermissions.MANAGE,
				"get", StorefrontContentPermissions.READ,
				"list", StorefrontContentPermissions.READ,
				"publish", StorefrontContentPermissions.PUBLISH,
				"archive", StorefrontContentPermissions.PUBLISH));
		assertPermissions(MusaFitApplicationService.class, Map.of(
				"createDraft", StorefrontContentPermissions.MANAGE,
				"updateDraft", StorefrontContentPermissions.MANAGE,
				"get", StorefrontContentPermissions.READ,
				"list", StorefrontContentPermissions.READ,
				"reorder", StorefrontContentPermissions.MANAGE,
				"publish", StorefrontContentPermissions.PUBLISH,
				"archive", StorefrontContentPermissions.PUBLISH,
				"unarchive", StorefrontContentPermissions.PUBLISH,
				"delete", StorefrontContentPermissions.MANAGE));
		assertPermissions(StorefrontHomeApplicationService.class, Map.of(
				"getStorefrontHomePreview", StorefrontContentPermissions.READ,
				"getHomeConfiguration", StorefrontContentPermissions.READ,
				"updateHomeSections", StorefrontContentPermissions.MANAGE,
				"setFeaturedCategories", StorefrontContentPermissions.MANAGE));
		assertPermissions(StorefrontMediaApplicationService.class, Map.of(
				"upload", StorefrontContentPermissions.MEDIA_MANAGE,
				"read", StorefrontContentPermissions.READ,
				"list", StorefrontContentPermissions.READ,
				"removeUnused", StorefrontContentPermissions.MEDIA_MANAGE));

		assertNull(method(StorefrontHomeApplicationService.class,
				"getPublicStorefrontHome").getAnnotation(PreAuthorize.class));
		assertNull(method(StorefrontMediaApplicationService.class,
				"readPublic").getAnnotation(PreAuthorize.class));
	}

	/** Verifica o comportamento descrito pelo cenário {@code assertPermissions}. */
	private static void assertPermissions(Class<?> type, Map<String, String> expected) {
		expected.forEach((methodName, permission) -> assertEquals(permission,
				method(type, methodName).getAnnotation(PreAuthorize.class).value(),
				() -> type.getSimpleName() + "." + methodName + " has the wrong permission"));
	}

	/** Verifica o comportamento descrito pelo cenário {@code method}. */
	private static Method method(Class<?> type, String name) {
		return java.util.Arrays.stream(type.getDeclaredMethods())
				.filter(candidate -> candidate.getName().equals(name)).findFirst().orElseThrow();
	}
}
