package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.CreateProductCommand;
import com.spacefit.catalog.application.model.CatalogSummaryView;
import com.spacefit.catalog.application.model.ImageView;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.PageResult;
import com.spacefit.catalog.application.model.CatalogColorCount;
import com.spacefit.catalog.application.model.ProductSearchCriteria;
import com.spacefit.catalog.application.model.ProductView;
import com.spacefit.catalog.application.model.UpdateProductCommand;
import com.spacefit.catalog.application.model.VariantInput;
import com.spacefit.catalog.application.model.VariantView;
import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.CatalogEventPublisher;
import com.spacefit.catalog.application.port.CategoryRepository;
import com.spacefit.catalog.application.port.ProductRepository;
import com.spacefit.catalog.application.port.CatalogSecurityContext;
import com.spacefit.catalog.application.port.StockRepository;
import com.spacefit.catalog.domain.category.Category;
import com.spacefit.catalog.domain.product.Product;
import com.spacefit.catalog.domain.product.ProductImage;
import com.spacefit.catalog.domain.product.ProductVariant;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.CatalogConflictException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Serviço de aplicação (caso de uso) responsável pelo CRUD, status (ativar/desativar/featured),
 * variantes e imagens de produtos do módulo {@code catalog}. Coordena os ports
 * {@link ProductRepository} (persistência de produtos e suas variantes/imagens),
 * {@link CategoryRepository} (validação da categoria associada), {@link StockRepository}
 * (criação do estoque inicial zerado de cada variante), {@link CatalogIdGenerator},
 * {@link CatalogEventPublisher} e {@link CatalogSecurityContext} (ator autenticado e
 * auditoria). Cada operação de mutação é executada em uma única transação
 * ({@code @Transactional}), garantindo atomicidade entre a persistência do produto/variante e a
 * publicação dos eventos e registros de auditoria correspondentes.
 */
public class ProductApplicationService {

	private final ProductRepository products;
	private final CategoryRepository categories;
	private final StockRepository stocks;
	private final CatalogIdGenerator ids;
	private final CatalogEventPublisher events;
	private final CatalogSecurityContext security;
	private final Clock clock;

	/**
	 * @param products repositório de produtos
	 * @param categories repositório de categorias
	 * @param stocks repositório de estoques das variantes
	 * @param ids gerador de identificadores do catálogo
	 * @param events publicador de eventos do catálogo
	 * @param security contexto de autorização e auditoria
	 * @param clock relógio usado nas mutações
	 */
	public ProductApplicationService(ProductRepository products, CategoryRepository categories,
			StockRepository stocks, CatalogIdGenerator ids, CatalogEventPublisher events,
			CatalogSecurityContext security, Clock clock) {
		this.products = products;
		this.categories = categories;
		this.stocks = stocks;
		this.ids = ids;
		this.events = events;
		this.security = security;
		this.clock = clock;
	}

