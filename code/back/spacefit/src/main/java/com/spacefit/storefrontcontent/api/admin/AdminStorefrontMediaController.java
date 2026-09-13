package com.spacefit.storefrontcontent.api.admin;

import com.spacefit.storefrontcontent.application.StorefrontMediaApplicationService;
import com.spacefit.storefrontcontent.application.command.StorefrontMediaUploadCommand;
import com.spacefit.storefrontcontent.application.model.StorefrontMediaAdminView;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/** Expõe os endpoints HTTP de {@code AdminStorefrontMediaController} e traduz o contrato REST para casos de uso da aplicação. */
@RestController
@Validated
@RequestMapping("/api/v1/admin/storefront-content/media")
public class AdminStorefrontMediaController {

	private final StorefrontMediaApplicationService media;
	/** Cria o controller e injeta os casos de uso necessários para atender suas rotas. */
	public AdminStorefrontMediaController(StorefrontMediaApplicationService media) { this.media = media; }

	/** Lista os recursos administrativos disponíveis. */
	@GetMapping
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_READ')")
	public ResponseEntity<List<StorefrontMediaAdminView>> list() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(media.list());
	}

	/** Entrega os bytes da mídia com tipo de conteúdo, ETag e política de cache apropriados. */
	@GetMapping("/{mediaId}/content")
	@PreAuthorize("hasAuthority('STOREFRONT_CONTENT_READ')")
	public ResponseEntity<byte[]> content(@PathVariable UUID mediaId) {
		var stored = media.read(mediaId);
		return ResponseEntity.ok()
				.cacheControl(CacheControl.noStore())
				.header("Content-Type", stored.contentType())
				.body(stored.content());
	}

	/** Recebe a mídia multipart e delega sua validação e armazenamento ao caso de uso. */
	@PostMapping(value = "/upload", consumes = "multipart/form-data")
	@PreAuthorize("hasAuthority('STOREFRONT_MEDIA_MANAGE')")
	public ResponseEntity<StorefrontMediaAdminView> upload(@RequestParam("file") @NotNull MultipartFile file)
			throws IOException {
		return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
				.body(media.upload(new StorefrontMediaUploadCommand(file.getOriginalFilename(),
						file.getContentType(), file.getBytes())));
	}

	/** Executa a operação HTTP {@code delete} deste contrato. */
	@DeleteMapping("/{mediaId}")
	@PreAuthorize("hasAuthority('STOREFRONT_MEDIA_MANAGE')")
	public ResponseEntity<Void> delete(@PathVariable UUID mediaId) {
		media.removeUnused(mediaId);
		return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
	}
}
