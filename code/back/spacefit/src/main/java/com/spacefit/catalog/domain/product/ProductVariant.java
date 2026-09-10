package com.spacefit.catalog.domain.product;

import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.MoneyValues;
import com.spacefit.catalog.domain.TextValues;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Variante de um {@link Product}, representando uma combinação específica de
 * cor e tamanho com SKU único, código de barras opcional, custo obrigatório e
 * preço de override opcional. Controla também se é a variante primária do
 * produto e se está ativa para venda.
 */
public final class ProductVariant {

	private final UUID id;
	private final UUID productId;
	private String sku;
	private String color;
	private String size;
	private String barcode;
	private BigDecimal cost;
	private BigDecimal price;
	private boolean primary;
	private boolean active;
	private long version;

	/**
	 * Constrói e valida a variante de produto a partir de seus componentes.
	 *
	 * @param id identificador da variante
	 * @param productId identificador do produto associado
	 * @param sku código SKU, normalizado e validado
	 * @param color cor da variante
	 * @param size tamanho da variante
	 * @param barcode código de barras opcional
	 * @param cost custo da variante, obrigatório e não negativo
	 * @param price preço de override opcional, não negativo quando informado
	 * @param primary indica se é a variante primária do produto
	 * @param active indica se a variante está ativa para venda
	 * @param version versão de controle de concorrência otimista
	 * @throws DomainValidationException se algum campo obrigatório for nulo,
	 *         inválido, ou a versão for negativa
	 */
	private ProductVariant(UUID id, UUID productId, String sku, String color, String size,
			String barcode, BigDecimal cost, BigDecimal price, boolean primary, boolean active, long version) {
		this.id = Objects.requireNonNull(id, "Variant id is required");
		this.productId = Objects.requireNonNull(productId, "Variant product id is required");
		this.sku = normalizeSku(sku);
		this.color = TextValues.required(color, 80, "Variant color");
		this.size = TextValues.required(size, 40, "Variant size");
		this.barcode = normalizeBarcode(barcode);
		this.cost = MoneyValues.nonNegative(cost, "Variant cost");
		this.price = price == null ? null : MoneyValues.nonNegative(price, "Variant price");
		this.primary = primary;
		this.active = active;
		if (version < 0) {
			throw new DomainValidationException("Variant version cannot be negative");
		}
		this.version = version;
	}

	/**
	 * Cria uma nova variante de produto, ativa e não primária, na versão inicial.
	 *
	 * @param id identificador da nova variante
	 * @param productId identificador do produto associado
	 * @param sku código SKU
	 * @param color cor da variante
	 * @param size tamanho da variante
	 * @param barcode código de barras opcional
	 * @param cost custo da variante
	 * @param price preço de override opcional
	 * @return a nova variante criada
	 * @throws DomainValidationException se algum dado informado for inválido
	 */
	public static ProductVariant create(UUID id, UUID productId, String sku, String color,
			String size, String barcode, BigDecimal cost, BigDecimal price) {
		return new ProductVariant(id, productId, sku, color, size, barcode, cost, price, false, true, 0);
	}

	/**
	 * Reconstrói uma variante existente a partir de dados persistidos, sem
	 * reaplicar regras de criação.
	 *
	 * @param id identificador da variante
	 * @param productId identificador do produto associado
	 * @param sku código SKU
	 * @param color cor da variante
	 * @param size tamanho da variante
	 * @param barcode código de barras opcional
	 * @param cost custo da variante
	 * @param price preço de override opcional
	 * @param primary indica se é a variante primária do produto
	 * @param active indica se a variante está ativa para venda
	 * @param version versão de controle de concorrência otimista
	 * @return a variante reconstruída
	 * @throws DomainValidationException se os dados persistidos forem inválidos
	 */
	public static ProductVariant restore(UUID id, UUID productId, String sku, String color,
			String size, String barcode, BigDecimal cost, BigDecimal price, boolean primary, boolean active, long version) {
		return new ProductVariant(id, productId, sku, color, size, barcode, cost, price, primary, active, version);
	}

