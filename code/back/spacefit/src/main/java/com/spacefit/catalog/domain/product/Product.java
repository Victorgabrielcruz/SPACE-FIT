package com.spacefit.catalog.domain.product;

import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.MoneyValues;
import com.spacefit.catalog.domain.TextValues;
import com.spacefit.catalog.domain.category.Category;
import com.spacefit.catalog.domain.stock.Stock;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Entidade raiz do agregado de produto no catálogo. Um produto possui preço,
 * preço promocional opcional, status ativo/inativo, destaque (featured), e
 * agrega variantes com SKU único e uma lista de {@link ProductImage} (com no
 * máximo uma imagem primária). Produtos inativos podem permanecer sem variantes
 * enquanto são preparados. Produtos ativos devem pertencer a uma categoria
 * publicamente visível e possuir ao menos uma variante ativa.
 */
public final class Product {

	private final UUID id;
	private Category category;
	private String name;
	private String description;
	private String brand;
	private BigDecimal price;
	private BigDecimal promotionalPrice;
	private Set<String> tags;
	private boolean active;
	private boolean featured;
	private final Instant createdAt;
	private Instant updatedAt;
	private long version;
	private final List<ProductVariant> variants;
	private final List<ProductImage> images;

	/**
	 * Constrói e valida o produto a partir de seus componentes, incluindo as
	 * variantes e imagens associadas.
	 *
	 * @param id identificador do produto
	 * @param category categoria do produto
	 * @param name nome do produto
	 * @param description descrição opcional
	 * @param brand marca opcional
	 * @param price preço regular
	 * @param promotionalPrice preço promocional opcional, não superior ao regular
	 * @param tags conjunto de tags do produto
	 * @param active indica se o produto está ativo
	 * @param featured indica se o produto está em destaque
	 * @param createdAt instante de criação
	 * @param updatedAt instante da última atualização
	 * @param version versão de controle de concorrência otimista
	 * @param variants variantes do produto; pode estar vazia somente quando o
	 *        produto estiver inativo
	 * @param images imagens do produto
	 * @throws DomainValidationException se algum dado for inválido, o produto
	 *         ativo pertencer a uma categoria não publicamente visível, ou os
	 *         timestamps/versão forem inconsistentes
	 * @throws ProductVariantConflictException se as variantes forem inválidas,
	 *         duplicadas, ou o produto ativo não possuir variante ativa
	 */
	private Product(UUID id, Category category, String name, String description, String brand,
			BigDecimal price, BigDecimal promotionalPrice, Collection<String> tags, boolean active, boolean featured,
			Instant createdAt, Instant updatedAt, long version, List<ProductVariant> variants,
			List<ProductImage> images) {
		this.id = Objects.requireNonNull(id, "Product id is required");
		this.category = Objects.requireNonNull(category, "Product category is required");
		this.name = TextValues.required(name, 180, "Product name");
		this.description = optionalDescription(description);
		this.brand = TextValues.optional(brand, 120, "Product brand");
		setPrices(price, promotionalPrice);
		this.tags = normalizeTags(tags);
		if (active && !category.publiclyVisible()) {
			throw new DomainValidationException("Active product requires an active category hierarchy");
		}
		this.active = active;
		this.featured = featured;
		this.createdAt = Objects.requireNonNull(createdAt, "Product creation timestamp is required");
		this.updatedAt = Objects.requireNonNull(updatedAt, "Product update timestamp is required");
		if (updatedAt.isBefore(createdAt)) {
			throw new DomainValidationException("Product update timestamp cannot precede creation");
		}
		if (version < 0) {
			throw new DomainValidationException("Product version cannot be negative");
		}
		this.version = version;
		this.variants = validateVariants(variants);
		ensurePrimaryVariant();
		if (active && this.variants.stream().noneMatch(ProductVariant::active)) {
			throw new ProductVariantConflictException("Active product requires at least one active variant");
		}
		this.images = validateImages(images);
	}

