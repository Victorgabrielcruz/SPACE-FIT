package com.spacefit.catalog.domain.category;

import com.spacefit.catalog.domain.DomainValidationException;
import com.spacefit.catalog.domain.TextValues;

import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class Category {

	private final UUID id;
	private String name;
	private String normalizedName;
	private String description;
	private String imageUrl;
	private String imageAlt;
	private Category parent;
	private int position;
	private boolean active;
	private final Instant createdAt;
	private Instant updatedAt;

	private Category(UUID id, String name, String description, String imageUrl, String imageAlt,
			Category parent, int position, boolean active,
			Instant createdAt, Instant updatedAt) {
		this.id = Objects.requireNonNull(id, "Category id is required");
		setName(name);
		this.description = TextValues.optional(description, 500, "Category description");
		setImage(imageUrl, imageAlt);
		this.parent = parent;
		this.position = requirePosition(position);
		this.active = active;
		this.createdAt = Objects.requireNonNull(createdAt, "Category creation timestamp is required");
		this.updatedAt = Objects.requireNonNull(updatedAt, "Category update timestamp is required");
		if (updatedAt.isBefore(createdAt)) {
			throw new DomainValidationException("Category update timestamp cannot precede creation");
		}
		ensureAcyclic(parent);
	}

	public static Category create(UUID id, String name, String description, Category parent,
			Collection<Category> siblings, Instant now) {
		return create(id, name, description, null, null, parent, siblings, now);
	}

	public static Category create(UUID id, String name, String description, String imageUrl,
			String imageAlt, Category parent, Collection<Category> siblings, Instant now) {
		requireActiveParent(parent);
		int position = siblings == null ? 0 : siblings.stream().filter(Objects::nonNull)
				.mapToInt(Category::position).max().orElse(-1) + 1;
		Category category = new Category(id, name, description, imageUrl, imageAlt,
				parent, position, true, now, now);
		category.requireUniqueAmong(siblings, parent);
		return category;
	}

	public static Category restore(UUID id, String name, String description, Category parent,
			int position, boolean active, Instant createdAt, Instant updatedAt) {
		return restore(id, name, description, null, null, parent, position, active, createdAt, updatedAt);
	}

	public static Category restore(UUID id, String name, String description, String imageUrl,
			String imageAlt, Category parent, int position, boolean active,
			Instant createdAt, Instant updatedAt) {
		return new Category(id, name, description, imageUrl, imageAlt, parent, position,
				active, createdAt, updatedAt);
	}

	public static Category restore(UUID id, String name, String description, Category parent,
			boolean active, Instant createdAt, Instant updatedAt) {
		return restore(id, name, description, parent, 0, active, createdAt, updatedAt);
	}

	public void update(String name, String description, Collection<Category> siblings, Instant now) {
		update(name, description, imageUrl, imageAlt, siblings, now);
	}

	public void update(String name, String description, String imageUrl, String imageAlt,
			Collection<Category> siblings, Instant now) {
		String candidateName = normalizeDisplayName(name);
		String candidateKey = normalizeKey(candidateName);
		requireUniqueAmong(siblings, parent, candidateKey);
		requireMutationTime(now);
		this.name = candidateName;
		this.normalizedName = candidateKey;
		this.description = TextValues.optional(description, 500, "Category description");
		setImage(imageUrl, imageAlt);
		this.updatedAt = now;
	}

	public void moveTo(Category newParent, Collection<Category> destinationSiblings, Instant now) {
		ensureAcyclic(newParent);
		if (active) {
			requireActiveParent(newParent);
		}
		requireUniqueAmong(destinationSiblings, newParent);
		if (Objects.equals(parentId(), newParent == null ? null : newParent.id())) {
			return;
		}
		requireMutationTime(now);
		this.parent = newParent;
		this.position = destinationSiblings.stream().filter(Objects::nonNull)
				.mapToInt(Category::position).max().orElse(-1) + 1;
		this.updatedAt = now;
	}

	public void updateAndMove(String name, String description, Category newParent,
			Collection<Category> destinationSiblings, Instant now) {
		updateAndMove(name, description, imageUrl, imageAlt, newParent, destinationSiblings, now);
	}

	public void updateAndMove(String name, String description, String imageUrl, String imageAlt,
			Category newParent, Collection<Category> destinationSiblings, Instant now) {
		String candidateName = normalizeDisplayName(name);
		String candidateKey = normalizeKey(candidateName);
		String candidateDescription = TextValues.optional(description, 500, "Category description");
		String candidateImageUrl = TextValues.optional(imageUrl, 2048, "Category image URL");
		String candidateImageAlt = validateImageAlt(candidateImageUrl, imageAlt);
		ensureAcyclic(newParent);
		if (active) {
			requireActiveParent(newParent);
		}
		requireUniqueAmong(destinationSiblings, newParent, candidateKey);
		requireMutationTime(now);
		this.name = candidateName;
		this.normalizedName = candidateKey;
		this.description = candidateDescription;
		this.imageUrl = candidateImageUrl;
		this.imageAlt = candidateImageAlt;
		this.parent = newParent;
		this.position = destinationSiblings.stream().filter(Objects::nonNull)
				.mapToInt(Category::position).max().orElse(-1) + 1;
		this.updatedAt = now;
	}

	public void reorder(int position, Instant now) {
		int candidate = requirePosition(position);
		if (this.position == candidate) return;
		requireMutationTime(now);
		this.position = candidate;
		this.updatedAt = now;
	}

	private static int requirePosition(int value) {
		if (value < 0) throw new DomainValidationException("Category position cannot be negative");
		return value;
	}

	public void activate(Instant now) {
		if (!active) {
			requireActiveParent(parent);
			requireMutationTime(now);
			active = true;
			updatedAt = now;
		}
	}

	private static void requireActiveParent(Category parent) {
		if (parent != null && !parent.publiclyVisible()) {
			throw new CategoryHierarchyException("Active category requires an active parent hierarchy");
		}
	}

	public void deactivate(boolean hasActiveChildren, boolean hasActiveProducts, Instant now) {
		if (!active) {
			return;
		}
		if (hasActiveChildren || hasActiveProducts) {
			throw new CategoryHierarchyException("Category with active dependents cannot be deactivated");
		}
		requireMutationTime(now);
		active = false;
		updatedAt = now;
	}

	public boolean publiclyVisible() {
		if (!active) {
			return false;
		}
		Set<UUID> visited = new HashSet<>();
		Category current = parent;
		while (current != null) {
			if (!visited.add(current.id) || !current.active) {
				return false;
			}
			current = current.parent;
		}
		return true;
	}

	public boolean hasSameNormalizedName(String candidate) {
		return normalizedName.equals(normalizeKey(candidate));
	}

	private void requireUniqueAmong(Collection<Category> siblings, Category expectedParent) {
		requireUniqueAmong(siblings, expectedParent, normalizedName);
	}

	private void requireUniqueAmong(Collection<Category> siblings, Category expectedParent, String candidateKey) {
		if (siblings == null) {
			throw new DomainValidationException("Category siblings are required for uniqueness validation");
		}
		UUID expectedParentId = expectedParent == null ? null : expectedParent.id;
		boolean duplicate = siblings.stream()
				.filter(Objects::nonNull)
				.filter(category -> !id.equals(category.id))
				.filter(category -> Objects.equals(category.parentId(), expectedParentId))
				.anyMatch(category -> category.normalizedName.equals(candidateKey));
		if (duplicate) {
			throw new DuplicateCategoryNameException();
		}
	}

	private void ensureAcyclic(Category candidateParent) {
		Set<UUID> visited = new HashSet<>();
		Category current = candidateParent;
		while (current != null) {
			if (id.equals(current.id) || !visited.add(current.id)) {
				throw new CategoryHierarchyException("Category hierarchy cannot contain cycles");
			}
			current = current.parent;
		}
	}

	private void setName(String value) {
		this.name = normalizeDisplayName(value);
		this.normalizedName = normalizeKey(name);
	}

	private void setImage(String imageUrl, String imageAlt) {
		String candidateUrl = TextValues.optional(imageUrl, 2048, "Category image URL");
		this.imageUrl = candidateUrl;
		this.imageAlt = validateImageAlt(candidateUrl, imageAlt);
	}

	private static String validateImageAlt(String imageUrl, String imageAlt) {
		String normalizedAlt = TextValues.optional(imageAlt, 180, "Category image alt text");
		if (imageUrl == null && normalizedAlt != null) {
			throw new DomainValidationException("Category image alt text requires an image");
		}
		if (imageUrl != null && normalizedAlt == null) {
			throw new DomainValidationException("Category image requires alt text");
		}
		return normalizedAlt;
	}

	private static String normalizeDisplayName(String value) {
		return TextValues.required(value, 120, "Category name");
	}

	private static String normalizeKey(String value) {
		return normalizeDisplayName(value).toLowerCase(Locale.ROOT);
	}

	private void requireMutationTime(Instant now) {
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Category update timestamp cannot move backwards");
		}
	}

	public UUID id() { return id; }
	public String name() { return name; }
	public String normalizedName() { return normalizedName; }
	public String description() { return description; }
	public String imageUrl() { return imageUrl; }
	public String imageAlt() { return imageAlt; }
	public Category parent() { return parent; }
	public UUID parentId() { return parent == null ? null : parent.id; }
	public int position() { return position; }
	public boolean active() { return active; }
	public Instant createdAt() { return createdAt; }
	public Instant updatedAt() { return updatedAt; }
}
