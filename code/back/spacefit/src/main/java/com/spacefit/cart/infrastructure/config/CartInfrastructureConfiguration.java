package com.spacefit.cart.infrastructure.config;

import com.spacefit.cart.application.CartApplicationService;
import com.spacefit.cart.application.port.CartIdGenerator;
import com.spacefit.cart.application.port.CartRepository;
import com.spacefit.catalog.CatalogQueryApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.UUID;

@Configuration(proxyBeanMethods = false)
public class CartInfrastructureConfiguration {

	@Bean
	CartIdGenerator cartIdGenerator() {
		return UUID::randomUUID;
	}

	@Bean
	@ConditionalOnMissingBean(Clock.class)
	Clock cartClock() {
		return Clock.systemUTC();
	}

	@Bean
	CartApplicationService cartApplicationService(CartRepository carts, CartIdGenerator ids,
			CatalogQueryApi catalog, Clock clock,
			@Value("${spacefit.cart.maximum-item-quantity:99}") int maximumItemQuantity) {
		return new CartApplicationService(carts, ids, catalog, clock, maximumItemQuantity);
	}
}