	/**
	 * Cria um novo produto ativo, sem destaque, sem tags e sem imagens.
	 *
	 * @param id identificador do novo produto
	 * @param category categoria do produto
	 * @param name nome do produto
	 * @param description descrição opcional
	 * @param brand marca opcional
	 * @param price preço regular
	 * @param promotionalPrice preço promocional opcional
	 * @param variants variantes do produto, deve conter ao menos uma
	 * @param now instante de criação
	 * @return o novo produto criado
	 * @throws DomainValidationException se algum dado for inválido
	 * @throws ProductVariantConflictException se as variantes forem inválidas
	 *         ou nenhuma estiver ativa
	 */
	public static Product create(UUID id, Category category, String name, String description,
			String brand, BigDecimal price, BigDecimal promotionalPrice,
			List<ProductVariant> variants, Instant now) {
		return create(id, category, name, description, brand, price, promotionalPrice, List.of(), variants, now);
	}

	/**
	 * Cria um novo produto ativo, sem destaque e sem imagens.
	 *
	 * @param id identificador do novo produto
	 * @param category categoria do produto
	 * @param name nome do produto
	 * @param description descrição opcional
	 * @param brand marca opcional
	 * @param price preço regular
	 * @param promotionalPrice preço promocional opcional
	 * @param tags conjunto de tags do produto
	 * @param variants variantes do produto, deve conter ao menos uma
	 * @param now instante de criação
	 * @return o novo produto criado
	 * @throws DomainValidationException se algum dado for inválido
	 * @throws ProductVariantConflictException se as variantes forem inválidas
	 *         ou nenhuma estiver ativa
	 */
	public static Product create(UUID id, Category category, String name, String description,
			String brand, BigDecimal price, BigDecimal promotionalPrice, Collection<String> tags,
			List<ProductVariant> variants, Instant now) {
		return new Product(id, category, name, description, brand, price, promotionalPrice,
				tags, true, false, now, now, 0, variants, List.of());
	}

	/**
	 * Reconstrói um produto existente a partir de dados persistidos, sem tags,
	 * sem reaplicar regras de criação.
	 *
	 * @param id identificador do produto
	 * @param category categoria do produto
	 * @param name nome do produto
	 * @param description descrição opcional
	 * @param brand marca opcional
	 * @param price preço regular
	 * @param promotionalPrice preço promocional opcional
	 * @param active indica se o produto está ativo
	 * @param featured indica se o produto está em destaque
	 * @param createdAt instante de criação original
	 * @param updatedAt instante da última atualização
	 * @param version versão de controle de concorrência otimista
	 * @param variants variantes do produto
	 * @param images imagens do produto
	 * @return o produto reconstruído
	 * @throws DomainValidationException se os dados persistidos forem inconsistentes
	 * @throws ProductVariantConflictException se as variantes persistidas forem inconsistentes
	 */
	public static Product restore(UUID id, Category category, String name, String description,
			String brand, BigDecimal price, BigDecimal promotionalPrice, boolean active,
			boolean featured, Instant createdAt, Instant updatedAt, long version,
			List<ProductVariant> variants, List<ProductImage> images) {
		return restore(id, category, name, description, brand, price, promotionalPrice, List.of(), active,
				featured, createdAt, updatedAt, version, variants, images);
	}

	/**
	 * Reconstrói um produto existente a partir de dados persistidos, sem
	 * reaplicar regras de criação.
	 *
	 * @param id identificador do produto
	 * @param category categoria do produto
	 * @param name nome do produto
	 * @param description descrição opcional
	 * @param brand marca opcional
	 * @param price preço regular
	 * @param promotionalPrice preço promocional opcional
	 * @param tags conjunto de tags do produto
	 * @param active indica se o produto está ativo
	 * @param featured indica se o produto está em destaque
	 * @param createdAt instante de criação original
	 * @param updatedAt instante da última atualização
	 * @param version versão de controle de concorrência otimista
	 * @param variants variantes do produto
	 * @param images imagens do produto
	 * @return o produto reconstruído
	 * @throws DomainValidationException se os dados persistidos forem inconsistentes
	 * @throws ProductVariantConflictException se as variantes persistidas forem inconsistentes
	 */
	public static Product restore(UUID id, Category category, String name, String description,
			String brand, BigDecimal price, BigDecimal promotionalPrice, Collection<String> tags, boolean active,
			boolean featured, Instant createdAt, Instant updatedAt, long version,
			List<ProductVariant> variants, List<ProductImage> images) {
		return new Product(id, category, name, description, brand, price, promotionalPrice,
				tags, active, featured, createdAt, updatedAt, version, variants, images);
	}

