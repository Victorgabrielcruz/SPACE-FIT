package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.CategoryInput;
import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.CategoryRepository;
import com.spacefit.catalog.application.port.ProductRepository;
import com.spacefit.catalog.domain.category.Category;
import com.spacefit.catalog.domain.category.CategoryHierarchyException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CategoryApplicationServiceTest {

	private static final Instant NOW = Instant.parse("2026-09-03T10:00:00Z");

	@Test
	void createsChildAndBuildsSortedTree() {
		CategoryRepository categories = mock(CategoryRepository.class);
		ProductRepository products = mock(ProductRepository.class);
		CatalogIdGenerator ids = mock(CatalogIdGenerator.class);
		UUID rootId = UUID.randomUUID();
		UUID childId = UUID.randomUUID();
		Category root = Category.create(rootId, "Roupas", null, null, List.of(), NOW);
		when(categories.findById(rootId)).thenReturn(Optional.of(root));
		when(categories.findSiblings(rootId)).thenReturn(List.of());
		when(ids.generate()).thenReturn(childId);
		when(categories.save(org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> invocation.getArgument(0));
		CategoryApplicationService service = service(categories, products, ids);

		var created = service.create(new CategoryInput("Camisetas", null, rootId));
		when(categories.findAll()).thenReturn(List.of(createdCategory(created.id(), root), root));
		var tree = service.tree(false);

		assertEquals(rootId, created.parentId());
		assertEquals("Roupas", tree.getFirst().name());
		assertEquals("Camisetas", tree.getFirst().children().getFirst().name());
	}

	@Test
	void blocksCategoryDeactivationWhenActiveProductExists() {
		CategoryRepository categories = mock(CategoryRepository.class);
		ProductRepository products = mock(ProductRepository.class);
		Category category = Category.create(UUID.randomUUID(), "Roupas", null, null, List.of(), NOW);
		when(categories.findByIdForUpdate(category.id())).thenReturn(Optional.of(category));
		when(products.existsActiveByCategoryId(category.id())).thenReturn(true);
		CategoryApplicationService service = service(categories, products, mock(CatalogIdGenerator.class));

		assertThrows(CategoryHierarchyException.class, () -> service.setActive(category.id(), false));
	}

	@Test
	void movesAndRenamesCategoryAtomicallyAgainstDestinationSiblings() {
		CategoryRepository categories = mock(CategoryRepository.class);
		ProductRepository products = mock(ProductRepository.class);
		Category sourceParent = Category.create(UUID.randomUUID(), "Origem", null, null, List.of(), NOW);
		Category destination = Category.create(UUID.randomUUID(), "Destino", null, null, List.of(), NOW);
		Category category = Category.create(UUID.randomUUID(), "Antigo", null, sourceParent, List.of(), NOW);
		when(categories.findByIdForUpdate(category.id())).thenReturn(Optional.of(category));
		when(categories.findById(destination.id())).thenReturn(Optional.of(destination));
		when(categories.findSiblings(destination.id())).thenReturn(List.of());
		when(categories.save(category)).thenReturn(category);

		var view = service(categories, products, mock(CatalogIdGenerator.class)).update(category.id(),
				new CategoryInput("Novo", "Descrição", destination.id()));

		assertEquals(destination.id(), view.parentId());
		assertEquals("Novo", view.name());
		verify(categories).save(category);
	}

	private static CategoryApplicationService service(CategoryRepository categories,
			ProductRepository products, CatalogIdGenerator ids) {
		return new CategoryApplicationService(categories, products, ids,
				Clock.fixed(NOW.plusSeconds(1), ZoneOffset.UTC));
	}

	private static Category createdCategory(UUID id, Category parent) {
		return Category.create(id, "Camisetas", null, parent, List.of(), NOW);
	}
}
