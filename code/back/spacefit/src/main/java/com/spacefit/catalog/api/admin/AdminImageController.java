package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.ProductApplicationService;
import com.spacefit.catalog.application.ProductImageUploadService;
import com.spacefit.catalog.application.model.ImageUploadCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * Controller REST administrativo responsável pela gestão das imagens vinculadas aos produtos
 * do catálogo (listagem, adição por URL, upload de arquivo, atualização, reordenação, definição
 * de imagem principal e remoção), sob o path base
 * {@code /api/v1/admin/products/{productId}/images}. Destinado ao painel administrativo
 * autenticado do SpaceFit, com cada operação protegida por permissões específicas verificadas
 * via {@code @PreAuthorize}.
 */
@Validated
@RestController
@RequestMapping("/api/v1/admin/products/{productId}/images")
public class AdminImageController {

	private final ProductApplicationService products;
	private final ProductImageUploadService uploads;

	/**
	 * @param products serviço que gerencia os metadados das imagens do produto
	 * @param uploads serviço que valida e armazena o arquivo enviado
	 */
	public AdminImageController(ProductApplicationService products, ProductImageUploadService uploads) {
		this.products = products;
		this.uploads = uploads;
	}

	/**
	 * Lista todas as imagens associadas ao produto informado. Requer a permissão
	 * {@code CATALOG_READ}.
	 *
	 * @param productId identificador do produto, informado como variável de path
	 * @return lista de imagens do produto, como {@link AdminImageResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se o produto não for encontrado
	 *         (traduzido para HTTP 404 Not Found)
	 */
	@GetMapping
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public List<AdminImageResponse> list(@PathVariable UUID productId) {
		return products.get(productId).images().stream().map(AdminImageResponse::from).toList();
	}

	/**
	 * Adiciona uma nova imagem ao produto a partir de uma URL já existente (sem upload de arquivo).
	 * Requer a permissão {@code IMAGE_MANAGE}.
	 *
	 * @param productId identificador do produto, informado como variável de path
	 * @param request corpo da requisição contendo a URL da imagem e a posição de exibição desejada
	 * @return imagem recém-criada, como {@link AdminImageResponse} (HTTP 201 Created)
	 * @throws jakarta.persistence.EntityNotFoundException se o produto não for encontrado
	 *         (traduzido para HTTP 404 Not Found)
	 */
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('IMAGE_MANAGE')")
	public AdminImageResponse add(@PathVariable UUID productId, @Valid @RequestBody AddImageRequest request) {
		return AdminImageResponse.from(products.addImage(productId, request.url(), request.position()));
	}

	/**
	 * Faz o upload de um arquivo de imagem para o produto informado, armazenando-o e associando-o
	 * na posição indicada. Requer a permissão {@code IMAGE_MANAGE}.
	 *
	 * @param productId identificador do produto, informado como variável de path
	 * @param file arquivo de imagem enviado como {@code multipart/form-data}
	 * @param position posição de exibição da imagem entre as demais imagens do produto (valor
	 *                 zero ou positivo), enviada como parâmetro de requisição
	 * @return imagem recém-criada a partir do upload, como {@link AdminImageResponse}
	 *         (HTTP 201 Created)
	 * @throws IOException se ocorrer falha na leitura dos bytes do arquivo enviado
	 * @throws jakarta.persistence.EntityNotFoundException se o produto não for encontrado
	 *         (traduzido para HTTP 404 Not Found)
	 */
	@PostMapping(path = "/upload", consumes = "multipart/form-data")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('IMAGE_MANAGE')")
	public AdminImageResponse upload(@PathVariable UUID productId, @RequestParam MultipartFile file,
			@RequestParam @PositiveOrZero int position) throws IOException {
		return AdminImageResponse.from(uploads.upload(productId,
				new ImageUploadCommand(file.getContentType(), file.getBytes(), position)));
	}

	/**
	 * Atualiza a URL de uma imagem existente do produto. Requer a permissão {@code IMAGE_MANAGE}.
	 *
	 * @param productId identificador do produto, informado como variável de path
	 * @param imageId identificador da imagem a ser atualizada, informado como variável de path
	 * @param request corpo da requisição contendo a nova URL da imagem
	 * @return imagem atualizada, como {@link AdminImageResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se o produto ou a imagem não forem
	 *         encontrados (traduzido para HTTP 404 Not Found)
	 */
	@PutMapping("/{imageId}")
	@PreAuthorize("hasAuthority('IMAGE_MANAGE')")
	public AdminImageResponse update(@PathVariable UUID productId, @PathVariable UUID imageId,
			@Valid @RequestBody UpdateImageRequest request) {
		return AdminImageResponse.from(products.updateImage(productId, imageId, request.url()));
	}

	/**
	 * Reordena as imagens do produto de acordo com a nova ordem de identificadores informada.
	 * Requer a permissão {@code IMAGE_MANAGE}.
	 *
	 * @param productId identificador do produto, informado como variável de path
	 * @param request corpo da requisição contendo a lista ordenada dos identificadores das imagens
	 * @return lista de imagens do produto com a nova ordem, como {@link AdminImageResponse}
	 *         (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se o produto ou alguma das imagens não
	 *         forem encontrados (traduzido para HTTP 404 Not Found)
	 */
	@PutMapping("/order")
	@PreAuthorize("hasAuthority('IMAGE_MANAGE')")
	public List<AdminImageResponse> reorder(@PathVariable UUID productId,
			@Valid @RequestBody ReorderImagesRequest request) {
		return products.reorderImages(productId, request.imageIds()).stream().map(AdminImageResponse::from).toList();
	}

	/**
	 * Define uma imagem como a imagem principal (de destaque) do produto.
	 * Requer a permissão {@code IMAGE_MANAGE}.
	 *
	 * @param productId identificador do produto, informado como variável de path
	 * @param imageId identificador da imagem a ser definida como principal, informado como
	 *                variável de path
	 * @return imagem definida como principal, como {@link AdminImageResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se o produto ou a imagem não forem
	 *         encontrados (traduzido para HTTP 404 Not Found)
	 */
	@PatchMapping("/{imageId}/primary")
	@PreAuthorize("hasAuthority('IMAGE_MANAGE')")
	public AdminImageResponse primary(@PathVariable UUID productId, @PathVariable UUID imageId) {
		return AdminImageResponse.from(products.setPrimaryImage(productId, imageId));
	}

	/**
	 * Remove uma imagem do produto. Requer a permissão {@code IMAGE_MANAGE}.
	 *
	 * @param productId identificador do produto, informado como variável de path
	 * @param imageId identificador da imagem a ser removida, informado como variável de path
	 * @throws jakarta.persistence.EntityNotFoundException se o produto ou a imagem não forem
	 *         encontrados (traduzido para HTTP 404 Not Found)
	 */
	@DeleteMapping("/{imageId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasAuthority('IMAGE_MANAGE')")
	public void remove(@PathVariable UUID productId, @PathVariable UUID imageId) {
		products.removeImage(productId, imageId);
	}
}
