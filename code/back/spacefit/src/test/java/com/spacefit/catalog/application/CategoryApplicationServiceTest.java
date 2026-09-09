package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.CategoryInput;
import com.spacefit.catalog.application.model.CategoryProductCount;
import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.CatalogEventPublisher;
import com.spacefit.catalog.application.port.CatalogSecurityContext;
import com.spacefit.catalog.application.port.CategoryRepository;
import com.spacefit.catalog.application.port.ProductRepository;
import com.spacefit.catalog.domain.category.Category;
import com.spacefit.catalog.domain.category.CategoryHierarchyException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;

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

	@Test
	void listsCategoriesWithCanonicalPathAndAggregatedProductCounts() {
		CategoryRepository categories = mock(CategoryRepository.class);
		ProductRepository products = mock(ProductRepository.class);
		Category root = Category.create(UUID.randomUUID(), "Moda Fitness", null, null, List.of(), NOW);
		Category child = Category.create(UUID.randomUUID(), "Alta Sustentação", null, root, List.of(), NOW);
		when(categories.findAll()).thenReturn(List.of(root, child));
		when(products.countByCategoryIds(List.of(root.id(), child.id()))).thenReturn(Map.of(
				root.id(), new CategoryProductCount(8, 7),
				child.id(), new CategoryProductCount(4, 4)));

		var views = service(categories, products, mock(CatalogIdGenerator.class)).list(false);

		assertEquals(8, views.getFirst().productCount());
		assertEquals(7, views.getFirst().activeProductCount());
		assertEquals("/categoria/moda-fitness/alta-sustentacao", views.get(1).publicPath());
		verify(products).countByCategoryIds(List.of(root.id(), child.id()));
	}

	@Test
	void persistsCompleteSiblingOrder() {
		CategoryRepository categories = mock(CategoryRepository.class);
		ProductRepository products = mock(ProductRepository.class);
		Category first = Category.create(UUID.randomUUID(), "Primeira", null, null, List.of(), NOW);
		Category second = Category.create(UUID.randomUUID(), "Segunda", null, null, List.of(first), NOW);
		when(categories.findSiblings(null)).thenReturn(List.of(first, second));
		when(categories.saveAll(org.mockito.ArgumentMatchers.anyList()))
				.thenAnswer(invocation -> invocation.getArgument(0));

		var reordered = service(categories, products, mock(CatalogIdGenerator.class))
				.reorder(null, List.of(second.id(), first.id()));

		assertEquals(second.id(), reordered.getFirst().id());
		assertEquals(0, reordered.getFirst().position());
		assertEquals(1, reordered.get(1).position());
		verify(categories).saveAll(List.of(second, first));
	}

	@Test
	void publishesCategoryDeletedAfterRemovingAnUnusedCategory() {
		CategoryRepository categories = mock(CategoryRepository.class);
		ProductRepository products = mock(ProductRepository.class);
		CatalogEventPublisher events = mock(CatalogEventPublisher.class);
		CatalogSecurityContext security = mock(CatalogSecurityContext.class);
		Category category = Category.create(UUID.randomUUID(), "Encerrada", null, null, List.of(), NOW);
		UUID actorId = UUID.randomUUID();
		when(categories.findByIdForUpdate(category.id())).thenReturn(Optional.of(category));
		when(categories.existsChild(category.id())).thenReturn(false);
		when(products.existsByCategoryId(category.id())).thenReturn(false);
		when(security.requireActorId()).thenReturn(actorId);

		service(categories, products, mock(CatalogIdGenerator.class), events, security).delete(category.id());

		verify(categories).delete(category);
		verify(events).categoryDeleted(org.mockito.ArgumentMatchers.eq(category.id()),
				org.mockito.ArgumentMatchers.eq(actorId), org.mockito.ArgumentMatchers.any());
	}

	private static CategoryApplicationService service(CategoryRepository categories,
			ProductRepository products, CatalogIdGenerator ids) {
		return service(categories, products, ids, mock(CatalogEventPublisher.class), mock(CatalogSecurityContext.class));
	}

	private static CategoryApplicationService service(CategoryRepository categories,
			ProductRepository products, CatalogIdGenerator ids, CatalogEventPublisher events,
			CatalogSecurityContext security) {
		return new CategoryApplicationService(categories, products, ids, events, security,
				Clock.fixed(NOW.plusSeconds(1), ZoneOffset.UTC));
	}

	private static Category createdCategory(UUID id, Category parent) {
		return Category.create(id, "Camisetas", null, parent, List.of(), NOW);
	}
}
