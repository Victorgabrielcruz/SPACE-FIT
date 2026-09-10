package com.spacefit.catalog.infrastructure.storage;

import com.spacefit.catalog.application.CatalogImageStorageException;
import com.spacefit.catalog.application.CatalogResourceNotFoundException;
import com.spacefit.catalog.application.port.CatalogImageStorage;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.util.UUID;

/**
 * Adapter do port {@link CatalogImageStorage} que implementa o armazenamento de
 * imagens do catálogo usando o Amazon S3 (ou um serviço compatível com a API S3).
 *
 * <p>Cada imagem é armazenada sob a chave {@code catalog/&lt;storageId&gt;}, onde
 * {@code storageId} é um identificador aleatório gerado no momento do armazenamento,
 * e é exposta publicamente através da URL base configurada.</p>
 */
public final class S3CatalogImageStorage implements CatalogImageStorage {

	private static final String KEY_PREFIX = "catalog/";
	private final S3Client s3;
	private final String bucket;
	private final String publicBaseUrl;

	/**
	 * Cria o adapter de armazenamento de imagens do catálogo em S3.
	 *
	 * @param s3 cliente S3 usado para as operações de armazenamento
	 * @param bucket nome do bucket S3 onde as imagens são armazenadas
	 * @param publicBaseUrl URL pública base usada para montar o endereço de acesso às imagens
	 */
	public S3CatalogImageStorage(S3Client s3, String bucket, String publicBaseUrl) {
		this.s3 = s3;
		this.bucket = bucket;
		this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
	}

	/**
	 * Armazena o conteúdo de uma imagem de produto no bucket S3 configurado, sob um
	 * novo identificador de armazenamento gerado aleatoriamente.
	 *
	 * @param productId identificador do produto associado à imagem, gravado como metadado do objeto
	 * @param contentType tipo de conteúdo (MIME type) da imagem
	 * @param content bytes da imagem a serem armazenados
	 * @return referência da imagem armazenada, incluindo seu identificador e URL pública
	 * @throws CatalogImageStorageException se ocorrer uma falha ao gravar o objeto no S3
	 */
	@Override
	public StoredImage store(UUID productId, String contentType, byte[] content) {
		UUID storageId = UUID.randomUUID();
		try {
			s3.putObject(PutObjectRequest.builder()
					.bucket(bucket)
					.key(key(storageId))
					.contentType(contentType)
					.metadata(java.util.Map.of("product-id", productId.toString()))
					.build(), RequestBody.fromBytes(content));
			return new StoredImage(storageId, publicBaseUrl + "/" + storageId);
		} catch (S3Exception exception) {
			throw new CatalogImageStorageException("Could not store the catalog image", exception);
		}
	}

	/**
	 * Lê o conteúdo de uma imagem previamente armazenada no bucket S3 configurado.
	 *
	 * @param storageId identificador de armazenamento da imagem
	 * @return conteúdo da imagem, incluindo seu tipo de conteúdo e bytes
	 * @throws CatalogResourceNotFoundException se a imagem não existir no bucket configurado
	 * @throws CatalogImageStorageException se ocorrer outra falha ao ler o objeto no S3
	 */
	@Override
	public StoredImageContent read(UUID storageId) {
		try {
			ResponseBytes<GetObjectResponse> object = s3.getObjectAsBytes(GetObjectRequest.builder()
					.bucket(bucket).key(key(storageId)).build());
			return new StoredImageContent(object.response().contentType(), object.asByteArray());
		} catch (NoSuchKeyException exception) {
			throw new CatalogResourceNotFoundException("Catalog image", storageId);
		} catch (S3Exception exception) {
			if (exception.statusCode() == 404) {
				throw new CatalogResourceNotFoundException("Catalog image", storageId);
			}
			throw new CatalogImageStorageException("Could not read the catalog image", exception);
		}
	}

	/**
	 * Remove uma imagem previamente armazenada do bucket S3 configurado.
	 *
	 * @param image referência da imagem armazenada a ser removida
	 * @throws CatalogImageStorageException se ocorrer uma falha ao remover o objeto no S3
	 */
	@Override
	public void delete(StoredImage image) {
		try {
			s3.deleteObject(request -> request.bucket(bucket).key(key(image.storageId())));
		} catch (S3Exception exception) {
			throw new CatalogImageStorageException("Could not remove the catalog image", exception);
		}
	}

	/**
	 * Monta a chave do objeto S3 correspondente ao identificador de armazenamento informado.
	 *
	 * @param storageId identificador de armazenamento da imagem
	 * @return chave do objeto no bucket S3
	 */
	private static String key(UUID storageId) {
		return KEY_PREFIX + storageId;
	}
}