	/**
	 * Atualiza os dados básicos do produto, mantendo as tags atuais.
	 *
	 * @param category nova categoria
	 * @param name novo nome
	 * @param description nova descrição opcional
	 * @param brand nova marca opcional
	 * @param price novo preço regular
	 * @param promotionalPrice novo preço promocional opcional
	 * @param now instante da atualização
	 * @throws DomainValidationException se os dados informados forem inválidos,
	 *         o produto estiver ativo e a nova categoria não for publicamente
	 *         visível, ou o instante retroceder
	 */
	public void update(Category category, String name, String description, String brand,
			BigDecimal price, BigDecimal promotionalPrice, Instant now) {
		update(category, name, description, brand, price, promotionalPrice, tags, now);
	}

	/**
	 * Atualiza os dados básicos do produto, incluindo as tags.
	 *
	 * @param category nova categoria
	 * @param name novo nome
	 * @param description nova descrição opcional
	 * @param brand nova marca opcional
	 * @param price novo preço regular
	 * @param promotionalPrice novo preço promocional opcional
	 * @param tags novo conjunto de tags
	 * @param now instante da atualização
	 * @throws DomainValidationException se os dados informados forem inválidos,
	 *         o produto estiver ativo e a nova categoria não for publicamente
	 *         visível, ou o instante retroceder
	 */
	public void update(Category category, String name, String description, String brand,
			BigDecimal price, BigDecimal promotionalPrice, Collection<String> tags, Instant now) {
		Category candidateCategory = Objects.requireNonNull(category, "Product category is required");
		if (active && !candidateCategory.publiclyVisible()) {
			throw new DomainValidationException("Active product requires an active category hierarchy");
		}
		String candidateName = TextValues.required(name, 180, "Product name");
		String candidateDescription = optionalDescription(description);
		String candidateBrand = TextValues.optional(brand, 120, "Product brand");
		Prices candidatePrices = validatePrices(price, promotionalPrice);
		Set<String> candidateTags = normalizeTags(tags);
		requireMutationTime(now);
		this.category = candidateCategory;
		this.name = candidateName;
		this.description = candidateDescription;
		this.brand = candidateBrand;
		this.price = candidatePrices.regular();
		this.promotionalPrice = candidatePrices.promotional();
		this.tags = candidateTags;
		updatedAt = now;
	}

	/**
	 * Ativa o produto, exigindo que sua categoria seja publicamente visível e
	 * que exista ao menos uma variante ativa.
	 *
	 * @param now instante da operação
	 * @throws DomainValidationException se a categoria não for publicamente
	 *         visível ou o instante informado retroceder
	 * @throws ProductVariantConflictException se não houver variante ativa
	 */
	public void activate(Instant now) {
		if (active) {
			return;
		}
		if (!category.publiclyVisible()) {
			throw new DomainValidationException("Product cannot be activated under an inactive category hierarchy");
		}
		if (variants.stream().noneMatch(ProductVariant::active)) {
			throw new ProductVariantConflictException("Product requires at least one active variant");
		}
		requireMutationTime(now);
		active = true;
		updatedAt = now;
	}

	/**
	 * Desativa o produto.
	 *
	 * @param now instante da operação
	 * @throws DomainValidationException se o instante informado retroceder
	 */
	public void deactivate(Instant now) {
		if (active) {
			requireMutationTime(now);
			active = false;
			updatedAt = now;
		}
	}

	/**
	 * Define se o produto está em destaque (featured).
	 *
	 * @param featured novo valor do destaque
	 * @param now instante da operação
	 * @throws DomainValidationException se o instante informado retroceder
	 */
	public void setFeatured(boolean featured, Instant now) {
		if (this.featured != featured) {
			requireMutationTime(now);
			this.featured = featured;
			updatedAt = now;
		}
	}

