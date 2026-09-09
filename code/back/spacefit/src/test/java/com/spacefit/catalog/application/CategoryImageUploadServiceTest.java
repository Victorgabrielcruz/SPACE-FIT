package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.CategoryImageUploadCommand;
import com.spacefit.catalog.application.model.CategoryInput;
import com.spacefit.catalog.application.model.CategoryView;
import com.spacefit.catalog.application.port.CatalogImageStorage;
import com.spacefit.catalog.application.port.CatalogImageStorage.StoredImage;
import com.spacefit.catalog.domain.CatalogConflictException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CategoryImageUploadServiceTest {

	private static final UUID CATEGORY_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
	private static final UUID STORAGE_ID = UUID.fromString("20000000-0000-0000-0000-000000000002");
	private static final String URL = "http://localhost:8080/api/v1/catalog/image-content/" + STORAGE_ID;
	private static final byte[] PNG = {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0x01};

	@Test
	void storesImageAndUpdatesTheCategoryWithoutLosingItsFields() {
		CategoryApplicationService categories = mock(CategoryApplicationService.class);
		CatalogImageStorage storage = mock(CatalogImageStorage.class);
		CategoryView existing = category(null, null);
		CategoryView updated = category(URL, "Conjunto esportivo azul");
		when(categories.get(CATEGORY_ID)).thenReturn(existing);
		when(storage.store(CATEGORY_ID, "image/png", PNG)).thenReturn(new StoredImage(STORAGE_ID, URL));
		when(categories.update(CATEGORY_ID, new CategoryInput("Conjuntos", "Looks coordenados", URL,
				"Conjunto esportivo azul", null))).thenReturn(updated);
		CategoryImageUploadService service = new CategoryImageUploadService(categories, storage, 1024);

		CategoryView result = service.upload(CATEGORY_ID,
				new CategoryImageUploadCommand("image/png", PNG, "Conjunto esportivo azul"));

		assertEquals(updated, result);
		verify(storage).store(CATEGORY_ID, "image/png", PNG);
	}

	@Test
	void removesStoredObjectWhenCategoryUpdateFails() {
		CategoryApplicationService categories = mock(CategoryApplicationService.class);
		CatalogImageStorage storage = mock(CatalogImageStorage.class);
		StoredImage stored = new StoredImage(STORAGE_ID, URL);
		when(categories.get(CATEGORY_ID)).thenReturn(category(null, null));
		when(storage.store(CATEGORY_ID, "image/png", PNG)).thenReturn(stored);
		when(categories.update(any(), any())).thenThrow(new CatalogConflictException("conflict"));
		CategoryImageUploadService service = new CategoryImageUploadService(categories, storage, 1024);

		assertThrows(CatalogConflictException.class, () -> service.upload(CATEGORY_ID,
				new CategoryImageUploadCommand("image/png", PNG, "Conjunto esportivo azul")));

		verify(storage).delete(stored);
	}

	@Test
	void rejectsInvalidFilesBeforeStorage() {
		CategoryApplicationService categories = mock(CategoryApplicationService.class);
		CatalogImageStorage storage = mock(CatalogImageStorage.class);
		when(categories.get(CATEGORY_ID)).thenReturn(category(null, null));
		CategoryImageUploadService service = new CategoryImageUploadService(categories, storage, 1024);

		assertThrows(InvalidImageUploadException.class, () -> service.upload(CATEGORY_ID,
				new CategoryImageUploadCommand("image/png", new byte[] {1, 2, 3}, "Imagem")));

		verify(storage, never()).store(any(), any(), any());
	}

	private static CategoryView category(String imageUrl, String imageAlt) {
		return new CategoryView(CATEGORY_ID, "Conjuntos", "Looks coordenados", imageUrl, imageAlt,
				null, 0, "/categoria/conjuntos", 0, 0, true, true, Instant.EPOCH, Instant.EPOCH);
	}
}
