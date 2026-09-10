package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.ProductView;
import com.spacefit.catalog.application.model.ProductSearchCriteria;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.QuoteView;
import com.spacefit.catalog.application.model.StockItemInput;
import com.spacefit.catalog.application.model.StockView;
import com.spacefit.catalog.application.model.SalesItemView;
import com.spacefit.catalog.application.model.VariantView;
import com.spacefit.catalog.application.port.LabelRepository;
import com.spacefit.catalog.application.port.ProductRepository;
import com.spacefit.catalog.application.port.StockRepository;
import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.label.Label;
import com.spacefit.catalog.domain.label.LabelCode;
import com.spacefit.catalog.domain.product.Product;
import com.spacefit.catalog.domain.product.ProductVariant;
import com.spacefit.catalog.domain.stock.Stock;
import com.spacefit.catalog.domain.TextValues;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Serviço de aplicação de leitura (read-only) do módulo {@code catalog}. Responde consultas
 * de cotação (quote), busca de variantes, produtos, estoque baixo e itens de venda utilizadas
 * tanto por controllers admin quanto por outros módulos através de {@link CatalogModuleApi}.
 * Coordena os ports {@link ProductRepository}, {@link StockRepository} e {@link LabelRepository}
 * sem realizar nenhuma mutação; todos os métodos públicos são executados em transações
 * {@code readOnly} para permitir otimizações do provedor de persistência.
 */
public class CatalogQueryService {

	private final ProductRepository products;
	private final StockRepository stocks;
	private final LabelRepository labels;

	/**
	 * @param products repositório de produtos
	 * @param stocks repositório de saldos por variante
	 * @param labels repositório de etiquetas
	 */
	public CatalogQueryService(ProductRepository products, StockRepository stocks, LabelRepository labels) {
		this.products = products;
		this.stocks = stocks;
		this.labels = labels;
	}

	/**
	 * Cota (consulta preço e disponibilidade) um conjunto de variantes solicitadas, agregando
	 * quantidades repetidas do mesmo variant id, buscando produto, variante e estoque
	 * correspondentes e determinando se cada item é vendável na quantidade requisitada.
	 *
	 * @param requestedItems itens (variante + quantidade) a cotar; não pode ser vazio/nulo
	 * @return lista de cotações, uma por variante única solicitada
	 * @throws com.spacefit.catalog.domain.DomainValidationException se a coleção de itens for
	 *         inválida (vazia, quantidade não positiva ou excedendo o intervalo suportado)
	 * @throws CatalogResourceNotFoundException se alguma variante solicitada não tiver produto
	 *         ou estoque correspondente
	 */
	@Transactional(readOnly = true)
	public List<QuoteView> quoteVariants(Collection<StockItemInput> requestedItems) {
		Map<UUID, Long> quantities = normalizeQuantities(requestedItems);
		List<Product> foundProducts = products.findByVariantIds(quantities.keySet());
		Map<UUID, Product> productByVariant = new LinkedHashMap<>();
		Map<UUID, ProductVariant> variants = new LinkedHashMap<>();
		for (Product product : foundProducts) {
			for (ProductVariant variant : product.variants()) {
				if (quantities.containsKey(variant.id())) {
					productByVariant.put(variant.id(), product);
					variants.put(variant.id(), variant);
				}
			}
		}
		Map<UUID, Stock> stockByVariant = new LinkedHashMap<>();
		stocks.findByVariantIds(quantities.keySet())
				.forEach(stock -> stockByVariant.put(stock.productVariantId(), stock));
		return quantities.entrySet().stream().map(entry -> {
			UUID variantId = entry.getKey();
			Product product = productByVariant.get(variantId);
			ProductVariant variant = variants.get(variantId);
			Stock stock = stockByVariant.get(variantId);
			if (product == null || variant == null || stock == null) {
				throw new CatalogResourceNotFoundException("Variant", variantId);
			}
			long requested = entry.getValue();
			boolean sellable = product.sellable(variantId, stock) && stock.availableQuantity() >= requested;
			String imageUrl = product.images().stream().filter(image -> image.primary())
					.map(image -> image.url()).findFirst()
					.orElseGet(() -> product.images().stream().findFirst().map(image -> image.url()).orElse(null));
			return new QuoteView(product.id(), variantId, product.name(), variant.sku(), imageUrl,
					product.effectivePrice(variantId), variant.cost(), requested,
					stock.availableQuantity(), sellable);
		}).toList();
	}

