package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.CatalogStorefrontApi;
import com.spacefit.catalog.api.common.PageResponse;
import com.spacefit.catalog.application.CatalogResourceNotFoundException;
import com.spacefit.catalog.application.CategoryApplicationService;
import com.spacefit.catalog.application.ProductApplicationService;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.ProductView;
import com.spacefit.catalog.domain.DomainValidationException;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.time.Clock;
import java.util.UUID;

/**
 * Controller REST público que expõe endpoints de consulta ao catálogo (categorias
 * e produtos), destinado à vitrine (storefront) sem exigir autenticação. Retorna
 * apenas dados públicos: categorias visíveis, produtos ativos, sem custo interno
 * nem estoque reservado.
 */
@Validated
@RestController
@RequestMapping("/api/v1")
public class PublicCatalogController {

	private final CategoryApplicationService categories;
	private final ProductApplicationService products;
	private final CatalogStorefrontApi storefront;
	private final Clock clock;

	/**
	 * @param categories serviço de leitura de categorias
	 * @param products serviço de leitura de produtos
	 * @param storefront API de vitrine e lançamentos
	 * @param clock relógio usado para delimitar consultas temporais
	 */
	public PublicCatalogController(CategoryApplicationService categories, ProductApplicationService products,
			CatalogStorefrontApi storefront, Clock clock) {
		this.categories = categories;
		this.products = products;
		this.storefront = storefront;
		this.clock = clock;
	}

	/**
	 * Lista todas as categorias públicas (visíveis) do catálogo.
	 *
	 * @return lista de categorias públicas
	 */
	@GetMapping("/categories")
	public List<PublicCategoryResponse> categories() {
		return categories.list(true).stream().map(PublicCategoryResponse::from).toList();
	}

	/**
	 * Retorna categorias e cores que possuem produtos disponíveis na vitrine.
	 *
	 * @return facetas dinâmicas do catálogo público
	 */
	@GetMapping("/products/facets")
	public ResponseEntity<PublicCatalogFacetsResponse> facets() {
		var categoryViews = categories.list(true);
		var categoryResponses = categoryViews.stream().map(PublicCategoryResponse::from).toList();
		var categoryIds = categoryViews.stream().map(view -> view.id()).toList();
		var colorResponses = products.getPublicColorFacets(categoryIds).stream()
				.map(PublicCatalogFacetsResponse.PublicColorFacetResponse::from).toList();
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(new PublicCatalogFacetsResponse(categoryResponses, colorResponses));
	}

	/**
	 * Retorna a árvore hierárquica de categorias públicas (visíveis) do catálogo.
	 *
	 * @return lista de nós raiz da árvore de categorias públicas, com seus descendentes
	 */
	@GetMapping("/categories/tree")
	public List<PublicCategoryTreeResponse> categoryTree() {
		return categories.tree(true).stream().map(PublicCategoryTreeResponse::from).toList();
	}

	/**
	 * Retorna os dados públicos de uma categoria específica.
	 *
	 * @param categoryId identificador da categoria
	 * @return a categoria pública correspondente
	 * @throws CatalogResourceNotFoundException se a categoria não existir ou não estiver
	 *         publicamente visível, resultando em resposta {@code 404 Not Found}
	 */
	@GetMapping("/categories/{categoryId}")
	public PublicCategoryResponse category(@PathVariable UUID categoryId) {
		var category = categories.get(categoryId);
		if (!category.publiclyVisible()) {
			throw new CatalogResourceNotFoundException("Category", categoryId);
		}
		return PublicCategoryResponse.from(category);
	}

	/**
	 * Pesquisa produtos ativos do catálogo, com suporte a filtro textual, por
	 * categoria, por destaque e paginação.
	 *
	 * @param query termo de busca textual, ou {@code null} para não filtrar por texto
	 * @param categoryId identificador da categoria para filtrar, ou {@code null} para
	 *         não filtrar por categoria
	 * @param featured filtra apenas produtos em destaque quando {@code true}, ou
	 *         {@code null} para não filtrar por destaque
	 * @param page número da página desejada (indexado a partir de zero)
	 * @param size quantidade máxima de itens por página
	 * @return resposta HTTP 200 contendo a página de produtos públicos encontrados,
	 *         sem cabeçalhos de cache ({@code Cache-Control: no-store})
	 */
	@GetMapping("/products")
	public ResponseEntity<PageResponse<PublicProductResponse>> products(
			@RequestParam(required = false) String query,
			@RequestParam(required = false) UUID categoryId,
			@RequestParam(required = false) Boolean featured,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		var result = products.searchPublic(query, categoryId, featured, new PageRequest(page, size));
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(PageResponse.from(result, PublicProductResponse::from));
	}

	/**
	 * Retorna a seleção de novidades (produtos recém-chegados) para exibição na
	 * vitrine.
	 *
	 * @param limit quantidade máxima de produtos a retornar, entre 1 e 24
	 * @return resposta HTTP 200 contendo a seleção de novidades, sem cabeçalhos de
	 *         cache ({@code Cache-Control: no-store})
	 * @throws DomainValidationException se {@code limit} estiver fora do intervalo
	 *         permitido (1 a 24), resultando em resposta {@code 400 Bad Request}
	 */
	@GetMapping("/products/new-arrivals")
	public ResponseEntity<NewArrivalsResponse> newArrivals(
			@RequestParam(defaultValue = "8") @Min(1) @Max(24) int limit) {
		if (limit < 1 || limit > 24) {
			throw new DomainValidationException("New arrivals limit must be between 1 and 24");
		}
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(NewArrivalsResponse.from(storefront.getNewArrivals(limit, clock.instant())));
	}

	/**
	 * Retorna os dados públicos de um produto específico.
	 *
	 * @param productId identificador do produto
	 * @return resposta HTTP 200 contendo o produto público correspondente, sem
	 *         cabeçalhos de cache ({@code Cache-Control: no-store})
	 * @throws CatalogResourceNotFoundException se o produto não existir ou não
	 *         estiver ativo, resultando em resposta {@code 404 Not Found}
	 */
	@GetMapping("/products/{productId}")
	public ResponseEntity<PublicProductResponse> product(@PathVariable UUID productId) {
		ProductView product = products.getPublic(productId);
		if (!product.active()) {
			throw new CatalogResourceNotFoundException("Product", productId);
		}
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(
				PublicProductResponse.from(product, products.getPublicAvailableQuantities(productId)));
	}
}
