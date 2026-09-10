package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.api.common.PageResponse;
import com.spacefit.catalog.application.CatalogQueryService;
import com.spacefit.catalog.application.ProductApplicationService;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.ProductSearchCriteria;
import com.spacefit.catalog.application.model.ProductSortField;
import com.spacefit.catalog.application.model.SortDirection;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Controller REST administrativo responsável pela gestão completa de produtos e suas variantes
 * do catálogo (busca paginada, resumo estatístico, criação, duplicação, atualização, exclusão,
 * ativação/desativação, destaque e gerenciamento de variantes), sob o path base
 * {@code /api/v1/admin}. Destinado ao painel administrativo autenticado do SpaceFit, com cada
 * operação protegida por permissões específicas verificadas via {@code @PreAuthorize}.
 */
@Validated
@RestController
@RequestMapping("/api/v1/admin")
public class AdminProductController {

	private final ProductApplicationService products;
	private final CatalogQueryService queries;

	/**
	 * @param products serviço de comandos e consultas administrativas de produtos
	 * @param queries serviço de consultas auxiliares por variante
	 */
	public AdminProductController(ProductApplicationService products, CatalogQueryService queries) {
		this.products = products;
		this.queries = queries;
	}

	/**
	 * Busca produtos de forma paginada, aplicando filtros opcionais de texto, categoria, status de
	 * ativação e destaque, além de ordenação configurável. Requer a permissão {@code CATALOG_READ}.
	 *
	 * @param query termo de busca textual opcional (nome, SKU, etc.), enviado como parâmetro de
	 *              requisição
	 * @param categoryId identificador opcional da categoria para filtrar os produtos
	 * @param active filtro opcional de status de ativação do produto
	 * @param featured filtro opcional indicando se o produto é destaque
	 * @param sortBy campo de ordenação dos resultados (padrão {@code CREATED_AT})
	 * @param sortDirection direção da ordenação, ascendente ou descendente (padrão {@code DESC})
	 * @param page número da página desejada, começando em zero (padrão {@code 0})
	 * @param size quantidade de itens por página, entre 1 e 100 (padrão {@code 20})
	 * @return página de produtos convertidos em {@link AdminProductResponse}, envolvida em
	 *         {@link PageResponse} (HTTP 200 OK)
	 */
	@GetMapping("/products")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public PageResponse<AdminProductResponse> search(@RequestParam(required = false) String query,
			@RequestParam(required = false) UUID categoryId, @RequestParam(required = false) Boolean active,
			@RequestParam(required = false) Boolean featured,
			@RequestParam(defaultValue = "CREATED_AT") ProductSortField sortBy,
			@RequestParam(defaultValue = "DESC") SortDirection sortDirection,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return PageResponse.from(products.search(new ProductSearchCriteria(query, categoryId, active, featured,
				sortBy, sortDirection),
				new PageRequest(page, size)), AdminProductResponse::from);
	}

	/**
	 * Retorna um resumo estatístico do catálogo de produtos (por exemplo, totais de produtos ativos,
	 * inativos e em destaque). Requer a permissão {@code CATALOG_READ}.
	 *
	 * @return resumo do catálogo, como {@link AdminCatalogSummaryResponse} (HTTP 200 OK)
	 */
	@GetMapping("/products/summary")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public AdminCatalogSummaryResponse summary() {
		return AdminCatalogSummaryResponse.from(products.summary());
	}

	/**
	 * Recupera os detalhes completos de um produto específico, incluindo suas variantes e imagens.
	 * Requer a permissão {@code CATALOG_READ}.
	 *
	 * @param productId identificador do produto, informado como variável de path
	 * @return dados do produto encontrado, como {@link AdminProductResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se o produto não for encontrado
	 *         (traduzido para HTTP 404 Not Found)
	 */
	@GetMapping("/products/{productId}")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public AdminProductResponse get(@PathVariable UUID productId) {
		return AdminProductResponse.from(products.get(productId));
	}

	/**
	 * Cria um novo produto no catálogo a partir dos dados informados.
	 * Requer a permissão {@code PRODUCT_CREATE}.
	 *
	 * @param request corpo da requisição com os dados necessários para criação do produto
	 * @return produto recém-criado, como {@link AdminProductResponse} (HTTP 201 Created)
	 * @throws jakarta.persistence.EntityNotFoundException se a categoria referenciada não for
	 *         encontrada (traduzido para HTTP 404 Not Found)
	 * @throws IllegalStateException se já existir um produto em conflito (por exemplo, SKU
	 *         duplicado), traduzido para HTTP 409 Conflict
	 */
	@PostMapping("/products")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('PRODUCT_CREATE')")
	public AdminProductResponse create(@Valid @RequestBody CreateProductRequest request) {
		return AdminProductResponse.from(products.create(request.toCommand()));
	}

