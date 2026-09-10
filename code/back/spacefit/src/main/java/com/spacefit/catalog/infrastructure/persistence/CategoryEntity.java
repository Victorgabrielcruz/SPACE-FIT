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

	/** Construtor exigido pelo provedor JPA. */
	protected CategoryEntity() {}

	/**
	 * @param category categoria de domínio usada para inicializar a entidade
	 * @param parent entidade persistente da categoria pai, ou {@code null}
	 */
	CategoryEntity(Category category, CategoryEntity parent) {
		this.id = category.id();
		apply(category, parent);
	}

	/**
	 * @param category categoria de domínio cujo estado será aplicado
	 * @param parent entidade persistente da categoria pai, ou {@code null}
	 */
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

	/** @return identificador da categoria */
	UUID id() { return id; }
	/** @return nome da categoria */
	String name() { return name; }
	/** @return descrição, ou {@code null} */
	String description() { return description; }
	/** @return URL da imagem, ou {@code null} */
	String imageUrl() { return imageUrl; }
	/** @return texto alternativo da imagem, ou {@code null} */
	String imageAlt() { return imageAlt; }
	/** @return categoria pai persistente, ou {@code null} */
	CategoryEntity parent() { return parent; }
	/** @return identificador da categoria pai, ou {@code null} */
	UUID parentId() { return parent == null ? null : parent.id; }
	/** @return posição entre categorias irmãs */
	int position() { return position; }
	/** @return se a categoria está ativa */
	boolean active() { return active; }
	/** @return instante de criação */
	Instant createdAt() { return createdAt; }
	/** @return instante da última alteração */
	Instant updatedAt() { return updatedAt; }
}