	/**
	 * Atualiza os dados mutáveis da variante.
	 *
	 * @param sku novo código SKU
	 * @param color nova cor
	 * @param size novo tamanho
	 * @param barcode novo código de barras opcional
	 * @param cost novo custo
	 * @param price novo preço de override opcional
	 * @throws DomainValidationException se algum dado informado for inválido
	 */
	public void update(String sku, String color, String size, String barcode,
			BigDecimal cost, BigDecimal price) {
		String candidateSku = normalizeSku(sku);
		String candidateColor = TextValues.required(color, 80, "Variant color");
		String candidateSize = TextValues.required(size, 40, "Variant size");
		String candidateBarcode = normalizeBarcode(barcode);
		BigDecimal candidateCost = MoneyValues.nonNegative(cost, "Variant cost");
		BigDecimal candidatePrice = price == null ? null : MoneyValues.nonNegative(price, "Variant price");
		this.sku = candidateSku;
		this.color = candidateColor;
		this.size = candidateSize;
		this.barcode = candidateBarcode;
		this.cost = candidateCost;
		this.price = candidatePrice;
	}

	/** Ativa a variante para venda. */
	void activate() {
		active = true;
	}

	/** Desativa a variante para venda. */
	void deactivate() {
		active = false;
	}

	/** Marca esta variante como a variante primária do produto. */
	void markPrimary() { primary = true; }

	/** Remove a marcação de variante primária desta variante. */
	void clearPrimary() { primary = false; }

	/**
	 * Normaliza e valida um código SKU, convertendo para maiúsculas e
	 * verificando o conjunto de caracteres permitido.
	 *
	 * @param value SKU a normalizar
	 * @return o SKU normalizado
	 * @throws DomainValidationException se o SKU for ausente, exceder o tamanho
	 *         máximo ou conter caracteres não suportados
	 */
	public static String normalizeSku(String value) {
		String normalized = TextValues.required(value, 64, "Variant SKU")
				.toUpperCase(Locale.ROOT);
		if (!normalized.matches("[A-Z0-9][A-Z0-9._-]*")) {
			throw new DomainValidationException("Variant SKU contains unsupported characters");
		}
		return normalized;
	}

	/**
	 * Normaliza e valida um código de barras opcional, convertendo para
	 * maiúsculas e verificando o conjunto de caracteres permitido.
	 *
	 * @param value código de barras a normalizar, pode ser nulo ou em branco
	 * @return o código de barras normalizado, ou {@code null} se não informado
	 * @throws DomainValidationException se o código exceder o tamanho máximo ou
	 *         conter caracteres não suportados
	 */
	public static String normalizeBarcode(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String normalized = value.strip().toUpperCase(Locale.ROOT);
		if (normalized.length() > 128 || !normalized.matches("[A-Z0-9._-]+")) {
			throw new DomainValidationException("Variant barcode is invalid");
		}
		return normalized;
	}

	/** Retorna o identificador da variante. */
	public UUID id() { return id; }
	/** Retorna o identificador do produto associado. */
	public UUID productId() { return productId; }
	/** Retorna o código SKU da variante. */
	public String sku() { return sku; }
	/** Retorna a cor da variante. */
	public String color() { return color; }
	/** Retorna o tamanho da variante. */
	public String size() { return size; }
	/** Retorna o código de barras da variante, ou {@code null} se não houver. */
	public String barcode() { return barcode; }
	/** Retorna o custo da variante. */
	public BigDecimal cost() { return cost; }
	/** Retorna o preço de override da variante, ou {@code null} se não houver. */
	public BigDecimal price() { return price; }
	/** Retorna se esta é a variante primária do produto. */
	public boolean primary() { return primary; }
	/** Retorna se a variante está ativa para venda. */
	public boolean active() { return active; }
	/** Retorna a versão de controle de concorrência otimista da variante. */
	public long version() { return version; }
}