	/**
	 * Adiciona uma nova variante ao produto, garantindo unicidade de SKU e
	 * código de barras e revalidando a variante primária.
	 *
	 * @param variant variante a adicionar
	 * @param now instante da operação
	 * @throws DomainValidationException se a variante for nula, pertencer a
	 *         outro produto ou o instante retroceder
	 * @throws ProductVariantConflictException se o id, SKU ou código de barras
	 *         já estiverem em uso por outra variante do produto
	 */
	public void addVariant(ProductVariant variant, Instant now) {
		Objects.requireNonNull(variant, "Product variant is required");
		if (!id.equals(variant.productId())) {
			throw new DomainValidationException("Variant belongs to another product");
		}
		requireVariantUniqueness(variant, variants);
		requireMutationTime(now);
		variants.add(variant);
		ensurePrimaryVariant();
		updatedAt = now;
	}

	/**
	 * Remove uma variante do produto, promovendo outra variante a primária se
	 * necessário. A última variante de um produto ativo não pode ser removida;
	 * produtos inativos podem permanecer sem variantes enquanto são preparados.
	 *
	 * @param variantId identificador da variante a remover
	 * @param now instante da operação
	 * @return a variante removida
	 * @throws DomainValidationException se a variante não pertencer ao produto
	 * @throws ProductVariantConflictException se for a última variante de um produto ativo
	 */
	public ProductVariant removeVariant(UUID variantId, Instant now) {
		ProductVariant removed = variant(variantId);
		if (active && variants.size() == 1) {
			throw new ProductVariantConflictException("The last product variant cannot be removed");
		}
		requireMutationTime(now);
		variants.remove(removed);
		if (removed.primary() && !variants.isEmpty()) {
			variants.getFirst().markPrimary();
		}
		updatedAt = now;
		return removed;
	}

	/**
	 * Ativa uma variante específica do produto.
	 *
	 * @param variantId identificador da variante a ativar
	 * @param now instante da operação
	 * @throws DomainValidationException se a variante não pertencer ao produto
	 *         ou o instante retroceder
	 */
	public void activateVariant(UUID variantId, Instant now) {
		ProductVariant variant = variant(variantId);
		if (!variant.active()) {
			requireMutationTime(now);
			variant.activate();
			updatedAt = now;
		}
	}

	/**
	 * Desativa uma variante específica do produto, desde que não seja a
	 * última variante ativa.
	 *
	 * @param variantId identificador da variante a desativar
	 * @param now instante da operação
	 * @throws DomainValidationException se a variante não pertencer ao produto
	 * @throws ProductVariantConflictException se for a última variante ativa do produto
	 */
	public void deactivateVariant(UUID variantId, Instant now) {
		ProductVariant variant = variant(variantId);
		if (!variant.active()) {
			return;
		}
		if (variants.stream().filter(ProductVariant::active).count() == 1) {
			throw new ProductVariantConflictException("The last active variant cannot be deactivated");
		}
		requireMutationTime(now);
		variant.deactivate();
		updatedAt = now;
	}

	/**
	 * Adiciona uma nova imagem ao produto, tornando-a primária se for a
	 * primeira imagem registrada.
	 *
	 * @param image imagem a adicionar
	 * @param now instante da operação
	 * @throws DomainValidationException se a imagem for nula, pertencer a
	 *         outro produto, tiver id ou posição já utilizados, ou o instante retroceder
	 */
	public void addImage(ProductImage image, Instant now) {
		Objects.requireNonNull(image, "Product image is required");
		if (!id.equals(image.productId())) {
			throw new DomainValidationException("Image belongs to another product");
		}
		if (images.stream().anyMatch(existing -> existing.id().equals(image.id()))) {
			throw new DomainValidationException("Image id is already registered");
		}
		if (images.stream().anyMatch(existing -> existing.position() == image.position())) {
			throw new DomainValidationException("Image position is already occupied");
		}
		requireMutationTime(now);
		if (images.isEmpty()) {
			image.markPrimary();
		}
		images.add(image);
		updatedAt = now;
	}

	/**
	 * Define uma imagem existente como a imagem primária do produto,
	 * desmarcando a anterior.
	 *
	 * @param imageId identificador da imagem a tornar primária
	 * @param now instante da operação
	 * @throws DomainValidationException se a imagem não pertencer ao produto
	 *         ou o instante retroceder
	 */
	public void setPrimaryImage(UUID imageId, Instant now) {
		ProductImage selected = image(imageId);
		if (selected.primary()) {
			return;
		}
		requireMutationTime(now);
		images.forEach(ProductImage::clearPrimary);
		selected.markPrimary();
		updatedAt = now;
	}

