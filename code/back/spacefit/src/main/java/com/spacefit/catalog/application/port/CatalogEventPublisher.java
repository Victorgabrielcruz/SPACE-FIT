package com.spacefit.catalog.application.port;

import com.spacefit.catalog.domain.product.Product;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockReservation;

public interface CatalogEventPublisher {
	void categoriesChanged(java.time.Instant changedAt);
	void categoryDeleted(java.util.UUID categoryId, java.util.UUID actorId, java.time.Instant deletedAt);
	void productCreated(Product product);
	void productActivated(Product product);
	void productDeactivated(Product product, String reason);
	void productDeleted(Product product, java.util.UUID actorId);
	void stockChanged(Stock stock, StockMovement movement);
	void stockReserved(StockReservation reservation);
	void stockReleased(StockReservation reservation, String reasonCode);
}