	/**
	 * Duplica um produto existente, criando uma cópia com um novo nome opcional.
	 * Requer a permissão {@code PRODUCT_CREATE}.
	 *
	 * @param productId identificador do produto a ser duplicado, informado como variável de path
	 * @param request corpo da requisição opcional contendo o novo nome do produto duplicado; se
	 *                nulo ou o nome não informado, um nome padrão é utilizado
	 * @return novo produto criado como cópia do original, como {@link AdminProductResponse}
	 *         (HTTP 201 Created)
	 * @throws jakarta.persistence.EntityNotFoundException se o produto original não for encontrado
	 *         (traduzido para HTTP 404 Not Found)
	 */
	@PostMapping("/products/{productId}/duplicate")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('PRODUCT_CREATE')")
	public AdminProductResponse duplicate(@PathVariable UUID productId,
			@Valid @RequestBody(required = false) DuplicateProductRequest request) {
		return AdminProductResponse.from(products.duplicate(productId, request == null ? null : request.name()));
	}

	/**
	 * Remove permanentemente um produto do catálogo. Requer a permissão {@code PRODUCT_DELETE}.
	 *
	 * @param productId identificador do produto a ser removido, informado como variável de path
	 * @throws jakarta.persistence.EntityNotFoundException se o produto não for encontrado
	 *         (traduzido para HTTP 404 Not Found)
	 * @throws IllegalStateException se o produto não puder ser excluído (por exemplo, por possuir
	 *         vínculos ativos), traduzido para HTTP 409 Conflict
	 */
	@DeleteMapping("/products/{productId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasAuthority('PRODUCT_DELETE')")
	public void delete(@PathVariable UUID productId) {
		products.delete(productId);
	}

	/**
	 * Atualiza os dados de um produto existente. Requer a permissão {@code PRODUCT_UPDATE}.
	 *
	 * @param productId identificador do produto a ser atualizado, informado como variável de path
	 * @param request corpo da requisição com os novos dados do produto
	 * @return produto atualizado, como {@link AdminProductResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se o produto ou a categoria referenciada
	 *         não forem encontrados (traduzido para HTTP 404 Not Found)
	 */
	@PutMapping("/products/{productId}")
	@PreAuthorize("hasAuthority('PRODUCT_UPDATE')")
	public AdminProductResponse update(@PathVariable UUID productId,
			@Valid @RequestBody UpdateProductRequest request) {
		return AdminProductResponse.from(products.update(productId, request.toCommand()));
	}

	/**
	 * Ativa ou desativa um produto. Requer a permissão {@code PRODUCT_ACTIVATE} quando o campo
	 * {@code active} do corpo da requisição for {@code true}, ou {@code PRODUCT_DEACTIVATE} quando
	 * for {@code false}.
	 *
	 * @param productId identificador do produto, informado como variável de path
	 * @param request corpo da requisição contendo o novo status de ativação desejado
	 * @return produto com o status atualizado, como {@link AdminProductResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se o produto não for encontrado
	 *         (traduzido para HTTP 404 Not Found)
	 */
	@PatchMapping("/products/{productId}/status")
	@PreAuthorize("(T(java.lang.Boolean).TRUE.equals(#request.active) && hasAuthority('PRODUCT_ACTIVATE')) || "
			+ "(T(java.lang.Boolean).FALSE.equals(#request.active) && hasAuthority('PRODUCT_DEACTIVATE'))")
	public AdminProductResponse status(@PathVariable UUID productId,
			@Valid @RequestBody ProductStatusRequest request) {
		return AdminProductResponse.from(products.setActive(productId, request.active()));
	}

