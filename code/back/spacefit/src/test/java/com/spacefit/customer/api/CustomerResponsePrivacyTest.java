package com.spacefit.customer.api;

import com.spacefit.customer.api.admin.CustomerAdminResponse;
import com.spacefit.customer.api.selfservice.AddressResponse;
import com.spacefit.customer.api.selfservice.CustomerProfileResponse;
import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;

class CustomerResponsePrivacyTest {

	private static final Set<String> SECURITY_DATA = Set.of(
			"password", "hash", "role", "permission", "session", "cookie", "secret", "token", "credential");

	@Test
	void selfServiceResponsesNeverExposeOwnershipOrIdentitySecurityData() {
		assertDoesNotDeclare(CustomerProfileResponse.class, Set.of("userId", "customerId"));
		assertDoesNotDeclare(AddressResponse.class, Set.of("userId", "customerId"));
		assertDoesNotDeclare(CustomerProfileResponse.class, SECURITY_DATA);
		assertDoesNotDeclare(AddressResponse.class, SECURITY_DATA);
	}

	@Test
	void administrativeResponseNeverExposesIdentityCredentialsOrAuthorizationData() {
		assertDoesNotDeclare(CustomerAdminResponse.class, SECURITY_DATA);
	}

	private static void assertDoesNotDeclare(Class<?> responseType, Set<String> forbidden) {
		for (RecordComponent component : responseType.getRecordComponents()) {
			String field = component.getName().toLowerCase(Locale.ROOT);
			assertFalse(forbidden.stream().map(value -> value.toLowerCase(Locale.ROOT))
					.anyMatch(field::contains),
					() -> responseType.getSimpleName() + " exposes forbidden field " + component.getName());
		}
	}
}
