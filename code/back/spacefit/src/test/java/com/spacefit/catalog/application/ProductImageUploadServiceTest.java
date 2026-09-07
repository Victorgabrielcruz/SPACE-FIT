package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.ImageUploadCommand;
import com.spacefit.catalog.application.model.ImageView;
import com.spacefit.catalog.application.port.CatalogImageStorage;
import com.spacefit.catalog.application.port.CatalogImageStorage.StoredImage;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductImageUploadServiceTest {

	private static final UUID PRODUCT_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
	private static final UUID STORAGE_ID = UUID.fromString("20000000-0000-0000-0000-000000000002");
	private static final String URL = "http://localhost:8080/api/v1/catalog/image-content/" + STORAGE_ID;
	private static final byte[] JPEG = {(byte) 0xff, (byte) 0xd8, (byte) 0xff, 0x01};

	@Test
	void storesAValidatedImageAndRegistersItsUrlOnTheProduct() {
		ProductApplicationService products = mock(ProductApplicationService.class);
		CatalogImageStorage storage = mock(CatalogImageStorage.class);
		StoredImage stored = new StoredImage(STORAGE_ID, URL);
		ImageView expected = new ImageView(UUID.randomUUID(), PRODUCT_ID, URL, 0, true);
		when(storage.store(PRODUCT_ID, "image/jpeg", JPEG)).thenReturn(stored);
		when(products.addImage(PRODUCT_ID, URL, 0)).thenReturn(expected);
		ProductImageUploadService service = new ProductImageUploadService(products, storage, 1024);

		ImageView result = service.upload(PRODUCT_ID, new ImageUploadCommand("image/jpeg", JPEG, 0));

		assertEquals(expected, result);
		verify(storage).store(PRODUCT_ID, "image/jpeg", JPEG);
		verify(products).addImage(PRODUCT_ID, URL, 0);
	}

	@Test
	void removesTheStoredObjectWhenCatalogRegistrationFails() {
		ProductApplicationService products = mock(ProductApplicationService.class);
		CatalogImageStorage storage = mock(CatalogImageStorage.class);
		StoredImage stored = new StoredImage(STORAGE_ID, URL);
		when(storage.store(PRODUCT_ID, "image/jpeg", JPEG)).thenReturn(stored);
		when(products.addImage(PRODUCT_ID, URL, 0))
				.thenThrow(new CatalogResourceNotFoundException("Product", PRODUCT_ID));
		ProductImageUploadService service = new ProductImageUploadService(products, storage, 1024);

		assertThrows(CatalogResourceNotFoundException.class,
				() -> service.upload(PRODUCT_ID, new ImageUploadCommand("image/jpeg", JPEG, 0)));

		verify(storage).delete(stored);
	}

	@Test
	void rejectsSpoofedOrOversizedFilesBeforeCallingStorage() {
		ProductApplicationService products = mock(ProductApplicationService.class);
		CatalogImageStorage storage = mock(CatalogImageStorage.class);
		ProductImageUploadService service = new ProductImageUploadService(products, storage, 3);

		assertThrows(InvalidImageUploadException.class,
				() -> service.upload(PRODUCT_ID,
						new ImageUploadCommand("image/jpeg", new byte[] {0x01, 0x02, 0x03}, 0)));
		assertThrows(InvalidImageUploadException.class,
				() -> service.upload(PRODUCT_ID, new ImageUploadCommand("image/jpeg", JPEG, 0)));

		verify(storage, never()).store(org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
	}
}
