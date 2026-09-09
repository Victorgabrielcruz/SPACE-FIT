package com.spacefit.catalog.infrastructure.config;

import com.spacefit.catalog.application.CatalogQueryService;
import com.spacefit.catalog.application.CategoryApplicationService;
import com.spacefit.catalog.application.InventoryApplicationService;
import com.spacefit.catalog.application.InventoryQueryService;
import com.spacefit.catalog.application.LabelApplicationService;
import com.spacefit.catalog.application.ProductApplicationService;
import com.spacefit.catalog.application.StockReservationApplicationService;
import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.CatalogSecurityContext;
import com.spacefit.catalog.application.port.CatalogEventIdGenerator;
import com.spacefit.catalog.application.port.CatalogEventPublisher;
import com.spacefit.catalog.application.port.CategoryRepository;
import com.spacefit.catalog.application.port.LabelRepository;
import com.spacefit.catalog.application.port.InventoryQueryRepository;
import com.spacefit.catalog.application.port.LabelSequence;
import com.spacefit.catalog.application.port.ProductRepository;
import com.spacefit.catalog.application.port.StockMovementRepository;
import com.spacefit.catalog.application.port.StockRepository;
import com.spacefit.catalog.application.port.StockReservationRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.UUID;

@Configuration(proxyBeanMethods = false)
public class CatalogInfrastructureConfiguration {

	@Bean
	CatalogIdGenerator catalogIdGenerator() {
		return UUID::randomUUID;
	}

	@Bean
	CatalogEventIdGenerator catalogEventIdGenerator() {
		return UUID::randomUUID;
	}

	@Bean
	@ConditionalOnMissingBean(Clock.class)
	Clock catalogClock() {
		return Clock.systemUTC();
	}

	@Bean
	CategoryApplicationService categoryApplicationService(CategoryRepository categories,
			ProductRepository products, CatalogIdGenerator ids, CatalogEventPublisher events,
			CatalogSecurityContext security, Clock clock) {
		return new CategoryApplicationService(categories, products, ids, events, security, clock);
	}

	@Bean
	ProductApplicationService productApplicationService(ProductRepository products,
			CategoryRepository categories, StockRepository stocks, CatalogIdGenerator ids,
			CatalogEventPublisher events, CatalogSecurityContext security, Clock clock) {
		return new ProductApplicationService(products, categories, stocks, ids, events, security, clock);
	}

	@Bean
	InventoryQueryService inventoryQueryService(InventoryQueryRepository inventory) {
		return new InventoryQueryService(inventory);
	}

	@Bean
	InventoryApplicationService inventoryApplicationService(StockRepository stocks,
			StockMovementRepository movements, CatalogIdGenerator ids,
			CatalogEventPublisher events, CatalogSecurityContext security, Clock clock) {
		return new InventoryApplicationService(stocks, movements, ids, events, security, clock);
	}

	@Bean
	StockReservationApplicationService stockReservationApplicationService(
			StockReservationRepository reservations, StockRepository stocks,
			StockMovementRepository movements, CatalogIdGenerator ids,
			CatalogEventPublisher events, Clock clock) {
		return new StockReservationApplicationService(reservations, stocks, movements, ids, events, clock);
	}

	@Bean
	LabelApplicationService labelApplicationService(LabelRepository labels, ProductRepository products,
			LabelSequence sequence, CatalogIdGenerator ids, Clock clock) {
		return new LabelApplicationService(labels, products, sequence, ids, clock);
	}

	@Bean
	CatalogQueryService catalogQueryService(ProductRepository products, StockRepository stocks,
			LabelRepository labels) {
		return new CatalogQueryService(products, stocks, labels);
	}
}