	/**
	 * Cria um novo produto com ao menos uma variante, com o estoque de cada variante
	 * inicializado zerado. Executado em uma única transação, garantindo que a criação do
	 * produto, das variantes e dos registros de estoque sejam atômicas.
	 *
	 * @param command dados do produto e de suas variantes a criar
	 * @return a visão do produto criado, incluindo suas variantes
	 * @throws CatalogResourceNotFoundException se a categoria informada não existir
	 * @throws DuplicateCatalogValueException se o SKU ou código de barras de alguma variante
	 *         já estiver registrado
	 * @throws com.spacefit.catalog.domain.DomainValidationException se os dados informados
	 *         forem inválidos
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_PRODUCT_CREATE)
	public ProductView create(CreateProductCommand command) {
		Objects.requireNonNull(command, "Create product command is required");
		Category category = category(command.categoryId());
		UUID productId = ids.generate();
		List<ProductVariant> variants = createVariants(productId, command.variants());
		Instant now = clock.instant();
		Product product = Product.create(productId, category, command.name(), command.description(),
				command.brand(), command.price(), command.promotionalPrice(), command.tags(), variants, now);
		Product saved = products.save(product);
		List<VariantInput> inputs = command.variants();
		stocks.saveAll(java.util.stream.IntStream.range(0, variants.size())
				.mapToObj(index -> Stock.create(ids.generate(), variants.get(index).id(),
						inputs.get(index).initialQuantity(), now)).toList());
		events.productCreated(saved);
		return ProductView.from(saved);
	}

	/**
	 * Atualiza os dados de um produto existente, registrando auditoria quando o preço muda.
	 * Executado em uma única transação.
	 *
	 * @param productId identificador do produto a atualizar
	 * @param command novos dados do produto
	 * @return a visão do produto atualizado
	 * @throws CatalogResourceNotFoundException se o produto ou a nova categoria não existirem
	 * @throws com.spacefit.catalog.domain.DomainValidationException se os dados informados
	 *         forem inválidos
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_PRODUCT_UPDATE)
	public ProductView update(UUID productId, UpdateProductCommand command) {
		Objects.requireNonNull(command, "Update product command is required");
		Product product = productForUpdate(productId);
		BigDecimal previousPrice = product.price();
		product.update(category(command.categoryId()), command.name(), command.description(), command.brand(),
				command.price(), command.promotionalPrice(), command.tags(), clock.instant());
		Product saved = products.save(product);
		if (previousPrice.compareTo(saved.price()) != 0) {
			security.audit("PRODUCT_PRICE_CHANGED", "PRODUCT", saved.id(), java.util.Map.of(
					"previousPrice", previousPrice.toPlainString(),
					"newPrice", saved.price().toPlainString(),
					"productId", saved.id().toString()));
		}
		return ProductView.from(saved);
	}

	/**
	 * Ativa ou desativa um produto, publicando o evento correspondente e registrando auditoria
	 * ao desativar. Executado em uma única transação.
	 *
	 * @param productId identificador do produto
	 * @param active {@code true} para ativar, {@code false} para desativar
	 * @return a visão do produto após a mudança de status
	 * @throws CatalogResourceNotFoundException se o produto não existir
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_PRODUCT_STATUS_PERMISSION)
	public ProductView setActive(UUID productId, boolean active) {
		Product product = productForUpdate(productId);
		boolean previouslyActive = product.active();
		if (active) {
			product.activate(clock.instant());
		} else {
			product.deactivate(clock.instant());
		}
		Product saved = products.save(product);
		if (previouslyActive != saved.active()) {
			if (saved.active()) events.productActivated(saved);
			else {
				events.productDeactivated(saved, "ADMIN_REQUEST");
				security.audit("PRODUCT_DEACTIVATED", "PRODUCT", saved.id(), java.util.Map.of(
						"reason", "ADMIN_REQUEST", "productId", saved.id().toString()));
			}
		}
		return ProductView.from(saved);
	}

	/**
	 * Marca ou desmarca um produto como destaque (featured) na vitrine.
	 *
	 * @param productId identificador do produto
	 * @param featured {@code true} para marcar como destaque, {@code false} para desmarcar
	 * @return a visão do produto após a mudança
	 * @throws CatalogResourceNotFoundException se o produto não existir
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_PRODUCT_UPDATE)
	public ProductView setFeatured(UUID productId, boolean featured) {
		Product product = productForUpdate(productId);
		product.setFeatured(featured, clock.instant());
		return ProductView.from(products.save(product));
	}

	/**
	 * Adiciona uma nova variante a um produto existente, criando seu registro de estoque
	 * inicial informado. Executado em uma única transação, garantindo que a adição da variante e
	 * a criação do estoque sejam atômicas.
	 *
	 * @param productId identificador do produto
	 * @param input dados da nova variante
	 * @return a visão da variante criada
	 * @throws CatalogResourceNotFoundException se o produto não existir
	 * @throws DuplicateCatalogValueException se o SKU ou código de barras já estiver
	 *         registrado
	 * @throws com.spacefit.catalog.domain.DomainValidationException se os dados informados
	 *         forem inválidos
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_VARIANT_MANAGE)
	public VariantView addVariant(UUID productId, VariantInput input) {
		Objects.requireNonNull(input, "Variant input is required");
		Product product = productForUpdate(productId);
		validateUniqueVariantValues(input, null);
		ProductVariant variant = createVariant(productId, input);
		Instant now = clock.instant();
		product.addVariant(variant, now);
		products.save(product);
		stocks.save(Stock.create(ids.generate(), variant.id(), input.initialQuantity(), now));
		return VariantView.from(variant);
	}

	/**
	 * Atualiza os dados de uma variante existente.
	 *
	 * @param variantId identificador da variante a atualizar
	 * @param input novos dados da variante
	 * @return a visão da variante atualizada
	 * @throws CatalogResourceNotFoundException se a variante não existir
	 * @throws DuplicateCatalogValueException se o novo SKU ou código de barras já estiver
	 *         registrado em outra variante
	 * @throws com.spacefit.catalog.domain.DomainValidationException se os dados informados
	 *         forem inválidos
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_VARIANT_MANAGE)
	public VariantView updateVariant(UUID variantId, VariantInput input) {
		Objects.requireNonNull(input, "Variant input is required");
		Product product = productByVariantForUpdate(variantId);
		ProductVariant variant = product.variant(variantId);
		validateUniqueVariantValues(input, variantId);
		variant.update(input.sku(), input.color(), input.size(), input.barcode(), input.cost(), input.price());
		products.save(product);
		return VariantView.from(variant);
	}

	/**
	 * Ativa ou desativa uma variante de produto.
	 *
	 * @param variantId identificador da variante
	 * @param active {@code true} para ativar, {@code false} para desativar
	 * @return a visão da variante após a mudança de status
	 * @throws CatalogResourceNotFoundException se a variante não existir
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_VARIANT_MANAGE)
	public VariantView setVariantActive(UUID variantId, boolean active) {
		Product product = productByVariantForUpdate(variantId);
		if (active) {
			product.activateVariant(variantId, clock.instant());
		} else {
			product.deactivateVariant(variantId, clock.instant());
		}
		products.save(product);
		return VariantView.from(product.variant(variantId));
	}

	/**
	 * Remove uma variante de um produto, limpando a marca de variante primária quando
	 * necessário, e registra auditoria da remoção. Executado em uma única transação.
	 *
	 * @param variantId identificador da variante a remover
	 * @throws CatalogResourceNotFoundException se a variante não existir
	 * @throws com.spacefit.catalog.domain.DomainValidationException se a remoção deixar o
	 *         produto sem nenhuma variante
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_VARIANT_MANAGE)
	public void removeVariant(UUID variantId) {
		Product product = productByVariantForUpdate(variantId);
		boolean primary = product.variant(variantId).primary();
		if (primary) {
			products.clearPrimaryVariant(variantId);
		}
		product.removeVariant(variantId, clock.instant());
		products.save(product);
		security.audit("PRODUCT_VARIANT_DELETED", "PRODUCT_VARIANT", variantId,
				java.util.Map.of("productId", product.id().toString()));
	}

	/**
	 * Exclui um produto, publica o evento de exclusão e registra auditoria. Executado em uma
	 * única transação.
	 *
	 * @param productId identificador do produto a excluir
	 * @throws CatalogResourceNotFoundException se o produto não existir
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_PRODUCT_DELETE)
	public void delete(UUID productId) {
		Product product = productForUpdate(productId);
		UUID actorId = security.requireActorId();
		products.delete(product);
		events.productDeleted(product, actorId);
		security.audit("PRODUCT_DELETED", "PRODUCT", productId,
				java.util.Map.of("productName", product.name()));
	}

	/**
	 * Duplica um produto existente e todas as suas variantes (gerando SKUs únicos com sufixo
	 * "-COPY"), criando o novo produto já desativado e com estoque zerado. Executado em uma
	 * única transação, garantindo que a criação do produto duplicado e de seus estoques sejam
	 * atômicas.
	 *
	 * @param sourceProductId identificador do produto de origem a duplicar
	 * @param requestedName nome desejado para a cópia, ou {@code null}/vazio para usar um nome
	 *        derivado automaticamente do original
	 * @return a visão do produto duplicado
	 * @throws CatalogResourceNotFoundException se o produto de origem não existir
	 * @throws com.spacefit.catalog.domain.CatalogConflictException se não for possível gerar um
	 *         SKU único para alguma variante duplicada
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_PRODUCT_CREATE)
	public ProductView duplicate(UUID sourceProductId, String requestedName) {
		Product source = product(sourceProductId);
		UUID productId = ids.generate();
		Set<String> reservedSkus = new HashSet<>();
		List<ProductVariant> variants = source.variants().stream().map(variant -> ProductVariant.create(
				ids.generate(), productId, nextCopySku(variant.sku(), reservedSkus), variant.color(), variant.size(),
				null, variant.cost(), variant.price())).toList();
		Instant now = clock.instant();
		String name = requestedName == null || requestedName.isBlank() ? copyName(source.name()) : requestedName;
		Product duplicate = Product.create(productId, source.category(), name, source.description(), source.brand(),
				source.price(), source.promotionalPrice(), source.tags(), variants, now);
		duplicate.deactivate(now);
		Product saved = products.save(duplicate);
		stocks.saveAll(variants.stream().map(variant -> Stock.create(ids.generate(), variant.id(), now)).toList());
		events.productCreated(saved);
		security.audit("PRODUCT_DUPLICATED", "PRODUCT", saved.id(),
				java.util.Map.of("sourceProductId", sourceProductId.toString()));
		return ProductView.from(saved);
	}

	/**
	 * Adiciona uma imagem a um produto, na posição informada.
	 *
	 * @param productId identificador do produto
	 * @param url URL da imagem já armazenada
	 * @param position posição desejada da imagem na lista de imagens do produto
	 * @return a visão da imagem criada
	 * @throws CatalogResourceNotFoundException se o produto não existir
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_IMAGE_MANAGE)
	public ImageView addImage(UUID productId, String url, int position) {
		Product product = productForUpdate(productId);
		ProductImage image = ProductImage.create(ids.generate(), productId, url, position);
		product.addImage(image, clock.instant());
		products.save(product);
		return ImageView.from(image);
	}

	/**
	 * Atualiza a URL de uma imagem existente de um produto.
	 *
	 * @param productId identificador do produto
	 * @param imageId identificador da imagem
	 * @param url nova URL da imagem
	 * @return a visão da imagem atualizada
	 * @throws CatalogResourceNotFoundException se o produto ou a imagem não existirem
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_IMAGE_MANAGE)
	public ImageView updateImage(UUID productId, UUID imageId, String url) {
		Product product = productForUpdate(productId);
		product.updateImage(imageId, url, clock.instant());
		products.save(product);
		return ImageView.from(product.image(imageId));
	}

	/**
	 * Reordena as imagens de um produto de acordo com a ordem informada.
	 *
	 * @param productId identificador do produto
	 * @param orderedImageIds lista com todos os identificadores das imagens, na nova ordem
	 * @return lista de visões das imagens na nova ordem aplicada
	 * @throws CatalogResourceNotFoundException se o produto não existir
	 * @throws com.spacefit.catalog.domain.DomainValidationException se a lista informada não
	 *         corresponder exatamente ao conjunto de imagens do produto
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_IMAGE_MANAGE)
	public List<ImageView> reorderImages(UUID productId, List<UUID> orderedImageIds) {
		Product product = productForUpdate(productId);
		product.reorderImages(orderedImageIds, clock.instant());
		products.save(product);
		return product.images().stream().map(ImageView::from).toList();
	}

	/**
	 * Define qual imagem de um produto é a primária (destacada).
	 *
	 * @param productId identificador do produto
	 * @param imageId identificador da imagem a tornar primária
	 * @return a visão da imagem definida como primária
	 * @throws CatalogResourceNotFoundException se o produto ou a imagem não existirem
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_IMAGE_MANAGE)
	public ImageView setPrimaryImage(UUID productId, UUID imageId) {
		Product product = productForUpdate(productId);
		product.setPrimaryImage(imageId, clock.instant());
		products.save(product);
		return ImageView.from(product.image(imageId));
	}

	/**
	 * Remove uma imagem de um produto.
	 *
	 * @param productId identificador do produto
	 * @param imageId identificador da imagem a remover
	 * @throws CatalogResourceNotFoundException se o produto ou a imagem não existirem
	 */
	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_IMAGE_MANAGE)
	public void removeImage(UUID productId, UUID imageId) {
		Product product = productForUpdate(productId);
		product.removeImage(imageId, clock.instant());
		products.save(product);
	}

	/**
	 * Consulta um produto pelo identificador.
	 *
	 * @param productId identificador do produto
	 * @return a visão do produto encontrado
	 * @throws CatalogResourceNotFoundException se o produto não existir
	 */
	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_CATALOG_READ)
	public ProductView get(UUID productId) {
		return ProductView.from(product(productId));
	}

	/**
	 * Consulta pública usada pela storefront, sem exigir uma sessão administrativa.
	 * Produtos inativos continuam ocultos e são tratados como inexistentes.
	 *
	 * @param productId identificador do produto
	 * @return visão pública de um produto ativo
	 */
	@Transactional(readOnly = true)
	public ProductView getPublic(UUID productId) {
		ProductView view = ProductView.from(product(productId));
		if (!view.active()) throw new CatalogResourceNotFoundException("Product", productId);
		return view;
	}

	/** Retorna somente o saldo disponível das variantes públicas de um produto. */
	@Transactional(readOnly = true)
	public Map<UUID, Long> getPublicAvailableQuantities(UUID productId) {
		Product product = product(productId);
		if (!product.active()) throw new CatalogResourceNotFoundException("Product", productId);
		List<UUID> variantIds = product.variants().stream().filter(ProductVariant::active)
				.map(ProductVariant::id).toList();
		Map<UUID, Long> available = new LinkedHashMap<>();
		variantIds.forEach(id -> available.put(id, 0L));
		stocks.findByVariantIds(variantIds).forEach(stock ->
				available.put(stock.productVariantId(), Math.max(0, stock.availableQuantity())));
		return Map.copyOf(available);
	}

	/**
	 * Pesquisa produtos de acordo com os critérios e paginação informados.
	 *
	 * @param criteria critérios de busca de produtos
	 * @param pageRequest parâmetros de paginação
	 * @return página de visões de produto
	 */
	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_CATALOG_READ)
	public PageResult<ProductView> search(ProductSearchCriteria criteria, PageRequest pageRequest) {
		return searchProducts(criteria, pageRequest);
	}

	/**
	 * Pesquisa a vitrine pública sem depender de permissões administrativas. O status ativo é
	 * imposto internamente para impedir que produtos não publicados sejam expostos.
	 *
	 * @param query termo livre de busca
	 * @param categoryId categoria opcional
	 * @param featured filtro opcional de destaque
	 * @param pageRequest parâmetros de paginação
	 * @return página contendo somente produtos ativos
	 */
	@Transactional(readOnly = true)
	public PageResult<ProductView> searchPublic(String query, UUID categoryId, Boolean featured,
			PageRequest pageRequest) {
		return searchProducts(new ProductSearchCriteria(query, categoryId, true, featured), pageRequest);
	}

	/**
	 * Lista as cores realmente disponíveis na vitrine para as categorias públicas informadas.
	 *
	 * @param categoryIds identificadores das categorias públicas
	 * @return cores com quantidade de produtos publicados
	 */
	@Transactional(readOnly = true)
	public List<CatalogColorCount> getPublicColorFacets(Collection<UUID> categoryIds) {
		return products.countActiveColorsByCategoryIds(categoryIds);
	}

	private PageResult<ProductView> searchProducts(ProductSearchCriteria criteria, PageRequest pageRequest) {
		PageResult<Product> result = products.search(criteria, pageRequest);
		return new PageResult<>(result.content().stream().map(ProductView::from).toList(),
				result.page(), result.size(), result.totalElements());
	}

	/**
	 * Obtém o resumo agregado do catálogo de produtos referente ao mês corrente.
	 *
	 * @return o resumo agregado do catálogo
	 */
	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_CATALOG_READ)
	public CatalogSummaryView summary() {
		Instant monthStart = YearMonth.now(clock).atDay(1).atStartOfDay(clock.getZone()).toInstant();
		return products.summary(monthStart);
	}

	/** Cria as variantes de um novo produto, validando a unicidade de SKU e código de barras. */
	private List<ProductVariant> createVariants(UUID productId, List<VariantInput> inputs) {
		if (inputs == null) {
			return List.of();
		}
		List<ProductVariant> variants = new ArrayList<>();
		for (VariantInput input : inputs) {
			Objects.requireNonNull(input, "Product variants cannot contain null");
			validateUniqueVariantValues(input, null);
			variants.add(createVariant(productId, input));
		}
		return variants;
	}

	/** Cria uma única variante de produto a partir dos dados de entrada informados. */
	private ProductVariant createVariant(UUID productId, VariantInput input) {
		return ProductVariant.create(ids.generate(), productId, input.sku(), input.color(), input.size(),
				input.barcode(), input.cost(), input.price());
	}

	/** Gera um SKU único derivado do SKU de origem, adicionando sufixo "-COPY" incremental. */
	private String nextCopySku(String sourceSku, Set<String> reservedSkus) {
		for (int sequence = 1; sequence <= 999; sequence++) {
			String suffix = sequence == 1 ? "-COPY" : "-COPY-" + sequence;
			String prefix = sourceSku.substring(0, Math.min(sourceSku.length(), 64 - suffix.length()));
			String candidate = prefix + suffix;
			if (!reservedSkus.contains(candidate) && !products.existsSku(candidate, null)) {
				reservedSkus.add(candidate);
				return candidate;
			}
		}
		throw new CatalogConflictException("Unable to generate a unique SKU for the duplicated product");
	}

	/** Gera um nome de cópia derivado do nome de origem, adicionando o sufixo " (Cópia)". */
	private static String copyName(String sourceName) {
		String suffix = " (Cópia)";
		return sourceName.substring(0, Math.min(sourceName.length(), 180 - suffix.length())) + suffix;
	}

	/** Valida que o SKU e o código de barras informados na variante ainda não estão registrados. */
	private void validateUniqueVariantValues(VariantInput input, UUID excludedVariantId) {
		String sku = ProductVariant.normalizeSku(input.sku());
		if (products.existsSku(sku, excludedVariantId)) {
			throw new DuplicateCatalogValueException("SKU");
		}
		String barcode = ProductVariant.normalizeBarcode(input.barcode());
		if (barcode != null && products.existsBarcode(barcode, excludedVariantId)) {
			throw new DuplicateCatalogValueException("barcode");
		}
	}

	/** Busca a categoria pelo id, lançando exceção se não existir. */
	private Category category(UUID categoryId) {
		Objects.requireNonNull(categoryId, "Category id is required");
		return categories.findById(categoryId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Category", categoryId));
	}

	/** Busca o produto pelo id, sem bloqueio pessimista, lançando exceção se não existir. */
	private Product product(UUID productId) {
		Objects.requireNonNull(productId, "Product id is required");
		return products.findById(productId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Product", productId));
	}

	/** Busca o produto pelo id com bloqueio pessimista para atualização, lançando exceção se não existir. */
	private Product productForUpdate(UUID productId) {
		Objects.requireNonNull(productId, "Product id is required");
		return products.findByIdForUpdate(productId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Product", productId));
	}

	/** Busca, com bloqueio pessimista para atualização, o produto dono da variante. */
	private Product productByVariantForUpdate(UUID variantId) {
		Objects.requireNonNull(variantId, "Variant id is required");
		return products.findByVariantIdForUpdate(variantId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Variant", variantId));
	}
}
