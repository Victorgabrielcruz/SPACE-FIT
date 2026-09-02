package com.spacefit.identity.event;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;

import java.lang.reflect.Field;
import java.lang.reflect.RecordComponent;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IdentityEventPolicyTest {

	private static final Set<String> FORBIDDEN_NAME_FRAGMENTS = Set.of(
			"password", "senha", "hash", "session", "cookie", "secret", "token",
			"credential", "authorization");

	@Test
	void userRegisteredRemainsUndefinedWhileThereIsNoConsumer() {
		assertThrows(ClassNotFoundException.class,
				() -> Class.forName("com.spacefit.identity.event.UserRegisteredEvent"));
	}

	@Test
	void concreteIdentityEventsCannotDeclareSensitiveFields() throws ClassNotFoundException {
		var scanner = new ClassPathScanningCandidateComponentProvider(false);
		scanner.addIncludeFilter(new AssignableTypeFilter(IdentityEvent.class));

		for (var candidate : scanner.findCandidateComponents("com.spacefit.identity.event")) {
			Class<?> eventType = Class.forName(candidate.getBeanClassName());
			if (!eventType.isInterface()) {
				for (Field field : eventType.getDeclaredFields()) {
					assertSafeName(eventType, field.getName());
				}
				for (RecordComponent component : eventType.getRecordComponents() == null
						? new RecordComponent[0] : eventType.getRecordComponents()) {
					assertSafeName(eventType, component.getName());
				}
			}
		}
	}

	private void assertSafeName(Class<?> eventType, String fieldName) {
		String normalized = fieldName.toLowerCase(Locale.ROOT);
		assertFalse(FORBIDDEN_NAME_FRAGMENTS.stream().anyMatch(normalized::contains),
				() -> eventType.getName() + " exposes forbidden event data through field " + fieldName);
	}
}
