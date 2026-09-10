package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.application.ProductImageUploadService;
import com.spacefit.catalog.application.port.CatalogImageStorage.StoredImageContent;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.UUID;

/**
 * Controller REST público que expõe o conteúdo binário das imagens do catálogo
 * (produtos), destinado à vitrine (storefront) sem exigir autenticação.
 */
@RestController
@RequestMapping("/api/v1/catalog/image-content")
public class CatalogImageContentController {

	private final ProductImageUploadService uploads;

	/** @param uploads serviço que recupera o conteúdo binário das imagens */
	public CatalogImageContentController(ProductImageUploadService uploads) {
		this.uploads = uploads;
	}

	/**
	 * Retorna o conteúdo binário de uma imagem armazenada, identificada pelo seu
	 * identificador de armazenamento, aplicando cabeçalhos de cache de longa duração.
	 *
	 * @param storageId identificador de armazenamento da imagem
	 * @return resposta HTTP 200 contendo os bytes da imagem, com o {@code Content-Type}
	 *         apropriado e cabeçalhos de cache público imutável por 30 dias
	 * @throws com.spacefit.catalog.application.CatalogResourceNotFoundException se
	 *         não existir imagem armazenada com o identificador informado
	 */
	@GetMapping("/{storageId}")
	public ResponseEntity<byte[]> content(@PathVariable UUID storageId) {
		StoredImageContent image = uploads.read(storageId);
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(image.contentType()))
				.cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic().immutable())
				.body(image.content());
	}
}
