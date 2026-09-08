package com.spacefit.cart.event;

import com.spacefit.cart.CartCheckoutApi;
import com.spacefit.cart.application.CartApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CartEventPolicyTest {

	private static final Set<String> UNDEFINED_EVENTS = Set.of(
			"CartUpdatedEvent",
			"CartItemAddedEvent",
			"CartConvertedEvent",
			"CartAbandonedEvent");

	@Test
	void cartEventsRemainUndefinedWhileThereAreNoConsumers() {
		for (String event : UNDEFINED_EVENTS) {
			assertThrows(ClassNotFoundException.class,
					() -> Class.forName("com.spacefit.cart.event." + event));
		}
	}

	@Test
	void checkoutConversionRemainsSynchronousAndTransactional() throws NoSuchMethodException {
		var contract = CartCheckoutApi.class.getMethod(
				"convertSelection", UUID.class, UUID.class, long.class, UUID.class, Collection.class);
		var implementation = CartApplicationService.class.getMethod(
				"convertSelection", UUID.class, UUID.class, long.class, UUID.class, Collection.class);

		assertEquals(void.class, contract.getReturnType());
		assertArrayEquals(new Class<?>[] {UUID.class, UUID.class, long.class, UUID.class, Collection.class},
				contract.getParameterTypes());
		assertNotNull(implementation.getAnnotation(Transactional.class));
		assertThrows(NoSuchMethodException.class, () -> CartCheckoutApi.class.getMethod(
				"markConverted", UUID.class, long.class, UUID.class));
	}

	@Test
	void cartApplicationHasNoMessagingOrEventPublisherDependency() {
		Stream<Class<?>> dependencyTypes = Stream.concat(
				Arrays.stream(CartApplicationService.class.getDeclaredFields()).map(Field::getType),
				Arrays.stream(CartApplicationService.class.getDeclaredConstructors())
						.flatMap(constructor -> Arrays.stream(constructor.getParameterTypes())));

		assertFalse(dependencyTypes.map(Class::getName).anyMatch(CartEventPolicyTest::isPublisherDependency));
	}

	private static boolean isPublisherDependency(String typeName) {
		return typeName.contains(".messaging.")
				|| typeName.endsWith("EventPublisher")
				|| typeName.endsWith("ApplicationEventPublisher");
	}
}
