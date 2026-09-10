package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.domain.product.Product;
import com.spacefit.catalog.domain.product.ProductImage;
import com.spacefit.catalog.domain.product.ProductVariant;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Mapeamento JPA da entidade de domínio {@link Product}, representando a persistência de um
 * produto e de suas associações (categoria, tags, variantes e imagens) na tabela
 * {@code catalog.product}.
 */
@Entity
@Table(name = "product", schema = "catalog")
class ProductEntity {

	@Id private UUID id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "category_id", nullable = false) private CategoryEntity category;
	@Column(nullable = false, length = 180) private String name;
	@Column(length = 10000) private String description;
	@Column(length = 120) private String brand;
	@Column(nullable = false, precision = 19, scale = 2) private BigDecimal price;
	@Column(name = "promotional_price", precision = 19, scale = 2) private BigDecimal promotionalPrice;
	@ElementCollection(fetch = FetchType.LAZY)
	@CollectionTable(name = "product_tag", schema = "catalog", joinColumns = @JoinColumn(name = "product_id"))
	@Column(name = "tag", nullable = false, length = 50)
	private Set<String> tags = new LinkedHashSet<>();
	@Column(nullable = false) private boolean active;
	@Column(nullable = false) private boolean featured;
	@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;
	/** Controle de bloqueio otimista, usado para detectar modificações concorrentes. */
	@Version @Column(nullable = false) private long version;

	@OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
	@BatchSize(size = 50)
	private Set<ProductVariantEntity> variants = new LinkedHashSet<>();

	@OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
	@BatchSize(size = 50)
	private Set<ProductImageEntity> images = new LinkedHashSet<>();

	/** Construtor exigido pelo provedor JPA. */
	protected ProductEntity() {}

	/**
	 * @param product produto de domínio usado para inicializar a entidade
	 * @param category categoria persistente associada
	 */
	ProductEntity(Product product, CategoryEntity category) {
		id = product.id();
		version = product.version();
		apply(product, category);
	}

	/**
	 * Atualiza a entidade e sincroniza suas coleções filhas com o agregado.
	 *
	 * @param product produto de domínio cujo estado será aplicado
	 * @param category categoria persistente associada
	 */
	void apply(Product product, CategoryEntity category) {
		this.category = category;
		name = product.name();
		description = product.description();
		brand = product.brand();
		price = product.price();
		promotionalPrice = product.promotionalPrice();
		tags.clear();
		tags.addAll(product.tags());
		active = product.active();
		featured = product.featured();
		createdAt = product.createdAt();
		updatedAt = product.updatedAt();
		syncVariants(product.variants());
		syncImages(product.images());
	}

	/**
	 * Sincroniza a coleção de variantes persistidas com a lista de variantes vinda do domínio,
	 * removendo as que não existem mais, atualizando as existentes e adicionando as novas.
	 *
	 * @param source lista de variantes de domínio a refletir no estado persistido
	 */
	private void syncVariants(java.util.List<ProductVariant> source) {
		var existing = variants.stream().collect(Collectors.toMap(ProductVariantEntity::id, Function.identity()));
		var sourceIds = source.stream().map(ProductVariant::id).collect(Collectors.toCollection(HashSet::new));
		variants.removeIf(entity -> !sourceIds.contains(entity.id()));
		source.forEach(variant -> {
			ProductVariantEntity entity = existing.get(variant.id());
			if (entity == null) variants.add(new ProductVariantEntity(this, variant));
			else entity.apply(variant);
		});
	}

	/**
	 * Sincroniza a coleção de imagens persistidas com a lista de imagens vinda do domínio,
	 * removendo as que não existem mais, atualizando as existentes e adicionando as novas.
	 *
	 * @param source lista de imagens de domínio a refletir no estado persistido
	 */
	private void syncImages(java.util.List<ProductImage> source) {
		var existing = images.stream().collect(Collectors.toMap(ProductImageEntity::id, Function.identity()));
		var sourceIds = source.stream().map(ProductImage::id).collect(Collectors.toCollection(HashSet::new));
		images.removeIf(entity -> !sourceIds.contains(entity.id()));
		source.forEach(image -> {
			ProductImageEntity entity = existing.get(image.id());
			if (entity == null) images.add(new ProductImageEntity(this, image));
			else entity.apply(image);
		});
	}

	/** @return identificador do produto */
	UUID id() { return id; }
	/** @return categoria persistente associada */
	CategoryEntity category() { return category; }
	/** @return nome do produto */
	String name() { return name; }
	/** @return descrição, ou {@code null} */
	String description() { return description; }
	/** @return marca, ou {@code null} */
	String brand() { return brand; }
	/** @return preço regular */
	BigDecimal price() { return price; }
	/** @return preço promocional, ou {@code null} */
	BigDecimal promotionalPrice() { return promotionalPrice; }
	/** @return cópia imutável das tags */
	Set<String> tags() { return Set.copyOf(tags); }
	/** @return se o produto está ativo */
	boolean active() { return active; }
	/** @return se o produto está destacado */
	boolean featured() { return featured; }
	/** @return instante de criação */
	Instant createdAt() { return createdAt; }
	/** @return instante da última alteração */
	Instant updatedAt() { return updatedAt; }
	/** @return versão usada pelo bloqueio otimista */
	long version() { return version; }
	/** @return variantes ordenadas com a principal primeiro */
	java.util.List<ProductVariantEntity> variants() { return variants.stream().sorted(Comparator.comparing(ProductVariantEntity::primary).reversed().thenComparing(ProductVariantEntity::id)).toList(); }
	/** @return imagens ordenadas pela posição de exibição */
	java.util.List<ProductImageEntity> images() { return images.stream().sorted(Comparator.comparingInt(ProductImageEntity::position)).toList(); }
}
