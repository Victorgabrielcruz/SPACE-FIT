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

/** Registra as implementações de infraestrutura necessárias ao módulo Cart. */
@Configuration(proxyBeanMethods = false)
public class CartInfrastructureConfiguration {

	/** @return gerador de UUIDs usado por carrinhos e itens */
	@Bean
	CartIdGenerator cartIdGenerator() {
		return UUID::randomUUID;
	}

	/** @return relógio UTC padrão, salvo quando a aplicação fornece outro */
	@Bean
	@ConditionalOnMissingBean(Clock.class)
	Clock cartClock() {
		return Clock.systemUTC();
	}

	/**
	 * Monta o serviço de aplicação com suas portas e configuração de quantidade.
	 *
	 * @param carts repositório do módulo
	 * @param ids gerador de identificadores
	 * @param catalog fronteira pública do Catalog
	 * @param clock relógio da aplicação
	 * @param maximumItemQuantity máximo de unidades por item
	 * @return serviço de aplicação configurado
	 */
	@Bean
	CartApplicationService cartApplicationService(CartRepository carts, CartIdGenerator ids,
			CatalogQueryApi catalog, Clock clock,
			@Value("${spacefit.cart.maximum-item-quantity:99}") int maximumItemQuantity) {
		return new CartApplicationService(carts, ids, catalog, clock, maximumItemQuantity);
	}
}
