package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.ImageUploadCommand;
import com.spacefit.catalog.application.model.ImageView;
import com.spacefit.catalog.application.port.CatalogImageStorage;
import com.spacefit.catalog.application.port.CatalogImageStorage.StoredImage;
import com.spacefit.catalog.application.port.CatalogImageStorage.StoredImageContent;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.Objects;
import java.util.UUID;

/**
 * Serviço de aplicação responsável pelo upload e leitura da imagem de um produto. Coordena
 * {@link ProductApplicationService} (para associar a imagem armazenada ao produto) e o port
 * {@link CatalogImageStorage} (armazenamento externo, ex.: S3), validando o conteúdo enviado
 * através de {@link CatalogImageUploadValidator} antes de persistir a imagem.
 */
public class ProductImageUploadService {

	private final ProductApplicationService products;
	private final CatalogImageStorage storage;
	private final long maximumSize;

	/**
	 * @param products serviço responsável por associar a imagem ao produto
	 * @param storage armazenamento binário de imagens
	 * @param maximumSize tamanho máximo permitido, em bytes
	 */
	public ProductImageUploadService(ProductApplicationService products, CatalogImageStorage storage,
			long maximumSize) {
		this.products = products;
		this.storage = storage;
		this.maximumSize = maximumSize;
	}

	/**
	 * Valida, armazena e associa uma nova imagem ao produto informado, na posição indicada. Se
	 * a atualização do produto falhar após o armazenamento ter sido concluído, a imagem
	 * recém-armazenada é removida para evitar arquivos órfãos no armazenamento externo.
	 *
	 * @param productId identificador do produto
	 * @param command comando contendo o conteúdo, tipo e posição da imagem
	 * @return a visão da imagem criada e associada ao produto
	 * @throws InvalidImageUploadException se o arquivo enviado não for um JPEG/PNG válido ou
	 *         exceder o tamanho máximo permitido
	 * @throws CatalogImageStorageException se o armazenamento externo falhar
	 * @throws CatalogResourceNotFoundException se o produto não existir
	 */
	@PreAuthorize(CatalogPermissions.HAS_IMAGE_MANAGE)
	public ImageView upload(UUID productId, ImageUploadCommand command) {
		Objects.requireNonNull(command, "Image upload command is required");
		CatalogImageUploadValidator.validate(command.contentType(), command.content(), maximumSize);
		StoredImage stored = storage.store(productId, command.contentType(), command.content());
		try {
			return products.addImage(productId, stored.url(), command.position());
		} catch (RuntimeException exception) {
			try {
				storage.delete(stored);
			} catch (RuntimeException cleanupFailure) {
				exception.addSuppressed(cleanupFailure);
			}
			throw exception;
		}
	}

	/**
	 * Lê o conteúdo binário de uma imagem previamente armazenada, para servir a requisições de
	 * download/exibição.
	 *
	 * @param storageId identificador da imagem no armazenamento externo
	 * @return o conteúdo armazenado da imagem (bytes e metadados)
	 */
	public StoredImageContent read(UUID storageId) {
		return storage.read(storageId);
	}

}
