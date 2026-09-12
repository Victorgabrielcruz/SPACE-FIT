package com.spacefit.storefrontcontent.api;

import com.spacefit.storefrontcontent.application.StorefrontHomeApplicationService;
import com.spacefit.storefrontcontent.application.port.StorefrontHomeCache;
import com.spacefit.storefrontcontent.infrastructure.config.StorefrontContentProperties;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Expõe os endpoints HTTP de {@code StorefrontHomeController} e traduz o contrato REST para casos de uso da aplicação. */
@RestController
@RequestMapping("/api/v1/storefront")
public class StorefrontHomeController {

	private final StorefrontHomeApplicationService homes;
	private final CacheControl cacheControl;

	/** Cria o controller e injeta os casos de uso necessários para atender suas rotas. */
	public StorefrontHomeController(StorefrontHomeApplicationService homes,
			StorefrontContentProperties properties) {
		this.homes = homes;
		this.cacheControl = CacheControl.maxAge(properties.getHomeCacheTtl()).cachePublic();
	}

	/** Atende a leitura pública da home, implementando ETag, cache e resposta 304. */
	@GetMapping("/home")
	public ResponseEntity<StorefrontHomeResponse> home(
			@RequestHeader(value = HttpHeaders.IF_NONE_MATCH, required = false) String ifNoneMatch) {
		StorefrontHomeCache.Entry entry = homes.getPublicStorefrontHomeResource();
		if (entry.matches(ifNoneMatch)) {
			return ResponseEntity.status(304).eTag(entry.etag()).cacheControl(cacheControl).build();
		}
		return ResponseEntity.ok().eTag(entry.etag()).cacheControl(cacheControl)
				.body(StorefrontHomeResponse.from(entry.home()));
	}
}
