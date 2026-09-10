package com.spacefit.catalog.domain.product;

import com.spacefit.catalog.domain.DomainValidationException;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Imagem associada a um produto, identificada por uma posição de ordenação e
 * uma flag de imagem primária (apenas uma imagem primária por produto).
 * Valida que a URL informada é HTTP/HTTPS bem formada.
 */
public final class ProductImage {

	private final UUID id;
	private final UUID productId;
	private String url;
	private int position;
	private boolean primary;

	/**
	 * Constrói e valida a imagem a partir de seus componentes.
	 *
	 * @param id identificador da imagem
	 * @param productId identificador do produto associado
	 * @param url URL da imagem, deve ser HTTP/HTTPS válida
	 * @param position posição de ordenação, não pode ser negativa
	 * @param primary indica se é a imagem primária do produto
	 * @throws DomainValidationException se algum campo obrigatório for nulo ou
	 *         inválido, ou a posição for negativa
	 */
	private ProductImage(UUID id, UUID productId, String url, int position, boolean primary) {
		this.id = Objects.requireNonNull(id, "Image id is required");
		this.productId = Objects.requireNonNull(productId, "Image product id is required");
		this.url = normalizeUrl(url);
		if (position < 0) {
			throw new DomainValidationException("Image position cannot be negative");
		}
		this.position = position;
		this.primary = primary;
	}

	/**
	 * Cria uma nova imagem de produto, inicialmente não primária.
	 *
	 * @param id identificador da nova imagem
	 * @param productId identificador do produto associado
	 * @param url URL da imagem
	 * @param position posição de ordenação inicial
	 * @return a nova imagem criada
	 * @throws DomainValidationException se a URL for inválida ou a posição for negativa
	 */
	public static ProductImage create(UUID id, UUID productId, String url, int position) {
		return new ProductImage(id, productId, url, position, false);
	}

	/**
	 * Reconstrói uma imagem existente a partir de dados persistidos.
	 *
	 * @param id identificador da imagem
	 * @param productId identificador do produto associado
	 * @param url URL da imagem
	 * @param position posição de ordenação
	 * @param primary indica se é a imagem primária do produto
	 * @return a imagem reconstruída
	 * @throws DomainValidationException se os dados persistidos forem inválidos
	 */
	public static ProductImage restore(UUID id, UUID productId, String url, int position, boolean primary) {
		return new ProductImage(id, productId, url, position, primary);
	}

	/**
	 * Atualiza a URL da imagem.
	 *
	 * @param url nova URL, deve ser HTTP/HTTPS válida
	 * @throws DomainValidationException se a URL for inválida
	 */
	public void updateUrl(String url) {
		this.url = normalizeUrl(url);
	}

	/**
	 * Define a posição de ordenação desta imagem entre as imagens do produto.
	 *
	 * @param position nova posição, não pode ser negativa
	 * @throws DomainValidationException se a posição for negativa
	 */
	void setPosition(int position) {
		if (position < 0) {
			throw new DomainValidationException("Image position cannot be negative");
		}
		this.position = position;
	}

	/** Marca esta imagem como a imagem primária do produto. */
	void markPrimary() { primary = true; }
	/** Remove a marcação de imagem primária desta imagem. */
	void clearPrimary() { primary = false; }

	/**
	 * Normaliza e valida a URL da imagem, garantindo esquema HTTP/HTTPS e host
	 * presente, dentro do tamanho máximo suportado.
	 *
	 * @param value URL a validar
	 * @return a URL normalizada em formato ASCII
	 * @throws DomainValidationException se a URL for ausente, exceder o tamanho
	 *         máximo, não usar HTTP/HTTPS ou for sintaticamente inválida
	 */
	private static String normalizeUrl(String value) {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException("Image URL is required");
		}
		String normalized = value.strip();
		if (normalized.length() > 2048) {
			throw new DomainValidationException("Image URL cannot exceed 2048 characters");
		}
		try {
			URI uri = new URI(normalized);
			String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
			if (!("http".equals(scheme) || "https".equals(scheme)) || uri.getHost() == null) {
				throw new DomainValidationException("Image URL must use HTTP or HTTPS");
			}
			return uri.toASCIIString();
		} catch (URISyntaxException exception) {
			throw new DomainValidationException("Image URL is invalid");
		}
	}

	/** Retorna o identificador da imagem. */
	public UUID id() { return id; }
	/** Retorna o identificador do produto associado. */
	public UUID productId() { return productId; }
	/** Retorna a URL da imagem. */
	public String url() { return url; }
	/** Retorna a posição de ordenação da imagem. */
	public int position() { return position; }
	/** Retorna se esta é a imagem primária do produto. */
	public boolean primary() { return primary; }
}
