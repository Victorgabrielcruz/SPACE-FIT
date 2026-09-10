package com.spacefit.catalog.application;

import com.spacefit.catalog.CatalogStorefrontApi;
import com.spacefit.catalog.NewArrivalsSelectionWindow;
import com.spacefit.catalog.NewArrivalsView;
import com.spacefit.catalog.StorefrontCategoryView;
import com.spacefit.catalog.StorefrontProductView;
import com.spacefit.catalog.application.port.NewArrivalsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Serviço de aplicação (fachada de vitrine/storefront) que implementa {@link CatalogStorefrontApi}
 * para o consumo de "lançamentos" (new arrivals) e dados públicos de produtos/categorias por
 * outros módulos. Coordena o port {@link NewArrivalsRepository}, aplicando um fallback de janela
 * de tempo (7, 30 e 90 dias) quando não há produtos sellable suficientes na janela mais restrita,
 * recorrendo por fim aos itens mais recentes sem limite de data. Todos os métodos públicos são
 * de leitura e executados em transações {@code readOnly}.
 */
@Service
public class NewArrivalsApplicationService implements CatalogStorefrontApi {

	public static final int MINIMUM_LIMIT = 1;
	public static final int MAXIMUM_LIMIT = 24;

	private final NewArrivalsRepository products;

	/** @param products porta de consulta otimizada dos produtos novos e vendáveis */
	public NewArrivalsApplicationService(NewArrivalsRepository products) {
		this.products = products;
	}

	/**
	 * Obtém os lançamentos (produtos vendáveis recentes) usando a menor janela de tempo (7, 30
	 * ou 90 dias) que contiver algum resultado; se nenhuma janela retornar produtos, cai para a
	 * janela {@code LATEST} sem limite inferior de data.
	 *
	 * @param limit quantidade máxima de produtos a retornar (entre {@link #MINIMUM_LIMIT} e
	 *        {@link #MAXIMUM_LIMIT})
	 * @param referenceTime instante de referência para o cálculo das janelas de tempo
	 * @return os lançamentos encontrados, incluindo a janela efetivamente utilizada
	 * @throws IllegalArgumentException se o limite estiver fora do intervalo permitido ou o
	 *         instante de referência for nulo
	 */
	@Override
	@Transactional(readOnly = true)
	public NewArrivalsView getNewArrivals(int limit, Instant referenceTime) {
		validateLimit(limit);
		Instant now = Objects.requireNonNull(referenceTime, "New arrivals reference time is required");

		for (NewArrivalsSelectionWindow window : List.of(
				NewArrivalsSelectionWindow.LAST_7_DAYS,
				NewArrivalsSelectionWindow.LAST_30_DAYS,
				NewArrivalsSelectionWindow.LAST_90_DAYS)) {
			List<StorefrontProductView> selected = products.findSellableProducts(
					now.minus(days(window), ChronoUnit.DAYS), now, limit);
			if (!selected.isEmpty()) {
				return result(window, selected);
			}
		}

		return result(NewArrivalsSelectionWindow.LATEST,
				products.findSellableProducts(null, now, limit));
	}

	/**
	 * Obtém os dados públicos de produtos vendáveis para o conjunto de identificadores
	 * informado, na data de referência dada.
	 *
	 * @param productIds identificadores de produtos a consultar
	 * @param referenceTime instante de referência para determinar vendabilidade
	 * @return lista de visões públicas de produto para os ids informados
	 * @throws IllegalArgumentException se {@code productIds} for nulo ou contiver nulos
	 */
	@Override
	@Transactional(readOnly = true)
	public List<StorefrontProductView> getPublicProductsByIds(Collection<UUID> productIds,
			Instant referenceTime) {
		return products.findSellableProductsByIds(normalizeIds(productIds),
				Objects.requireNonNull(referenceTime, "Product reference time is required"));
	}

	/**
	 * Obtém os dados públicos de categorias para o conjunto de identificadores informado.
	 *
	 * @param categoryIds identificadores de categoria a consultar
	 * @return lista de visões públicas de categoria para os ids informados
	 * @throws IllegalArgumentException se {@code categoryIds} for nulo ou contiver nulos
	 */
	@Override
	@Transactional(readOnly = true)
	public List<StorefrontCategoryView> getPublicCategoriesByIds(Collection<UUID> categoryIds) {
		return products.findPublicCategoriesByIds(normalizeIds(categoryIds));
	}

	/**
	 * Lista todas as categorias publicamente visíveis.
	 *
	 * @return lista de visões públicas de todas as categorias visíveis
	 */
	@Override
	@Transactional(readOnly = true)
	public List<StorefrontCategoryView> getPublicCategories() {
		return products.findPublicCategories();
	}

	/** Remove duplicatas e valida que a coleção de ids não é nula nem contém nulos. */
	private static List<UUID> normalizeIds(Collection<UUID> ids) {
		if (ids == null) {
			throw new IllegalArgumentException("Catalog ids are required");
		}
		if (ids.stream().anyMatch(Objects::isNull)) {
			throw new IllegalArgumentException("Catalog ids cannot contain null");
		}
		return List.copyOf(new LinkedHashSet<>(ids));
	}

	/** Constrói a visão de lançamentos com o título e a janela efetivamente utilizados. */
	private static NewArrivalsView result(NewArrivalsSelectionWindow window,
			List<StorefrontProductView> products) {
		return new NewArrivalsView(window.title(), window, products);
	}

	/** Converte a janela de seleção para a quantidade de dias correspondente. */
	private static long days(NewArrivalsSelectionWindow window) {
		return switch (window) {
			case LAST_7_DAYS -> 7;
			case LAST_30_DAYS -> 30;
			case LAST_90_DAYS -> 90;
			case LATEST -> throw new IllegalArgumentException("LATEST has no lower date boundary");
		};
	}

	/** Valida que o limite informado está dentro do intervalo permitido. */
	private static void validateLimit(int limit) {
		if (limit < MINIMUM_LIMIT || limit > MAXIMUM_LIMIT) {
			throw new IllegalArgumentException("New arrivals limit must be between 1 and 24");
		}
	}
}
