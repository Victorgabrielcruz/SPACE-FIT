package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.CategoryApplicationService;
import com.spacefit.catalog.application.CategoryImageUploadService;
import com.spacefit.catalog.application.model.CategoryImageUploadCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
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
 * Controller REST administrativo responsável por expor os endpoints de gerenciamento de categorias
 * do catálogo (listagem, árvore hierárquica, reordenação, criação, atualização, upload de imagem,
 * movimentação na hierarquia, ativação/desativação e exclusão) sob o path base
 * {@code /api/v1/admin/categories}. Destinado ao painel administrativo autenticado do SpaceFit,
 * com cada operação protegida por permissões específicas verificadas via {@code @PreAuthorize}.
 */
@Validated
@RestController
@RequestMapping("/api/v1/admin/categories")
public class AdminCategoryController {

	private final CategoryApplicationService categories;
	private final CategoryImageUploadService imageUploads;

	/**
	 * @param categories serviço de aplicação de categorias
	 * @param imageUploads serviço de validação e armazenamento de imagens de categoria
	 */
	public AdminCategoryController(CategoryApplicationService categories,
			CategoryImageUploadService imageUploads) {
		this.categories = categories;
		this.imageUploads = imageUploads;
	}

	/**
	 * Lista todas as categorias ativas e inativas do catálogo, em formato plano (sem hierarquia).
	 * Requer a permissão {@code CATALOG_READ}.
	 *
	 * @return lista de categorias convertidas em {@link AdminCategoryResponse} (HTTP 200 OK)
	 */
	@GetMapping
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public List<AdminCategoryResponse> list() {
		return categories.list(false).stream().map(AdminCategoryResponse::from).toList();
	}

	/**
	 * Retorna as categorias organizadas em estrutura de árvore, refletindo os relacionamentos
	 * de categoria pai/filha do catálogo. Requer a permissão {@code CATALOG_READ}.
	 *
	 * @return lista de nós raiz da árvore de categorias, como {@link AdminCategoryTreeResponse}
	 *         (HTTP 200 OK)
	 */
	@GetMapping("/tree")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public List<AdminCategoryTreeResponse> tree() {
		return categories.tree(false).stream().map(AdminCategoryTreeResponse::from).toList();
	}

	/**
	 * Reordena as categorias filhas de um mesmo pai, aplicando a nova ordem informada.
	 * Requer a permissão {@code CATEGORY_UPDATE}.
	 *
	 * @param request corpo da requisição contendo o identificador da categoria pai (ou nulo para
	 *                a raiz) e a lista ordenada dos identificadores das categorias filhas
	 * @return lista de categorias atualizadas com a nova ordem, como {@link AdminCategoryResponse}
	 *         (HTTP 200 OK)
	 * @throws jakarta.validation.ConstraintViolationException se os dados da requisição forem inválidos
	 */
	@PutMapping("/order")
	@PreAuthorize("hasAuthority('CATEGORY_UPDATE')")
	public List<AdminCategoryResponse> reorder(@Valid @RequestBody ReorderCategoriesRequest request) {
		return categories.reorder(request.parentId(), request.orderedCategoryIds()).stream()
				.map(AdminCategoryResponse::from).toList();
	}

	/**
	 * Recupera os detalhes de uma categoria específica pelo seu identificador.
	 * Requer a permissão {@code CATALOG_READ}.
	 *
	 * @param categoryId identificador da categoria informado como variável de path
	 * @return dados da categoria encontrada, como {@link AdminCategoryResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se a categoria não for encontrada
	 *         (traduzido para HTTP 404 Not Found)
	 */
	@GetMapping("/{categoryId}")
	@PreAuthorize("hasAuthority('CATALOG_READ')")
	public AdminCategoryResponse get(@PathVariable UUID categoryId) {
		return AdminCategoryResponse.from(categories.get(categoryId));
	}

	/**
	 * Cria uma nova categoria no catálogo a partir dos dados informados.
	 * Requer a permissão {@code CATEGORY_CREATE}.
	 *
	 * @param request corpo da requisição com os dados necessários para criação da categoria
	 * @return categoria recém-criada, como {@link AdminCategoryResponse} (HTTP 201 Created)
	 * @throws IllegalStateException se já existir uma categoria em conflito (por exemplo, nome
	 *         duplicado), traduzido para HTTP 409 Conflict
	 */
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAuthority('CATEGORY_CREATE')")
	public AdminCategoryResponse create(@Valid @RequestBody CreateCategoryRequest request) {
		return AdminCategoryResponse.from(categories.create(request.toInput()));
	}

