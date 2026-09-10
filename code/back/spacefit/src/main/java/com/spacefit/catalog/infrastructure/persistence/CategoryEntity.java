package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.domain.category.Category;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;

import java.time.Instant;
import java.util.UUID;

/**
 * Mapeamento JPA da entidade de domínio {@link Category}, representando a persistência de uma
 * categoria hierárquica de produtos (com auto-relacionamento para a categoria pai) na tabela
 * {@code catalog.category}.
 */
@Entity
@Table(name = "category", schema = "catalog")
@BatchSize(size = 50)
class CategoryEntity {

	@Id private UUID id;
	@Column(nullable = false, length = 120) private String name;
	/** Nome normalizado da categoria, usado para garantir unicidade entre categorias irmãs. */
	@Column(name = "normalized_name", nullable = false, length = 120) private String normalizedName;
	@Column(length = 500) private String description;
	@Column(name = "image_url", length = 2048) private String imageUrl;
	@Column(name = "image_alt", length = 180) private String imageAlt;
	/** Categoria pai na hierarquia; {@code null} indica uma categoria raiz. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "parent_id") private CategoryEntity parent;
	@Column(nullable = false) private int position;
	@Column(nullable = false) private boolean active;
	@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;

	protected CategoryEntity() {}

	CategoryEntity(Category category, CategoryEntity parent) {
		this.id = category.id();
		apply(category, parent);
	}

	void apply(Category category, CategoryEntity parent) {
		name = category.name();
		normalizedName = category.normalizedName();
		description = category.description();
		imageUrl = category.imageUrl();
		imageAlt = category.imageAlt();
		this.parent = parent;
		position = category.position();
		active = category.active();
		createdAt = category.createdAt();
		updatedAt = category.updatedAt();
	}

	UUID id() { return id; }
	String name() { return name; }
	String description() { return description; }
	String imageUrl() { return imageUrl; }
	String imageAlt() { return imageAlt; }
	CategoryEntity parent() { return parent; }
	UUID parentId() { return parent == null ? null : parent.id; }
	int position() { return position; }
	boolean active() { return active; }
	Instant createdAt() { return createdAt; }
	Instant updatedAt() { return updatedAt; }
}
