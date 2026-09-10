package com.spacefit.catalog.application;

import java.util.Map;

/**
 * Validador utilitário compartilhado pelos serviços de upload de imagem
 * ({@link CategoryImageUploadService} e {@link ProductImageUploadService}). Não orquestra
 * nenhum caso de uso por si só; apenas garante, antes de persistir no armazenamento externo,
 * que o conteúdo enviado é um JPEG ou PNG válido dentro do tamanho máximo permitido, com base
 * na assinatura binária (magic numbers) do arquivo.
 */
final class CatalogImageUploadValidator {

	private static final Map<String, byte[]> SIGNATURES = Map.of(
			"image/jpeg", new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff},
			"image/png", new byte[] {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a});

	/** Impede instanciação de uma classe utilitária sem estado. */
	private CatalogImageUploadValidator() {}

	/**
	 * Valida o conteúdo de uma imagem enviada para upload de categoria ou produto.
	 *
	 * @param contentType tipo de conteúdo declarado do arquivo (ex.: "image/jpeg", "image/png")
	 * @param content bytes brutos do arquivo de imagem enviado
	 * @param maximumSize tamanho máximo permitido, em bytes, para o arquivo
	 * @throws InvalidImageUploadException se o conteúdo estiver ausente/vazio, exceder o
	 *         tamanho máximo permitido, ou não corresponder a uma assinatura JPEG/PNG válida
	 */
	static void validate(String contentType, byte[] content, long maximumSize) {
		if (content == null || content.length == 0) {
			throw new InvalidImageUploadException("Image file is required");
		}
		if (content.length > maximumSize) {
			throw new InvalidImageUploadException("Image file exceeds the maximum allowed size");
		}
		byte[] signature = SIGNATURES.get(contentType);
		if (signature == null || !startsWith(content, signature)) {
			throw new InvalidImageUploadException("Only valid JPEG or PNG images are accepted");
		}
	}

	/** Verifica se o conteúdo do arquivo começa com a assinatura binária esperada. */
	private static boolean startsWith(byte[] content, byte[] signature) {
		if (content.length < signature.length) return false;
		for (int index = 0; index < signature.length; index++) {
			if (content[index] != signature[index]) return false;
		}
		return true;
	}
}
