package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.NewArrivalsSelectionWindow;
import com.spacefit.catalog.NewArrivalsView;

import java.util.List;

public record NewArrivalsResponse(String title, NewArrivalsSelectionWindow selectionWindow,
		List<PublicProductResponse> products) {

	public NewArrivalsResponse {
		products = List.copyOf(products);
	}

	static NewArrivalsResponse from(NewArrivalsView view) {
		return new NewArrivalsResponse(view.title(), view.selectionWindow(),
				view.products().stream().map(PublicProductResponse::from).toList());
	}
}
