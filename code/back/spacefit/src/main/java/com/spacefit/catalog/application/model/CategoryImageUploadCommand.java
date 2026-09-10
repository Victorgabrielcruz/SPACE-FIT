package com.spacefit.catalog.application.model;

/**
 * Comando de entrada para upload da imagem de uma categoria, carregando o conteúdo binário
 * do arquivo a ser armazenado (por exemplo, em um bucket S3) e o texto alternativo de acessibilidade.
 *
 * <p>O array {@code content} é defensivamente clonado tanto no construtor compacto quanto no
 * acessor {@link #content()}, evitando que referências externas mutem o conteúdo da imagem
 * após a criação do comando.</p>
 *
 * @param contentType tipo MIME do arquivo de imagem enviado (ex.: {@code image/png})
 * @param content conteúdo binário bruto da imagem da categoria
 * @param imageAlt texto alternativo (acessibilidade/SEO) associado à imagem da categoria
 */
public record CategoryImageUploadCommand(String contentType, byte[] content, String imageAlt) {

	/** Cria o comando preservando o conteúdo binário por cópia defensiva. */
	public CategoryImageUploadCommand {
		content = content == null ? null : content.clone();
	}

	/**
	 * Retorna uma cópia defensiva do conteúdo da imagem.
	 *
	 * @return bytes da imagem, ou {@code null} quando nenhum conteúdo foi informado
	 */
	@Override
	public byte[] content() {
		return content == null ? null : content.clone();
	}
}