	/**
	 * Localiza uma variante de produto por SKU, código de barras ou código/barras de label,
	 * nessa ordem de prioridade.
	 *
	 * @param identifier SKU, código de barras da variante, código da label ou seu barcode
	 * @return a visão da variante encontrada
	 * @throws com.spacefit.catalog.domain.DomainValidationException se o identificador for
	 *         nulo ou em branco
	 * @throws CatalogResourceNotFoundException se nenhuma variante corresponder ao identificador
	 */
	@Transactional(readOnly = true)
	public VariantView findVariant(String identifier) {
		if (identifier == null || identifier.isBlank()) {
			throw new DomainValidationException("Variant identifier is required");
		}
		String normalized = identifier.strip().toUpperCase(Locale.ROOT);
		var bySku = products.findBySku(normalized);
		if (bySku.isPresent()) {
			return VariantView.from(bySku.get().variants().stream()
					.filter(variant -> variant.sku().equals(normalized)).findFirst().orElseThrow());
		}
		var byBarcode = products.findByBarcode(normalized);
		if (byBarcode.isPresent()) {
			return VariantView.from(byBarcode.get().variants().stream()
					.filter(variant -> normalized.equals(variant.barcode())).findFirst().orElseThrow());
		}
		Label label = findLabel(normalized);
		Product product = products.findByVariantId(label.productVariantId())
				.orElseThrow(() -> new CatalogResourceNotFoundException("Variant", normalized));
		return VariantView.from(product.variant(label.productVariantId()));
	}

