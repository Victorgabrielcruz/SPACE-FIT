package com.spacefit.catalog.infrastructure.config;

import com.spacefit.catalog.application.CatalogQueryService;
import com.spacefit.catalog.application.CategoryApplicationService;
import com.spacefit.catalog.application.InventoryApplicationService;
import com.spacefit.catalog.application.InventoryQueryService;
import com.spacefit.catalog.application.LabelApplicationService;
import com.spacefit.catalog.application.ProductApplicationService;
import com.spacefit.catalog.application.StockReservationApplicationService;
import com.spacefit.catalog.application.port.CategoryRepository;
import com.spacefit.catalog.application.port.CatalogEventPublisher;
import com.spacefit.catalog.application.port.CatalogSecurityContext;
import com.spacefit.catalog.application.port.LabelRepository;
import com.spacefit.catalog.application.port.InventoryQueryRepository;
import com.spacefit.catalog.application.port.LabelSequence;
import com.spacefit.catalog.application.port.ProductRepository;
import com.spacefit.catalog.application.port.StockMovementRepository;
import com.spacefit.catalog.application.port.StockRepository;
import com.spacefit.catalog.application.port.StockReservationRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.mock;

class CatalogInfrastructureConfigurationTest {
	@Test
	void configuresUtcIdentifiersAndEveryApplicationService() {
		CatalogInfrastructureConfiguration configuration = new CatalogInfrastructureConfiguration();
		var ids = configuration.catalogIdGenerator();
		Clock clock = configuration.catalogClock();
		CategoryRepository categories = mock(CategoryRepository.class);
		ProductRepository products = mock(ProductRepository.class);
		StockRepository stocks = mock(StockRepository.class);
		StockMovementRepository movements = mock(StockMovementRepository.class);
		StockReservationRepository reservations = mock(StockReservationRepository.class);
		LabelRepository labels = mock(LabelRepository.class);
		InventoryQueryRepository inventory = mock(InventoryQueryRepository.class);
		LabelSequence sequence = mock(LabelSequence.class);
		CatalogEventPublisher events = mock(CatalogEventPublisher.class);
		CatalogSecurityContext security = mock(CatalogSecurityContext.class);

		assertEquals(ZoneOffset.UTC, clock.getZone());
		assertNotEquals(ids.generate(), ids.generate());
		assertNotEquals(configuration.catalogEventIdGenerator().generate(),
				configuration.catalogEventIdGenerator().generate());
		assertInstanceOf(CategoryApplicationService.class,
				configuration.categoryApplicationService(categories, products, ids, events, security, clock));
		assertInstanceOf(ProductApplicationService.class, configuration.productApplicationService(products, categories, stocks, ids, events, security, clock));
		assertInstanceOf(InventoryApplicationService.class, configuration.inventoryApplicationService(stocks, movements, ids, events, security, clock));
		assertInstanceOf(InventoryQueryService.class, configuration.inventoryQueryService(inventory));
		assertInstanceOf(StockReservationApplicationService.class, configuration.stockReservationApplicationService(reservations, stocks, movements, ids, events, clock));
		assertInstanceOf(LabelApplicationService.class, configuration.labelApplicationService(labels, products, sequence, ids, clock));
		assertInstanceOf(CatalogQueryService.class, configuration.catalogQueryService(products, stocks, labels));
	}
}
