package com.spacefit.storefrontcontent.api.admin;

import com.spacefit.storefrontcontent.application.HeroApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Expõe os endpoints HTTP de {@code AdminHeroController} e traduz o contrato REST para casos de uso da aplicação. */
@RestController
@RequestMapping("/api/v1/admin/storefront-content/heroes")
public class AdminHeroController {

	private final HeroApplicationService heroes;
	/** Cria o controller e injeta os casos de uso necessários para atender suas rotas. */
	public AdminHeroController(HeroApplicationService heroes) { this.heroes = heroes; }

	/** Lista os recursos administrativos disponíveis. */
	@GetMapping
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_READ')")
	public ResponseEntity<List<HeroAdminResponse>> list() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(heroes.list().stream().map(HeroAdminResponse::from).toList());
	}

	/** Retorna o recurso administrativo solicitado. */
	@GetMapping("/{heroId}")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_READ')")
	public ResponseEntity<HeroAdminResponse> get(@PathVariable UUID heroId) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(HeroAdminResponse.from(heroes.get(heroId)));
	}

	/** Valida a requisição e cria um novo rascunho editorial. */
	@PostMapping
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_MANAGE')")
	public ResponseEntity<HeroAdminResponse> create(@Valid @RequestBody CreateHeroRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
				.body(HeroAdminResponse.from(heroes.createDraft(request.toCommand())));
	}

	/** Valida a requisição e atualiza o rascunho com controle de versão. */
	@PutMapping("/{heroId}")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_MANAGE')")
	public ResponseEntity<HeroAdminResponse> update(@PathVariable UUID heroId,
			@Valid @RequestBody UpdateHeroRequest request) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(HeroAdminResponse.from(
						heroes.updateDraft(heroId, request.expectedVersion(), request.toCommand())));
	}

	/** Publica o recurso na janela informada, exigindo permissão específica. */
	@PatchMapping("/{heroId}/publish")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_PUBLISH')")
	public ResponseEntity<HeroAdminResponse> publish(@PathVariable UUID heroId,
			@Valid @RequestBody PublicationRequest request) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(HeroAdminResponse.from(heroes.publish(heroId, request.toCommand())));
	}

	/** Arquiva o recurso com controle otimista de concorrência. */
	@PatchMapping("/{heroId}/archive")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_PUBLISH')")
	public ResponseEntity<HeroAdminResponse> archive(@PathVariable UUID heroId,
			@Valid @RequestBody ExpectedVersionRequest request) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(HeroAdminResponse.from(heroes.archive(heroId, request.expectedVersion())));
	}
}
