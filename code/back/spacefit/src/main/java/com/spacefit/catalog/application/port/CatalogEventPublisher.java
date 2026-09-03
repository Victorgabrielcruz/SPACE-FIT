package com.spacefit.catalog.application.port;

import com.spacefit.catalog.domain.product.Product;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.stock.StockMovement;
import com.spacefit.catalog.domain.stock.StockReservation;

public interface CatalogEventPublisher {
	void productCreated(Product product);
	void productActivated(Product product);
	void productDeactivated(Product product, String reason);
	void stockChanged(Stock stock, StockMovement movement);
	void stockReserved(StockReservation reservation);
	void stockReleased(StockReservation reservation, String reasonCode);
}
