package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.CategoryInput;
import com.spacefit.catalog.application.model.CategoryTreeView;
import com.spacefit.catalog.application.model.CategoryView;
import com.spacefit.catalog.application.model.CategoryProductCount;
import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.CatalogEventPublisher;
import com.spacefit.catalog.application.port.CatalogSecurityContext;
import com.spacefit.catalog.application.port.CategoryRepository;
import com.spacefit.catalog.application.port.ProductRepository;
import com.spacefit.catalog.domain.category.Category;
import com.spacefit.catalog.domain.CatalogConflictException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;
import java.util.stream.Collectors;

public class CategoryApplicationService {

	private final CategoryRepository categories;
	private final ProductRepository products;
	private final CatalogIdGenerator ids;
	private final CatalogEventPublisher events;
	private final CatalogSecurityContext security;
	private final Clock clock;

	public CategoryApplicationService(CategoryRepository categories, ProductRepository products,
			CatalogIdGenerator ids, CatalogEventPublisher events, CatalogSecurityContext security, Clock clock) {
		this.categories = categories;
		this.products = products;
		this.ids = ids;
		this.events = events;
		this.security = security;
		this.clock = clock;
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_CATEGORY_CREATE)
	public CategoryView create(CategoryInput input) {
		Objects.requireNonNull(input, "Category input is required");
		Category parent = input.parentId() == null ? null : category(input.parentId());
		Category created = Category.create(ids.generate(), input.name(), input.description(),
				input.imageUrl(), input.imageAlt(), parent,
				categories.findSiblings(input.parentId()), clock.instant());
		Category saved = categories.save(created);
		events.categoriesChanged(saved.updatedAt());
		return view(saved);
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_CATEGORY_UPDATE)
	public CategoryView update(UUID categoryId, CategoryInput input) {
		Objects.requireNonNull(input, "Category input is required");
		Category category = categoryForUpdate(categoryId);
		if (!Objects.equals(category.parentId(), input.parentId())) {
			Category parent = input.parentId() == null ? null : category(input.parentId());
			category.updateAndMove(input.name(), input.description(), input.imageUrl(), input.imageAlt(), parent,
					categories.findSiblings(input.parentId()), clock.instant());
		} else {
			category.update(input.name(), input.description(), input.imageUrl(), input.imageAlt(),
					categories.findSiblings(category.parentId()), clock.instant());
		}
		Category saved = categories.save(category);
		events.categoriesChanged(saved.updatedAt());
		return view(saved);
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_CATEGORY_UPDATE)
	public CategoryView move(UUID categoryId, UUID parentId) {
		Category category = categoryForUpdate(categoryId);
		Category parent = parentId == null ? null : category(parentId);
		category.moveTo(parent, categories.findSiblings(parentId), clock.instant());
		Category saved = categories.save(category);
		events.categoriesChanged(saved.updatedAt());
		return view(saved);
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_CATEGORY_STATUS_PERMISSION)
	public CategoryView setActive(UUID categoryId, boolean active) {
		Category category = categoryForUpdate(categoryId);
		if (active) {
			category.activate(clock.instant());
		} else {
			category.deactivate(categories.existsActiveChild(categoryId),
					products.existsActiveByCategoryId(categoryId), clock.instant());
		}
		Category saved = categories.save(category);
		events.categoriesChanged(saved.updatedAt());
		return view(saved);
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_CATEGORY_DELETE)
	public void delete(UUID categoryId) {
		Category category = categoryForUpdate(categoryId);
		if (categories.existsChild(categoryId) || products.existsByCategoryId(categoryId)) {
			throw new CatalogConflictException(
					"The category has associated products or subcategories and cannot be deleted");
		}
		categories.delete(category);
		events.categoryDeleted(category.id(), security.requireActorId(), clock.instant());
	}

	@Transactional(readOnly = true)
	public CategoryView get(UUID categoryId) {
		return view(category(categoryId));
	}

