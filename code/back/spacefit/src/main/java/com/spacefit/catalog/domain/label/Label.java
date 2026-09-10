package com.spacefit.catalog.domain.label;

import com.spacefit.catalog.domain.DomainValidationException;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Etiqueta/código de barras único vinculado a uma variante de produto. Cada
 * etiqueta possui um {@link LabelCode} gerado por sequence e um código de
 * barras normalizado, podendo ser ativada ou desativada sem perder o histórico.
 */
public final class Label {

	private final UUID id;
	private final UUID productVariantId;
	private final LabelCode code;
	private final String barcode;
	private boolean active;
	private final Instant createdAt;

	/**
	 * Constrói e valida a etiqueta a partir de seus componentes.
	 *
	 * @param id identificador da etiqueta
	 * @param productVariantId identificador da variante de produto associada
	 * @param code código de etiqueta gerado por sequence
	 * @param barcode código de barras a normalizar e validar
	 * @param active indica se a etiqueta está ativa
	 * @param createdAt instante de criação da etiqueta
	 * @throws DomainValidationException se algum campo obrigatório for nulo ou o
	 *         código de barras for inválido
	 */
	private Label(UUID id, UUID productVariantId, LabelCode code, String barcode,
			boolean active, Instant createdAt) {
		this.id = Objects.requireNonNull(id, "Label id is required");
		this.productVariantId = Objects.requireNonNull(productVariantId, "Label variant id is required");
		this.code = Objects.requireNonNull(code, "Label code is required");
		this.barcode = normalizeBarcode(barcode);
		this.active = active;
		this.createdAt = Objects.requireNonNull(createdAt, "Label creation timestamp is required");
	}

	/**
	 * Cria uma nova etiqueta ativa para uma variante de produto, usando o próprio
	 * valor do {@link LabelCode} como código de barras inicial.
	 *
	 * @param id identificador da nova etiqueta
	 * @param productVariantId identificador da variante de produto associada
	 * @param code código de etiqueta gerado por sequence
	 * @param now instante de criação
	 * @return a nova etiqueta criada, ativa
	 * @throws DomainValidationException se algum campo obrigatório for nulo ou inválido
	 */
	public static Label create(UUID id, UUID productVariantId, LabelCode code, Instant now) {
		return new Label(id, productVariantId, code, code.value(), true, now);
	}

	/**
	 * Reconstrói uma etiqueta existente a partir de dados persistidos, sem
	 * reaplicar regras de criação.
	 *
	 * @param id identificador da etiqueta
	 * @param productVariantId identificador da variante de produto associada
	 * @param code código de etiqueta
	 * @param barcode código de barras já normalizado
	 * @param active indica se a etiqueta está ativa
	 * @param createdAt instante de criação original
	 * @return a etiqueta reconstruída
	 * @throws DomainValidationException se algum campo obrigatório for nulo ou inválido
	 */
	public static Label restore(UUID id, UUID productVariantId, LabelCode code, String barcode,
			boolean active, Instant createdAt) {
		return new Label(id, productVariantId, code, barcode, active, createdAt);
	}

	/** Ativa a etiqueta, permitindo seu uso para identificação da variante. */
	public void activate() { active = true; }
	/** Desativa a etiqueta, sem removê-la do histórico. */
	public void deactivate() { active = false; }

	/**
	 * Normaliza e valida um código de barras: maiúsculas, sem espaços nas
	 * extremidades, respeitando tamanho máximo e conjunto de caracteres permitido.
	 *
	 * @param value código de barras a normalizar
	 * @return o código de barras normalizado
	 * @throws DomainValidationException se o valor for ausente ou inválido
	 */
	public static String normalizeBarcode(String value) {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException("Label barcode is required");
		}
		String normalized = value.strip().toUpperCase(Locale.ROOT);
		if (normalized.length() > 128 || !normalized.matches("[A-Z0-9._-]+")) {
			throw new DomainValidationException("Label barcode is invalid");
		}
		return normalized;
	}

	/** Retorna o identificador da etiqueta. */
	public UUID id() { return id; }
	/** Retorna o identificador da variante de produto associada. */
	public UUID productVariantId() { return productVariantId; }
	/** Retorna o código de etiqueta gerado por sequence. */
	public LabelCode code() { return code; }
	/** Retorna o código de barras normalizado. */
	public String barcode() { return barcode; }
	/** Retorna se a etiqueta está ativa. */
	public boolean active() { return active; }
	/** Retorna o instante de criação da etiqueta. */
	public Instant createdAt() { return createdAt; }
}
