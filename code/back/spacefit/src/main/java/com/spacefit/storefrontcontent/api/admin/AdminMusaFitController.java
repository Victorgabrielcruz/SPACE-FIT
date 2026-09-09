package com.spacefit.storefrontcontent.api.admin;

import com.spacefit.storefrontcontent.application.MusaFitApplicationService;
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

@RestController
@RequestMapping("/api/v1/admin/storefront-content/musas")
public class AdminMusaFitController {

	private final MusaFitApplicationService features;
	public AdminMusaFitController(MusaFitApplicationService features) { this.features = features; }

	@GetMapping
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_READ')")
	public ResponseEntity<List<MusaFitAdminResponse>> list() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(features.list().stream().map(MusaFitAdminResponse::from).toList());
	}

	@GetMapping("/{featureId}")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_READ')")
	public ResponseEntity<MusaFitAdminResponse> get(@PathVariable UUID featureId) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(MusaFitAdminResponse.from(features.get(featureId)));
	}

	@PostMapping
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_MANAGE')")
	public ResponseEntity<MusaFitAdminResponse> create(@Valid @RequestBody CreateMusaFitRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
				.body(MusaFitAdminResponse.from(features.createDraft(request.toCommand())));
	}

	@PutMapping("/{featureId}")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_MANAGE')")
	public ResponseEntity<MusaFitAdminResponse> update(@PathVariable UUID featureId,
			@Valid @RequestBody UpdateMusaFitRequest request) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(MusaFitAdminResponse.from(
						features.updateDraft(featureId, request.expectedVersion(), request.toCommand())));
	}

	@PutMapping("/order")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_MANAGE')")
	public ResponseEntity<List<MusaFitAdminResponse>> reorder(
			@Valid @RequestBody ReorderMusaFitRequest request) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(features.reorder(request.toCommand()).stream()
						.map(MusaFitAdminResponse::from).toList());
	}

	@PatchMapping("/{featureId}/publish")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_PUBLISH')")
	public ResponseEntity<MusaFitAdminResponse> publish(@PathVariable UUID featureId,
			@Valid @RequestBody PublicationRequest request) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(MusaFitAdminResponse.from(features.publish(featureId, request.toCommand())));
	}

	@PatchMapping("/{featureId}/archive")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_PUBLISH')")
	public ResponseEntity<MusaFitAdminResponse> archive(@PathVariable UUID featureId,
			@Valid @RequestBody ExpectedVersionRequest request) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(MusaFitAdminResponse.from(features.archive(featureId, request.expectedVersion())));
	}
}
