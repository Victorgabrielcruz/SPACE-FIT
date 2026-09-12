package com.spacefit.storefrontcontent.api.admin;

import com.spacefit.storefrontcontent.application.MusaFitApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Expõe os endpoints HTTP de {@code AdminMusaFitController} e traduz o contrato REST para casos de uso da aplicação. */
@RestController
@RequestMapping("/api/v1/admin/storefront-content/musas")
public class AdminMusaFitController {

	private final MusaFitApplicationService features;
	/** Cria o controller e injeta os casos de uso necessários para atender suas rotas. */
	public AdminMusaFitController(MusaFitApplicationService features) { this.features = features; }

	/** Lista os recursos administrativos disponíveis. */
	@GetMapping
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_READ')")
	public ResponseEntity<List<MusaFitAdminResponse>> list() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(features.list().stream().map(MusaFitAdminResponse::from).toList());
	}

	/** Retorna o recurso administrativo solicitado. */
	@GetMapping("/{featureId}")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_READ')")
	public ResponseEntity<MusaFitAdminResponse> get(@PathVariable UUID featureId) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(MusaFitAdminResponse.from(features.get(featureId)));
	}

	/** Valida a requisição e cria um novo rascunho editorial. */
	@PostMapping
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_MANAGE')")
	public ResponseEntity<MusaFitAdminResponse> create(@Valid @RequestBody CreateMusaFitRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
				.body(MusaFitAdminResponse.from(features.createDraft(request.toCommand())));
	}

	/** Valida a requisição e atualiza o rascunho com controle de versão. */
	@PutMapping("/{featureId}")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_MANAGE')")
	public ResponseEntity<MusaFitAdminResponse> update(@PathVariable UUID featureId,
			@Valid @RequestBody UpdateMusaFitRequest request) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(MusaFitAdminResponse.from(
						features.updateDraft(featureId, request.expectedVersion(), request.toCommand())));
	}

	/** Aplica a nova ordem completa dos recursos ativos. */
	@PutMapping("/order")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_MANAGE')")
	public ResponseEntity<List<MusaFitAdminResponse>> reorder(
			@Valid @RequestBody ReorderMusaFitRequest request) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(features.reorder(request.toCommand()).stream()
						.map(MusaFitAdminResponse::from).toList());
	}

	/** Publica o recurso na janela informada, exigindo permissão específica. */
	@PatchMapping("/{featureId}/publish")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_PUBLISH')")
	public ResponseEntity<MusaFitAdminResponse> publish(@PathVariable UUID featureId,
			@Valid @RequestBody PublicationRequest request) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(MusaFitAdminResponse.from(features.publish(featureId, request.toCommand())));
	}

	/** Arquiva o recurso com controle otimista de concorrência. */
	@PatchMapping("/{featureId}/archive")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_PUBLISH')")
	public ResponseEntity<MusaFitAdminResponse> archive(@PathVariable UUID featureId,
			@Valid @RequestBody ExpectedVersionRequest request) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(MusaFitAdminResponse.from(features.archive(featureId, request.expectedVersion())));
	}

	/** Desarquiva o recurso como rascunho com controle otimista de concorrência. */
	@PatchMapping("/{featureId}/unarchive")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_PUBLISH')")
	public ResponseEntity<MusaFitAdminResponse> unarchive(@PathVariable UUID featureId,
			@Valid @RequestBody ExpectedVersionRequest request) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(MusaFitAdminResponse.from(features.unarchive(featureId, request.expectedVersion())));
	}

	/** Exclui definitivamente um rascunho ou recurso previamente arquivado. */
	@DeleteMapping("/{featureId}")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_MANAGE')")
	public ResponseEntity<Void> delete(@PathVariable UUID featureId,
			@RequestParam @jakarta.validation.constraints.Min(0) long expectedVersion) {
		features.delete(featureId, expectedVersion);
		return ResponseEntity.noContent().build();
	}
}
