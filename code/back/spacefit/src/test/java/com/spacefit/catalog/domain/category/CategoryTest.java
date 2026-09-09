package com.spacefit.catalog.domain.category;

import com.spacefit.catalog.domain.DomainValidationException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CategoryTest {

	@Test
	void requiresAccessibleAltTextWhenCategoryHasAPublicImage() {
		assertThrows(DomainValidationException.class, () -> Category.create(UUID.randomUUID(),
				"Camisetas", null, "https://cdn.example/category.jpg", null,
				null, List.of(), NOW));

		Category category = Category.create(UUID.randomUUID(), "Camisetas", null,
				"https://cdn.example/category.jpg", "Camisetas fitness", null, List.of(), NOW);

		assertEquals("https://cdn.example/category.jpg", category.imageUrl());
		assertEquals("Camisetas fitness", category.imageAlt());
	}

	private static final Instant NOW = Instant.parse("2026-09-03T00:00:00Z");

	@Test
	void normalizesNameAndRejectsDuplicateSiblingIgnoringCase() {
		Category existing = Category.create(UUID.randomUUID(), " Camisetas ", null, null, List.of(), NOW);

		assertEquals("Camisetas", existing.name());
		assertEquals("camisetas", existing.normalizedName());
		assertThrows(DuplicateCategoryNameException.class,
				() -> Category.create(UUID.randomUUID(), "camisetas", null, null, List.of(existing), NOW));
	}

	@Test
	void allowsSameNameUnderDifferentParents() {
		Category men = category("Masculino", null);
		Category women = category("Feminino", null);
		Category existing = Category.create(UUID.randomUUID(), "Camisetas", null, men, List.of(), NOW);

		Category candidate = Category.create(UUID.randomUUID(), "CAMISETAS", null, women,
				List.of(existing), NOW);

		assertEquals(women.id(), candidate.parentId());
	}

	@Test
	void rejectsDirectAndIndirectHierarchyCycles() {
		Category root = category("Root", null);
		Category child = category("Child", root);
		Category grandchild = category("Grandchild", child);

		assertThrows(CategoryHierarchyException.class,
				() -> root.moveTo(root, List.of(), NOW.plusSeconds(1)));
		assertThrows(CategoryHierarchyException.class,
				() -> root.moveTo(grandchild, List.of(), NOW.plusSeconds(1)));
	}

	@Test
	void visibilityRequiresEveryAncestorToBeActive() {
		Category root = category("Root", null);
		Category child = category("Child", root);
		assertTrue(child.publiclyVisible());

		root.deactivate(false, false, NOW.plusSeconds(1));

		assertFalse(child.publiclyVisible());
	}

	@Test
	void blocksDeactivationWithActiveDependentsAndBackwardTime() {
		Category category = category("Roupas", null);
		assertThrows(CategoryHierarchyException.class,
				() -> category.deactivate(true, false, NOW.plusSeconds(1)));
		assertThrows(CategoryHierarchyException.class,
				() -> category.deactivate(false, true, NOW.plusSeconds(1)));
		assertThrows(DomainValidationException.class,
				() -> category.update("Novo", null, List.of(), NOW.minusSeconds(1)));
	}

	@Test
	void rejectsActiveCategoryBelowAnInactiveHierarchy() {
		Category inactiveParent = Category.restore(UUID.randomUUID(), "Inativa", null, null,
				false, NOW, NOW);

		assertThrows(CategoryHierarchyException.class,
				() -> Category.create(UUID.randomUUID(), "Filha", null, inactiveParent, List.of(), NOW));
		Category active = category("Ativa", null);
		assertThrows(CategoryHierarchyException.class,
				() -> active.moveTo(inactiveParent, List.of(), NOW.plusSeconds(1)));
		Category inactiveChild = Category.restore(UUID.randomUUID(), "Filha inativa", null,
				inactiveParent, false, NOW, NOW);
		assertThrows(CategoryHierarchyException.class,
				() -> inactiveChild.activate(NOW.plusSeconds(1)));
	}

	private static Category category(String name, Category parent) {
		return Category.create(UUID.randomUUID(), name, null, parent, List.of(), NOW);
	}
}