	/**
	 * Marca ou desmarca um produto como destaque (featured). Requer a permissão
	 * {@code PRODUCT_UPDATE}.
	 *
	 * @param productId identificador do produto, informado como variável de path
	 * @param request corpo da requisição contendo o novo status de destaque desejado
	 * @return produto com o status de destaque atualizado, como {@link AdminProductResponse}
	 *         (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se o produto não for encontrado
	 *         (traduzido para HTTP 404 Not Found)
	 */
	@PatchMapping("/products/{productId}/featured")
	@PreAuthorize("hasAuthority('PRODUCT_UPDATE')")
	public AdminProductResponse featured(@PathVariable UUID productId,
			@Valid @RequestBody ProductFeaturedRequest request) {
		return AdminProductResponse.from(products.setFeatured(productId, request.featured()));
	}

	/**
	 * Adiciona uma nova variante a um produto existente. Requer a permissão
	 * {@code VARIANT_MANAGE}.
	 *
	 * @param productId identificador do produto ao qual a variante será adicionada, informado
	 *                  como variável de path
	 * @param request corpo da requisição com os dados necessários para criação da variante
	 * @return variante recém-criada, como {@link AdminVariantResponse} (HTTP 201 Created)
	 * @throws jakarta.persistence.EntityNotFoundException se o produto não for encontrado
	 *         (traduzido para HTTP 404 Not Found)
	 * @throws IllegalStateException se já existir uma variante em conflito (por exemplo, SKU
	 *         duplicado), traduzido para HTTP 409 Conflict
	 */
	@PostMapping("/products/{productId}/variants")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('VARIANT_MANAGE')")
	public AdminVariantResponse addVariant(@PathVariable UUID productId,
			@Valid @RequestBody CreateVariantRequest request) {
		return AdminVariantResponse.from(products.addVariant(productId, request.toInput()));
	}

	/**
	 * Atualiza os dados de uma variante de produto existente. Requer a permissão
	 * {@code VARIANT_MANAGE}.
	 *
	 * @param variantId identificador da variante a ser atualizada, informado como variável de path
	 * @param request corpo da requisição com os novos dados da variante
	 * @return variante atualizada, como {@link AdminVariantResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se a variante não for encontrada
	 *         (traduzido para HTTP 404 Not Found)
	 */
	@PutMapping("/variants/{variantId}")
	@PreAuthorize("hasAuthority('VARIANT_MANAGE')")
	public AdminVariantResponse updateVariant(@PathVariable UUID variantId,
			@Valid @RequestBody UpdateVariantRequest request) {
		return AdminVariantResponse.from(products.updateVariant(variantId, request.toInput()));
	}

	/**
	 * Remove permanentemente uma variante de produto. Requer a permissão {@code VARIANT_MANAGE}.
	 *
	 * @param variantId identificador da variante a ser removida, informado como variável de path
	 * @throws jakarta.persistence.EntityNotFoundException se a variante não for encontrada
	 *         (traduzido para HTTP 404 Not Found)
	 * @throws IllegalStateException se a variante não puder ser excluída (por exemplo, por possuir
	 *         estoque ou vínculos ativos), traduzido para HTTP 409 Conflict
	 */
	@DeleteMapping("/variants/{variantId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasAuthority('VARIANT_MANAGE')")
	public void deleteVariant(@PathVariable UUID variantId) {
		products.removeVariant(variantId);
	}

	/**
	 * Ativa ou desativa uma variante de produto. Requer a permissão {@code VARIANT_MANAGE}.
	 *
	 * @param variantId identificador da variante, informado como variável de path
	 * @param request corpo da requisição contendo o novo status de ativação desejado
	 * @return variante com o status atualizado, como {@link AdminVariantResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se a variante não for encontrada
	 *         (traduzido para HTTP 404 Not Found)
	 */
	@PatchMapping("/variants/{variantId}/status")
	@PreAuthorize("hasAuthority('VARIANT_MANAGE')")
	public AdminVariantResponse variantStatus(@PathVariable UUID variantId,
			@Valid @RequestBody VariantStatusRequest request) {
		return AdminVariantResponse.from(products.setVariantActive(variantId, request.active()));
	}

	/**
	 * Busca uma variante de produto pelo seu SKU (código único de referência).
	 * Requer a permissão {@code CATALOG_READ}.
	 *
	 * @param sku código SKU da variante, informado como variável de path
	 * @return variante encontrada, como {@link AdminVariantResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se nenhuma variante com o SKU informado
	 *         for encontrada (traduzido para HTTP 404 Not Found)
	 */
	@GetMapping("/variants/by-sku/{sku}")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public AdminVariantResponse bySku(@PathVariable String sku) {
		return AdminVariantResponse.from(queries.findVariant(sku));
	}
}