	/**
	 * Atualiza a URL de uma imagem existente do produto.
	 *
	 * @param imageId identificador da imagem a atualizar
	 * @param url nova URL da imagem
	 * @param now instante da operação
	 * @throws DomainValidationException se a imagem não pertencer ao produto,
	 *         a URL for inválida, ou o instante retroceder
	 */
	public void updateImage(UUID imageId, String url, Instant now) {
		ProductImage image = image(imageId);
		requireMutationTime(now);
		image.updateUrl(url);
		updatedAt = now;
	}

	/**
	 * Remove uma imagem do produto, promovendo a imagem de menor posição a
	 * primária se a removida era a primária.
	 *
	 * @param imageId identificador da imagem a remover
	 * @param now instante da operação
	 * @return a imagem removida
	 * @throws DomainValidationException se a imagem não pertencer ao produto
	 *         ou o instante retroceder
	 */
	public ProductImage removeImage(UUID imageId, Instant now) {
		ProductImage removed = image(imageId);
		requireMutationTime(now);
		images.remove(removed);
		if (removed.primary() && !images.isEmpty()) {
			images.stream().min(Comparator.comparingInt(ProductImage::position)).orElseThrow().markPrimary();
		}
		updatedAt = now;
		return removed;
	}

	/**
	 * Reordena todas as imagens do produto de acordo com a lista de
	 * identificadores informada, que deve conter exatamente todas as imagens existentes.
	 *
	 * @param orderedImageIds lista com todos os ids das imagens, na nova ordem desejada
	 * @param now instante da operação
	 * @throws DomainValidationException se a lista não contiver exatamente
	 *         cada imagem do produto uma única vez, ou o instante retroceder
	 */
	public void reorderImages(List<UUID> orderedImageIds, Instant now) {
		if (orderedImageIds == null || orderedImageIds.size() != images.size()
				|| new HashSet<>(orderedImageIds).size() != images.size()
				|| !orderedImageIds.containsAll(images.stream().map(ProductImage::id).toList())) {
			throw new DomainValidationException("Image order must contain every image exactly once");
		}
		requireMutationTime(now);
		for (int position = 0; position < orderedImageIds.size(); position++) {
			image(orderedImageIds.get(position)).setPosition(position);
		}
		updatedAt = now;
	}

	/**
	 * Calcula o preço efetivo de venda de uma variante: o preço de override da
	 * variante, se houver, senão o preço promocional do produto, senão o preço regular.
	 *
	 * @param variantId identificador da variante
	 * @return o preço efetivo para a variante
	 * @throws DomainValidationException se a variante não pertencer ao produto
	 */
	public BigDecimal effectivePrice(UUID variantId) {
		ProductVariant variant = variant(variantId);
		if (variant.price() != null) {
			return variant.price();
		}
		return promotionalPrice != null ? promotionalPrice : price;
	}

	/**
	 * Verifica se uma variante do produto está disponível para venda: produto
	 * e categoria ativos/visíveis, variante ativa, e estoque com quantidade disponível.
	 *
	 * @param variantId identificador da variante
	 * @param stock estoque da variante, pode ser {@code null}
	 * @return {@code true} se a variante puder ser vendida no momento
	 * @throws DomainValidationException se a variante não pertencer ao produto
	 */
	public boolean sellable(UUID variantId, Stock stock) {
		ProductVariant variant = variant(variantId);
		return active && category.publiclyVisible() && variant.active()
				&& stock != null && variant.id().equals(stock.productVariantId()) && stock.availableQuantity() > 0;
	}

	/**
	 * Obtém uma variante do produto pelo identificador.
	 *
	 * @param variantId identificador da variante
	 * @return a variante correspondente
	 * @throws DomainValidationException se o id for nulo ou a variante não
	 *         pertencer ao produto
	 */
	public ProductVariant variant(UUID variantId) {
		Objects.requireNonNull(variantId, "Variant id is required");
		return variants.stream().filter(candidate -> candidate.id().equals(variantId)).findFirst()
				.orElseThrow(() -> new DomainValidationException("Variant does not belong to product"));
	}