	@Transactional(readOnly = true)
	public List<CategoryView> list(boolean activeOnly) {
		List<Category> selected = categories.findAll().stream()
				.filter(category -> !activeOnly || category.publiclyVisible())
				.toList();
		Map<UUID, CategoryProductCount> counts = counts(selected);
		return hierarchyOrder(selected).stream()
				.map(category -> CategoryView.from(category,
						counts.getOrDefault(category.id(), CategoryProductCount.ZERO)))
				.toList();
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_CATEGORY_UPDATE)
	public List<CategoryView> reorder(UUID parentId, List<UUID> orderedCategoryIds) {
		Objects.requireNonNull(orderedCategoryIds, "Ordered category ids are required");
		List<Category> siblings = categories.findSiblings(parentId);
		Set<UUID> expected = siblings.stream().map(Category::id).collect(Collectors.toSet());
		Set<UUID> supplied = new HashSet<>(orderedCategoryIds);
		if (orderedCategoryIds.size() != siblings.size() || supplied.size() != orderedCategoryIds.size()
				|| !expected.equals(supplied)) {
			throw new CatalogConflictException("Category order must contain every sibling exactly once");
		}
		Map<UUID, Category> byId = siblings.stream().collect(Collectors.toMap(Category::id, category -> category));
		for (int index = 0; index < orderedCategoryIds.size(); index++) {
			byId.get(orderedCategoryIds.get(index)).reorder(index, clock.instant());
		}
		List<Category> saved = categories.saveAll(orderedCategoryIds.stream().map(byId::get).toList());
		events.categoriesChanged(clock.instant());
		Map<UUID, CategoryProductCount> counts = counts(saved);
		return saved.stream().sorted(categoryOrder())
				.map(category -> CategoryView.from(category,
						counts.getOrDefault(category.id(), CategoryProductCount.ZERO)))
				.toList();
	}

	@Transactional(readOnly = true)
	public List<CategoryTreeView> tree(boolean activeOnly) {
		List<Category> selected = categories.findAll().stream()
				.filter(category -> !activeOnly || category.publiclyVisible())
				.toList();
		Map<UUID, List<Category>> children = selected.stream()
				.filter(category -> category.parentId() != null)
				.collect(Collectors.groupingBy(Category::parentId));
		return selected.stream().filter(category -> category.parentId() == null)
				.sorted(categoryOrder())
				.map(category -> treeNode(category, children)).toList();
	}

	private CategoryTreeView treeNode(Category category, Map<UUID, List<Category>> children) {
		List<CategoryTreeView> childViews = new ArrayList<>(children.getOrDefault(category.id(), List.of())
				.stream()
				.sorted(categoryOrder())
				.map(child -> treeNode(child, children)).toList());
		return new CategoryTreeView(category.id(), category.name(), category.active(), childViews);
	}

	private Category category(UUID id) {
		Objects.requireNonNull(id, "Category id is required");
		return categories.findById(id)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Category", id));
	}

	private Category categoryForUpdate(UUID id) {
		Objects.requireNonNull(id, "Category id is required");
		return categories.findByIdForUpdate(id)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Category", id));
	}

	private CategoryView view(Category category) {
		return CategoryView.from(category, counts(List.of(category)).getOrDefault(category.id(),
				CategoryProductCount.ZERO));
	}

	private Map<UUID, CategoryProductCount> counts(List<Category> selected) {
		if (selected.isEmpty()) return Map.of();
		Map<UUID, CategoryProductCount> result = products.countByCategoryIds(
				selected.stream().map(Category::id).toList());
		return result == null ? Map.of() : result;
	}

	private static Comparator<Category> categoryOrder() {
		return Comparator.comparingInt(Category::position)
				.thenComparing(Category::normalizedName)
				.thenComparing(Category::id);
	}

	private static List<Category> hierarchyOrder(List<Category> selected) {
		Map<UUID, List<Category>> children = selected.stream()
				.filter(category -> category.parentId() != null)
				.collect(Collectors.groupingBy(Category::parentId));
		List<Category> ordered = new ArrayList<>();
		selected.stream().filter(category -> category.parentId() == null).sorted(categoryOrder())
				.forEach(category -> appendHierarchy(category, children, ordered));
		return ordered;
	}

	private static void appendHierarchy(Category category, Map<UUID, List<Category>> children,
			List<Category> ordered) {
		ordered.add(category);
		children.getOrDefault(category.id(), List.of()).stream().sorted(categoryOrder())
				.forEach(child -> appendHierarchy(child, children, ordered));
	}
}