	/**
	 * Atualiza os dados de uma categoria existente. Requer a permissão {@code CATEGORY_UPDATE}.
	 *
	 * @param categoryId identificador da categoria a ser atualizada, informado como variável de path
	 * @param request corpo da requisição com os novos dados da categoria
	 * @return categoria atualizada, como {@link AdminCategoryResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se a categoria não for encontrada
	 *         (traduzido para HTTP 404 Not Found)
	 */
	@PutMapping("/{categoryId}")
	@PreAuthorize("hasAuthority('CATEGORY_UPDATE')")
	public AdminCategoryResponse update(@PathVariable UUID categoryId,
			@Valid @RequestBody UpdateCategoryRequest request) {
		return AdminCategoryResponse.from(categories.update(categoryId, request.toInput()));
	}

	/**
	 * Faz o upload de uma imagem para a categoria informada, substituindo a imagem atual, se houver.
	 * Requer a permissão {@code CATEGORY_UPDATE}.
	 *
	 * @param categoryId identificador da categoria, informado como variável de path
	 * @param file arquivo de imagem enviado como {@code multipart/form-data}
	 * @param imageAlt texto alternativo (acessibilidade/SEO) da imagem, enviado como parâmetro de
	 *                 requisição, limitado a 180 caracteres e não pode ser vazio
	 * @return categoria atualizada com a nova imagem, como {@link AdminCategoryResponse} (HTTP 200 OK)
	 * @throws IOException se ocorrer falha na leitura dos bytes do arquivo enviado
	 */
	@PostMapping(path = "/{categoryId}/image/upload", consumes = "multipart/form-data")
	@PreAuthorize("hasAuthority('CATEGORY_UPDATE')")
	public AdminCategoryResponse uploadImage(@PathVariable UUID categoryId,
			@RequestParam("file") MultipartFile file,
			@RequestParam("imageAlt") @NotBlank @Size(max = 180) String imageAlt) throws IOException {
		return AdminCategoryResponse.from(imageUploads.upload(categoryId,
				new CategoryImageUploadCommand(file.getContentType(), file.getBytes(), imageAlt)));
	}

	/**
	 * Move uma categoria para outra posição na hierarquia, alterando seu pai.
	 * Requer a permissão {@code CATEGORY_UPDATE}.
	 *
	 * @param categoryId identificador da categoria a ser movida, informado como variável de path
	 * @param request corpo da requisição contendo o identificador da nova categoria pai (ou nulo
	 *                para movê-la para a raiz)
	 * @return categoria atualizada após a movimentação, como {@link AdminCategoryResponse}
	 *         (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se a categoria ou o novo pai não forem
	 *         encontrados (traduzido para HTTP 404 Not Found)
	 */
	@PatchMapping("/{categoryId}/move")
	@PreAuthorize("hasAuthority('CATEGORY_UPDATE')")
	public AdminCategoryResponse move(@PathVariable UUID categoryId,
			@Valid @RequestBody MoveCategoryRequest request) {
		return AdminCategoryResponse.from(categories.move(categoryId, request.parentId()));
	}

	/**
	 * Ativa ou desativa uma categoria. Requer a permissão {@code CATEGORY_ACTIVATE} quando o campo
	 * {@code active} do corpo da requisição for {@code true}, ou {@code CATEGORY_DEACTIVATE} quando
	 * for {@code false}.
	 *
	 * @param categoryId identificador da categoria, informado como variável de path
	 * @param request corpo da requisição contendo o novo status de ativação desejado
	 * @return categoria com o status atualizado, como {@link AdminCategoryResponse} (HTTP 200 OK)
	 * @throws jakarta.persistence.EntityNotFoundException se a categoria não for encontrada
	 *         (traduzido para HTTP 404 Not Found)
	 */
	@PatchMapping("/{categoryId}/status")
	@PreAuthorize("(T(java.lang.Boolean).TRUE.equals(#request.active) && hasAuthority('CATEGORY_ACTIVATE')) || "
			+ "(T(java.lang.Boolean).FALSE.equals(#request.active) && hasAuthority('CATEGORY_DEACTIVATE'))")
	public AdminCategoryResponse status(@PathVariable UUID categoryId,
			@Valid @RequestBody CategoryStatusRequest request) {
		return AdminCategoryResponse.from(categories.setActive(categoryId, request.active()));
	}

	/**
	 * Remove permanentemente uma categoria do catálogo. Requer a permissão {@code CATEGORY_DELETE}.
	 *
	 * @param categoryId identificador da categoria a ser removida, informado como variável de path
	 * @throws jakarta.persistence.EntityNotFoundException se a categoria não for encontrada
	 *         (traduzido para HTTP 404 Not Found)
	 * @throws IllegalStateException se a categoria não puder ser excluída (por exemplo, por possuir
	 *         produtos ou subcategorias vinculadas), traduzido para HTTP 409 Conflict
	 */
	@DeleteMapping("/{categoryId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasAuthority('CATEGORY_DELETE')")
	public void delete(@PathVariable UUID categoryId) {
		categories.delete(categoryId);
	}
}
