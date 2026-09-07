package com.spacefit.cart.domain.cart;

import com.spacefit.cart.domain.DomainValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CartQuantityTest {

	@Test
	void requiresPositiveValueWithinConfiguredLimit() {
		assertEquals(3, CartQuantity.of(3, 10).value());
		assertEquals(10, CartQuantity.of(3, 10).limit());
		assertThrows(InvalidCartQuantityException.class, () -> CartQuantity.of(0, 10));
		assertThrows(InvalidCartQuantityException.class, () -> CartQuantity.of(-1, 10));
		assertThrows(InvalidCartQuantityException.class, () -> CartQuantity.of(11, 10));
		assertThrows(DomainValidationException.class, () -> CartQuantity.of(1, 0));
	}

	@Test
	void additionUsesCurrentConfiguredLimitAndProtectsOverflow() {
		assertEquals(CartQuantity.of(5, 6), CartQuantity.of(3, 99).plus(CartQuantity.of(2, 6)));
		assertThrows(InvalidCartQuantityException.class,
				() -> CartQuantity.of(3, 99).plus(CartQuantity.of(2, 4)));
		assertThrows(InvalidCartQuantityException.class,
				() -> CartQuantity.of(Integer.MAX_VALUE, Integer.MAX_VALUE)
						.plus(CartQuantity.of(1, Integer.MAX_VALUE)));
	}
}