	/**
	 * Obtém uma imagem do produto pelo identificador.
	 *
	 * @param imageId identificador da imagem
	 * @return a imagem correspondente
	 * @throws DomainValidationException se o id for nulo ou a imagem não
	 *         pertencer ao produto
	 */
	public ProductImage image(UUID imageId) {
		Objects.requireNonNull(imageId, "Image id is required");
		return images.stream().filter(candidate -> candidate.id().equals(imageId)).findFirst()
				.orElseThrow(() -> new DomainValidationException("Image does not belong to product"));
	}

	/**
	 * Valida a coleção de variantes recebida na construção do produto,
	 * permitindo que produtos inativos permaneçam vazios e garantindo que não
	 * haja duplicidade de id, SKU ou código de barras.
	 *
	 * @param source coleção de variantes a validar
	 * @return cópia mutável e validada das variantes
	 * @throws ProductVariantConflictException se a coleção for nula ou houver
	 *         variantes duplicadas
	 * @throws DomainValidationException se alguma variante for nula ou
	 *         pertencer a outro produto
	 */
	private ArrayList<ProductVariant> validateVariants(Collection<ProductVariant> source) {
		if (source == null) {
			throw new ProductVariantConflictException("Product variants are required");
		}
		ArrayList<ProductVariant> copy = new ArrayList<>();
		for (ProductVariant variant : source) {
			Objects.requireNonNull(variant, "Product variants cannot contain null");
			if (!id.equals(variant.productId())) {
				throw new DomainValidationException("Variant belongs to another product");
			}
			requireVariantUniqueness(variant, copy);
			copy.add(variant);
		}
		return copy;
	}

	/**
	 * Garante que exista exatamente uma variante primária, promovendo a
	 * primeira variante da lista quando nenhuma estiver marcada.
	 *
	 * @throws ProductVariantConflictException se houver mais de uma variante primária
	 */
	private void ensurePrimaryVariant() {
		if (variants.isEmpty()) {
			return;
		}
		long primaryCount = variants.stream().filter(ProductVariant::primary).count();
		if (primaryCount > 1) {
			throw new ProductVariantConflictException("A product can have only one primary variant");
		}
		if (primaryCount == 0) {
			variants.getFirst().markPrimary();
		}
	}

	/**
	 * Valida a coleção de imagens recebida na construção do produto, garantindo
	 * unicidade de id e posição, e no máximo uma imagem primária.
	 *
	 * @param source coleção de imagens a validar
	 * @return cópia mutável e validada das imagens
	 * @throws DomainValidationException se a coleção for nula, contiver
	 *         imagens inválidas/duplicadas, ou a contagem de imagens primárias
	 *         for inconsistente
	 */
	private ArrayList<ProductImage> validateImages(Collection<ProductImage> source) {
		if (source == null) {
			throw new DomainValidationException("Product images are required");
		}
		ArrayList<ProductImage> copy = new ArrayList<>(source);
		Set<UUID> ids = new HashSet<>();
		Set<Integer> positions = new HashSet<>();
		for (ProductImage image : copy) {
			if (image == null || !id.equals(image.productId()) || !ids.add(image.id())
					|| !positions.add(image.position())) {
				throw new DomainValidationException("Product images are inconsistent");
			}
		}
		long primaryCount = copy.stream().filter(ProductImage::primary).count();
		if ((!copy.isEmpty() && primaryCount != 1) || primaryCount > 1) {
			throw new DomainValidationException("A product with images requires exactly one primary image");
		}
		return copy;
	}

	/** Garante que a variante candidata não duplica id, SKU ou código de barras entre as variantes existentes. */
	private static void requireVariantUniqueness(ProductVariant candidate, Collection<ProductVariant> existing) {
		boolean duplicate = existing.stream().anyMatch(variant -> variant.id().equals(candidate.id())
				|| variant.sku().equals(candidate.sku())
				|| candidate.barcode() != null && candidate.barcode().equals(variant.barcode()));
		if (duplicate) {
			throw new ProductVariantConflictException("Variant id, SKU and barcode must be unique");
		}
	}

