package com.spacefit.catalog;

/**
 * Janela de tempo usada para selecionar os produtos exibidos na seção de lançamentos
 * (New Arrivals) da vitrine pública. A seleção aplica fallback progressivo: caso não haja
 * produtos suficientes na janela mais recente, uma janela mais ampla é utilizada, até o
 * fallback final {@link #LATEST}.
 */
public enum NewArrivalsSelectionWindow {
	/** Lançamentos dos últimos 7 dias. */
	LAST_7_DAYS("Lançamentos da Semana"),
	/** Lançamentos dos últimos 30 dias, usado como fallback quando os últimos 7 dias não têm produtos suficientes. */
	LAST_30_DAYS("Últimos Lançamentos"),
	/** Lançamentos dos últimos 90 dias, usado como fallback quando os últimos 30 dias não têm produtos suficientes. */
	LAST_90_DAYS("Últimos Lançamentos"),
	/** Fallback final: os produtos mais recentes disponíveis, sem restrição de janela de tempo. */
	LATEST("Últimos Lançamentos");

	private final String title;

	/**
	 * Associa o título exibido na vitrine à janela de seleção.
	 *
	 * @param title título apresentado na seção de lançamentos para esta janela
	 */
	NewArrivalsSelectionWindow(String title) {
		this.title = title;
	}

	/** Retorna o título exibido na vitrine para esta janela de seleção. */
	public String title() {
		return title;
	}
}
