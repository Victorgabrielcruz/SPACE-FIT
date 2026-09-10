package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.CategoryImageUploadCommand;
import com.spacefit.catalog.application.model.CategoryInput;
import com.spacefit.catalog.application.model.CategoryView;
import com.spacefit.catalog.application.port.CatalogImageStorage;
import com.spacefit.catalog.application.port.CatalogImageStorage.StoredImage;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.Objects;
import java.util.UUID;

/**
 * Serviço de aplicação responsável pelo upload da imagem de uma categoria. Coordena
 * {@link CategoryApplicationService} (para atualizar a categoria com a nova URL da imagem) e
 * o port {@link CatalogImageStorage} (armazenamento externo, ex.: S3), validando o conteúdo
 * enviado através de {@link CatalogImageUploadValidator} antes de persistir a imagem.
 */
public class CategoryImageUploadService {

	private final CategoryApplicationService categories;
	private final CatalogImageStorage storage;
	private final long maximumSize;

	/**
	 * @param categories serviço responsável por associar a imagem à categoria
	 * @param storage armazenamento binário de imagens
	 * @param maximumSize tamanho máximo permitido, em bytes
	 */
	public CategoryImageUploadService(CategoryApplicationService categories,
			CatalogImageStorage storage, long maximumSize) {
		this.categories = categories;
		this.storage = storage;
		this.maximumSize = maximumSize;
	}

	/**
	 * Valida, armazena e associa uma nova imagem à categoria informada. Se a atualização da
	 * categoria falhar após o armazenamento ter sido concluído, a imagem recém-armazenada é
	 * removida para evitar arquivos órfãos no armazenamento externo.
	 *
	 * @param categoryId identificador da categoria
	 * @param command comando contendo o conteúdo, tipo e texto alternativo da imagem
	 * @return a visão da categoria atualizada com a nova imagem
	 * @throws InvalidImageUploadException se o arquivo enviado não for um JPEG/PNG válido ou
	 *         exceder o tamanho máximo permitido
	 * @throws CatalogImageStorageException se o armazenamento externo falhar
	 * @throws CatalogResourceNotFoundException se a categoria não existir
	 */
	@PreAuthorize(CatalogPermissions.HAS_CATEGORY_UPDATE)
	public CategoryView upload(UUID categoryId, CategoryImageUploadCommand command) {
		Objects.requireNonNull(categoryId, "Category id is required");
		Objects.requireNonNull(command, "Category image upload command is required");
		CategoryView category = categories.get(categoryId);
		byte[] content = command.content();
		CatalogImageUploadValidator.validate(command.contentType(), content, maximumSize);
		StoredImage stored = storage.store(categoryId, command.contentType(), content);
		try {
			return categories.update(categoryId, new CategoryInput(category.name(), category.description(),
					stored.url(), command.imageAlt(), category.parentId()));
		} catch (RuntimeException exception) {
			try {
				storage.delete(stored);
			} catch (RuntimeException cleanupFailure) {
				exception.addSuppressed(cleanupFailure);
			}
			throw exception;
		}
	}
}