	/** Valida e aplica os preços regular e promocional ao produto. */
	private void setPrices(BigDecimal price, BigDecimal promotionalPrice) {
		Prices prices = validatePrices(price, promotionalPrice);
		this.price = prices.regular();
		this.promotionalPrice = prices.promotional();
	}

	/**
	 * Valida os preços regular e promocional, garantindo que o promocional,
	 * quando informado, não exceda o regular.
	 *
	 * @param price preço regular a validar
	 * @param promotionalPrice preço promocional opcional a validar
	 * @return os preços validados e normalizados
	 * @throws DomainValidationException se algum preço for inválido ou o
	 *         promocional exceder o regular
	 */
	private static Prices validatePrices(BigDecimal price, BigDecimal promotionalPrice) {
		BigDecimal normalizedPrice = MoneyValues.nonNegative(price, "Product price");
		BigDecimal normalizedPromotion = promotionalPrice == null ? null
				: MoneyValues.nonNegative(promotionalPrice, "Product promotional price");
		if (normalizedPromotion != null && normalizedPromotion.compareTo(normalizedPrice) > 0) {
			throw new DomainValidationException("Product promotional price cannot exceed regular price");
		}
		return new Prices(normalizedPrice, normalizedPromotion);
	}

	/** Par de preços validados (regular e promocional) usado internamente na construção/atualização do produto. */
	private record Prices(BigDecimal regular, BigDecimal promotional) {}

	/** Valida a descrição opcional do produto, respeitando o tamanho máximo permitido. */
	private static String optionalDescription(String value) {
		return TextValues.optional(value, 10_000, "Product description");
	}

	/**
	 * Normaliza o conjunto de tags do produto: minúsculas, sem duplicatas, com
	 * no máximo 20 tags.
	 *
	 * @param source coleção de tags a normalizar
	 * @return conjunto imutável de tags normalizadas
	 * @throws DomainValidationException se alguma tag for inválida ou o limite
	 *         de 20 tags for excedido
	 */
	private static Set<String> normalizeTags(Collection<String> source) {
		if (source == null || source.isEmpty()) {
			return Set.of();
		}
		if (source.size() > 20) {
			throw new DomainValidationException("Product supports at most 20 tags");
		}
		Set<String> normalized = new LinkedHashSet<>();
		for (String tag : source) {
			String value = TextValues.required(tag, 50, "Product tag").toLowerCase(java.util.Locale.ROOT);
			normalized.add(value);
		}
		return Set.copyOf(normalized);
	}

	/** Garante que o instante informado não retrocede em relação à última atualização do produto. */
	private void requireMutationTime(Instant now) {
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Product update timestamp cannot move backwards");
		}
	}

	/** Retorna o identificador do produto. */
	public UUID id() { return id; }
	/** Retorna a categoria do produto. */
	public Category category() { return category; }
	/** Retorna o identificador da categoria do produto. */
	public UUID categoryId() { return category.id(); }
	/** Retorna o nome do produto. */
	public String name() { return name; }
	/** Retorna a descrição do produto, ou {@code null} se não houver. */
	public String description() { return description; }
	/** Retorna a marca do produto, ou {@code null} se não houver. */
	public String brand() { return brand; }
	/** Retorna o preço regular do produto. */
	public BigDecimal price() { return price; }
	/** Retorna o preço promocional do produto, ou {@code null} se não houver. */
	public BigDecimal promotionalPrice() { return promotionalPrice; }
	/** Retorna as tags do produto, como conjunto imutável. */
	public Set<String> tags() { return Set.copyOf(tags); }
	/** Retorna se o produto está ativo. */
	public boolean active() { return active; }
	/** Retorna se o produto está em destaque. */
	public boolean featured() { return featured; }
	/** Retorna o instante de criação do produto. */
	public Instant createdAt() { return createdAt; }
	/** Retorna o instante da última atualização do produto. */
	public Instant updatedAt() { return updatedAt; }
	/** Retorna a versão de controle de concorrência otimista do produto. */
	public long version() { return version; }
	/** Retorna as variantes do produto, como lista imutável. */
	public List<ProductVariant> variants() { return List.copyOf(variants); }
	/** Retorna as imagens do produto, como lista imutável. */
	public List<ProductImage> images() { return List.copyOf(images); }
}
