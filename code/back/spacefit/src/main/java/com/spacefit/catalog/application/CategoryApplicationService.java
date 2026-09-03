package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.CategoryInput;
import com.spacefit.catalog.application.model.CategoryTreeView;
import com.spacefit.catalog.application.model.CategoryView;
import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.CategoryRepository;
import com.spacefit.catalog.application.port.ProductRepository;
import com.spacefit.catalog.domain.category.Category;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

public class CategoryApplicationService {

	private final CategoryRepository categories;
	private final ProductRepository products;
	private final CatalogIdGenerator ids;
	private final Clock clock;

	public CategoryApplicationService(CategoryRepository categories, ProductRepository products,
			CatalogIdGenerator ids, Clock clock) {
		this.categories = categories;
		this.products = products;
		this.ids = ids;
		this.clock = clock;
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_CATEGORY_CREATE)
	public CategoryView create(CategoryInput input) {
		Objects.requireNonNull(input, "Category input is required");
		Category parent = input.parentId() == null ? null : category(input.parentId());
		Category created = Category.create(ids.generate(), input.name(), input.description(), parent,
				categories.findSiblings(input.parentId()), clock.instant());
		return CategoryView.from(categories.save(created));
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_CATEGORY_UPDATE)
	public CategoryView update(UUID categoryId, CategoryInput input) {
		Objects.requireNonNull(input, "Category input is required");
		Category category = categoryForUpdate(categoryId);
		if (!Objects.equals(category.parentId(), input.parentId())) {
			Category parent = input.parentId() == null ? null : category(input.parentId());
			category.updateAndMove(input.name(), input.description(), parent,
					categories.findSiblings(input.parentId()), clock.instant());
		} else {
			category.update(input.name(), input.description(),
					categories.findSiblings(category.parentId()), clock.instant());
		}
		return CategoryView.from(categories.save(category));
	}

	@Transactional
	@PreAuthorize(CatalogPermissions.HAS_CATEGORY_UPDATE)
	public CategoryView move(UUID categoryId, UUID parentId) {
		Category category = categoryForUpdate(categoryId);
		Category parent = parentId == null ? null : category(parentId);
		category.moveTo(parent, categories.findSiblings(parentId), clock.instant());
		return CategoryView.from(categories.save(category));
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
		return CategoryView.from(categories.save(category));
	}

	@Transactional(readOnly = true)
	public CategoryView get(UUID categoryId) {
		return CategoryView.from(category(categoryId));
	}

	@Transactional(readOnly = true)
	public List<CategoryView> list(boolean activeOnly) {
		return categories.findAll().stream()
				.filter(category -> !activeOnly || category.publiclyVisible())
				.sorted(Comparator.comparing(Category::normalizedName).thenComparing(Category::id))
				.map(CategoryView::from)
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
				.sorted(Comparator.comparing(Category::normalizedName).thenComparing(Category::id))
				.map(category -> treeNode(category, children)).toList();
	}

	private CategoryTreeView treeNode(Category category, Map<UUID, List<Category>> children) {
		List<CategoryTreeView> childViews = new ArrayList<>(children.getOrDefault(category.id(), List.of())
				.stream()
				.sorted(Comparator.comparing(Category::normalizedName).thenComparing(Category::id))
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
}