	/**
	 * Consulta um produto pelo identificador.
	 *
	 * @param productId identificador do produto
	 * @return a visão do produto encontrado, incluindo suas variantes
	 * @throws CatalogResourceNotFoundException se o produto não existir
	 */
	@Transactional(readOnly = true)
	public ProductView getProduct(UUID productId) {
		Objects.requireNonNull(productId, "Product id is required");
		return ProductView.from(products.findById(productId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Product", productId)));
	}

	/**
	 * Lista todos os estoques cuja quantidade disponível está abaixo do estoque mínimo
	 * configurado.
	 *
	 * @return a lista de visões de estoque com baixo nível de estoque
	 */
	@Transactional(readOnly = true)
	public List<StockView> lowStock() {
		return stocks.findLowStock().stream().map(StockView::from).toList();
	}

	/**
	 * Pesquisa produtos vendáveis para o módulo de vendas, tentando primeiro uma correspondência
	 * exata de variante (SKU/código de barras/label) e complementando o resultado com uma busca
	 * textual limitada a produtos ativos e categorias publicamente visíveis.
	 *
	 * @param query termo de busca (SKU, código de barras, label ou texto livre)
	 * @param limit quantidade máxima de itens a retornar (entre 1 e 100)
	 * @return itens de venda correspondentes à consulta, respeitando o limite informado
	 * @throws com.spacefit.catalog.domain.DomainValidationException se a consulta for inválida
	 *         ou o limite estiver fora do intervalo permitido
	 */
	@Transactional(readOnly = true)
	public List<SalesItemView> searchForSales(String query, int limit) {
		String normalizedQuery = TextValues.required(query, 180, "Sales catalog query");
		if (limit < 1 || limit > 100) {
			throw new DomainValidationException("Sales catalog search limit must be between 1 and 100");
		}
		Map<UUID, Product> selected = new LinkedHashMap<>();
		try {
			VariantView exact = findVariant(normalizedQuery);
			Product exactProduct = products.findById(exact.productId()).orElseThrow();
			selected.put(exactProduct.id(), exactProduct);
		} catch (CatalogResourceNotFoundException | DomainValidationException ignored) {
			// Continue with the textual product/SKU search.
		}
		products.search(new ProductSearchCriteria(normalizedQuery, null, true, null),
				new PageRequest(0, limit)).content().forEach(product -> selected.putIfAbsent(product.id(), product));
		return salesItems(selected.values(), limit);
	}

	/**
	 * Cota itens de venda (preço, custo e disponibilidade) para as variantes solicitadas,
	 * marcando cada item como vendável somente se a quantidade disponível for suficiente para
	 * a quantidade requisitada.
	 *
	 * @param requestedItems itens (variante + quantidade) a cotar; não pode ser vazio/nulo
	 * @return lista de itens de venda cotados, um por variante única solicitada
	 * @throws com.spacefit.catalog.domain.DomainValidationException se a coleção de itens for
	 *         inválida
	 * @throws CatalogResourceNotFoundException se alguma variante solicitada não for encontrada
	 */
	@Transactional(readOnly = true)
	public List<SalesItemView> quoteForSales(Collection<StockItemInput> requestedItems) {
		Map<UUID, Long> quantities = normalizeQuantities(requestedItems);
		List<Product> found = products.findByVariantIds(quantities.keySet());
		List<SalesItemView> items = salesItems(found, Integer.MAX_VALUE);
		Map<UUID, SalesItemView> byVariant = new LinkedHashMap<>();
		items.forEach(item -> byVariant.put(item.productVariantId(), item));
		return quantities.entrySet().stream().map(entry -> {
			UUID variantId = entry.getKey();
			SalesItemView item = byVariant.get(variantId);
			if (item == null) {
				throw new CatalogResourceNotFoundException("Variant", variantId);
			}
			return new SalesItemView(item.productId(), item.productVariantId(), item.productName(),
					item.sku(), item.color(), item.size(), item.unitPrice(), item.unitCost(),
					item.availableQuantity(), item.sellable() && item.availableQuantity() >= entry.getValue());
		}).toList();
	}

	/** Monta as visões de itens de venda para os produtos ativos/visíveis informados, combinando estoque disponível. */
	private List<SalesItemView> salesItems(Collection<Product> source, int limit) {
		List<Product> visible = source.stream()
				.filter(Product::active).filter(product -> product.category().publiclyVisible()).toList();
		List<UUID> variantIds = visible.stream().flatMap(product -> product.variants().stream())
				.filter(ProductVariant::active).map(ProductVariant::id).toList();
		Map<UUID, Stock> stockByVariant = new LinkedHashMap<>();
		stocks.findByVariantIds(variantIds).forEach(stock -> stockByVariant.put(stock.productVariantId(), stock));
		return visible.stream().flatMap(product -> product.variants().stream()
				.filter(ProductVariant::active).map(variant -> {
					Stock stock = stockByVariant.get(variant.id());
					long available = stock == null ? 0 : stock.availableQuantity();
					return new SalesItemView(product.id(), variant.id(), product.name(), variant.sku(),
							variant.color(), variant.size(), product.effectivePrice(variant.id()), variant.cost(),
							available, product.sellable(variant.id(), stock));
				})).limit(limit).toList();
	}

	/** Localiza a label pelo código sequencial ou, se inválido como código, pelo código de barras. */
	private Label findLabel(String identifier) {
		java.util.Optional<Label> label;
		try {
			label = labels.findByCode(new LabelCode(identifier).value());
		} catch (DomainValidationException invalidCode) {
			label = labels.findByBarcode(Label.normalizeBarcode(identifier));
		}
		return label.orElseThrow(() -> new CatalogResourceNotFoundException("Variant", identifier));
	}

	/** Agrega quantidades repetidas do mesmo variant id e valida que cada quantidade é positiva. */
	private static Map<UUID, Long> normalizeQuantities(Collection<StockItemInput> items) {
		if (items == null || items.isEmpty()) {
			throw new DomainValidationException("Quote requires at least one variant");
		}
		Map<UUID, Long> normalized = new LinkedHashMap<>();
		for (StockItemInput item : items) {
			Objects.requireNonNull(item, "Quote items cannot contain null");
			Objects.requireNonNull(item.productVariantId(), "Quote variant id is required");
			if (item.quantity() <= 0) {
				throw new DomainValidationException("Quote quantity must be positive");
			}
			try {
				normalized.merge(item.productVariantId(), item.quantity(), Math::addExact);
			} catch (ArithmeticException exception) {
				throw new DomainValidationException("Quote quantity exceeds the supported range");
			}
		}
		return normalized;
	}
}
