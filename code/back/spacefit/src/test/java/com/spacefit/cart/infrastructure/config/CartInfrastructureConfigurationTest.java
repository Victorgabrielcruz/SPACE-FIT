package com.spacefit.cart.infrastructure.config;

import com.spacefit.cart.application.CartApplicationService;
import com.spacefit.cart.application.port.CartRepository;
import com.spacefit.catalog.CatalogQueryApi;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.mock;

class CartInfrastructureConfigurationTest {

	@Test
	void configuresUtcIdentifiersAndCartApplicationService() {
		CartInfrastructureConfiguration configuration = new CartInfrastructureConfiguration();
		var ids = configuration.cartIdGenerator();
		Clock clock = configuration.cartClock();

		assertEquals(ZoneOffset.UTC, clock.getZone());
		assertNotEquals(ids.generate(), ids.generate());
		assertInstanceOf(CartApplicationService.class, configuration.cartApplicationService(
				mock(CartRepository.class), ids, mock(CatalogQueryApi.class), clock, 99));
	}
}
