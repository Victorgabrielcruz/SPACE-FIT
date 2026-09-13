package com.spacefit.storefrontcontent.api;

import com.spacefit.storefrontcontent.application.StorefrontMediaApplicationService;
import com.spacefit.storefrontcontent.application.port.StorefrontMediaStorage;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.UUID;

/** Expõe os endpoints HTTP de {@code StorefrontMediaContentController} e traduz o contrato REST para casos de uso da aplicação. */
@RestController
@RequestMapping("/api/v1/storefront-content/media")
public class StorefrontMediaContentController {

	private static final CacheControl IMMUTABLE = CacheControl.maxAge(Duration.ofDays(365))
			.cachePublic().immutable();
	private final StorefrontMediaApplicationService media;

	/** Cria o controller e injeta os casos de uso necessários para atender suas rotas. */
	public StorefrontMediaContentController(StorefrontMediaApplicationService media) {
		this.media = media;
	}

	/** Entrega os bytes da mídia com tipo de conteúdo, ETag e política de cache apropriados. */
	@GetMapping("/{mediaId}/content")
	public ResponseEntity<byte[]> content(@PathVariable UUID mediaId,
			@RequestHeader(value = HttpHeaders.IF_NONE_MATCH, required = false) String ifNoneMatch) {
		StorefrontMediaStorage.StoredMediaContent content = media.readPublic(mediaId);
		String etag = content.etag();
		if (etag != null && new StorefrontHomeCacheEntryMatcher(etag).matches(ifNoneMatch)) {
			return ResponseEntity.status(304).eTag(etag).cacheControl(IMMUTABLE).build();
		}
		ResponseEntity.BodyBuilder response = ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(content.contentType())).cacheControl(IMMUTABLE);
		if (etag != null) response.eTag(etag);
		return response.body(content.content());
	}

	/** Representa o DTO imutável {@code StorefrontHomeCacheEntryMatcher} usado pela API de conteúdo da vitrine. */
	private record StorefrontHomeCacheEntryMatcher(String etag) {
		/** Interpreta o cabeçalho If-None-Match e verifica se ele contém o ETag atual. */
		boolean matches(String ifNoneMatch) {
			if (ifNoneMatch == null || ifNoneMatch.isBlank()) return false;
			return java.util.Arrays.stream(ifNoneMatch.split(","))
					.map(String::strip).anyMatch(value -> "*".equals(value) || etag.equals(value));
		}
	}
}
