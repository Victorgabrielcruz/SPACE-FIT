package com.spacefit.storefrontcontent.api.admin;

import com.spacefit.storefrontcontent.api.StorefrontHomeResponse;
import com.spacefit.storefrontcontent.application.StorefrontHomeApplicationService;
import com.spacefit.storefrontcontent.application.model.HomeConfigurationAdminView;
import com.spacefit.storefrontcontent.domain.DomainValidationException;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/** Expõe os endpoints HTTP de {@code AdminStorefrontHomeController} e traduz o contrato REST para casos de uso da aplicação. */
@RestController
@RequestMapping("/api/v1/admin/storefront-content/home")
public class AdminStorefrontHomeController {

	private static final Duration MAX_PREVIEW_DISTANCE = Duration.ofDays(365);
	private final StorefrontHomeApplicationService homes;
	private final Clock clock;

	/** Cria o controller e injeta os casos de uso necessários para atender suas rotas. */
	public AdminStorefrontHomeController(StorefrontHomeApplicationService homes, Clock clock) {
		this.homes = homes;
		this.clock = clock;
	}

	/** Retorna o recurso administrativo solicitado. */
	@GetMapping
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_READ')")
	public ResponseEntity<HomeConfigurationAdminView> get() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(homes.getHomeConfiguration());
	}

	/** Atualiza títulos, visibilidade e ordem de todas as seções da home. */
	@PutMapping("/sections")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_MANAGE')")
	public ResponseEntity<HomeConfigurationAdminView> updateSections(
			@Valid @RequestBody UpdateHomeSectionsRequest request) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(homes.updateHomeSections(request.toCommand()));
	}

	/** Executa a operação HTTP {@code featuredCategories} deste contrato. */
	@PutMapping("/featured-categories")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_MANAGE')")
	public ResponseEntity<HomeConfigurationAdminView> featuredCategories(
			@Valid @RequestBody SetFeaturedCategoriesRequest request) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(homes.setFeaturedCategories(request.toCommand()));
	}

	/** Retorna a pré-visualização administrativa sem permitir cache compartilhado. */
	@GetMapping("/preview")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_READ')")
	public ResponseEntity<StorefrontHomeResponse> preview(@RequestParam(required = false) Instant at) {
		Instant now = clock.instant();
		Instant referenceTime = at == null ? now : at;
		if (Duration.between(now, referenceTime).abs().compareTo(MAX_PREVIEW_DISTANCE) > 0) {
			throw new DomainValidationException("Preview time must be within 365 days of the current time");
		}
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(StorefrontHomeResponse.from(homes.getStorefrontHomePreview(referenceTime)));
	}
}
