package com.spacefit.catalog.application.model;

/**
 * Comando de entrada para upload de uma imagem de produto, carregando o conteúdo binário
 * do arquivo e a posição em que a imagem deve ser exibida na galeria do produto.
 *
 * <p>O array {@code content} é defensivamente clonado tanto no construtor compacto quanto no
 * acessor {@link #content()}, evitando que referências externas mutem o conteúdo da imagem
 * após a criação do comando.</p>
 *
 * @param contentType tipo MIME do arquivo de imagem enviado (ex.: {@code image/jpeg})
 * @param content conteúdo binário bruto da imagem do produto
 * @param position posição de exibição da imagem na galeria do produto (0 = primeira/principal)
 */
public record ImageUploadCommand(String contentType, byte[] content, int position) {

	/** Cria o comando preservando o conteúdo binário por cópia defensiva. */
	public ImageUploadCommand {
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
