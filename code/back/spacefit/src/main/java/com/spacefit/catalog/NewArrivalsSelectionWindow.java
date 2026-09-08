package com.spacefit.catalog;

public enum NewArrivalsSelectionWindow {
	LAST_7_DAYS("Lançamentos da Semana"),
	LAST_30_DAYS("Últimos Lançamentos"),
	LAST_90_DAYS("Últimos Lançamentos"),
	LATEST("Últimos Lançamentos");

	private final String title;

	NewArrivalsSelectionWindow(String title) {
		this.title = title;
	}

	public String title() {
		return title;
	}
}
