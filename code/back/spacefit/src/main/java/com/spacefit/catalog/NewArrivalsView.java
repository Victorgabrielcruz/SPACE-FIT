package com.spacefit.catalog;

import java.util.List;

public record NewArrivalsView(String title, NewArrivalsSelectionWindow selectionWindow,
		List<StorefrontProductView> products) {

	public NewArrivalsView {
		products = List.copyOf(products);
	}
}
