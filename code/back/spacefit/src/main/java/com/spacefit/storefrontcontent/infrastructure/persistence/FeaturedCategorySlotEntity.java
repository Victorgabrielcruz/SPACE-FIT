package com.spacefit.storefrontcontent.infrastructure.persistence;

import com.spacefit.storefrontcontent.domain.categoryspotlight.FeaturedCategorySlot;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Representa a entidade JPA interna {@code FeaturedCategorySlotEntity}; não deve atravessar a fronteira da infraestrutura. */
@Entity
@Table(name = "featured_category_slot", schema = "storefront_content")
class FeaturedCategorySlotEntity {

	@Id private UUID id;
	@Column(name = "home_page_id", nullable = false) private UUID homePageId;
	@Column(name = "category_id", nullable = false) private UUID categoryId;
	@Column(nullable = false) private int position;
	@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;

	/** Inicializa o adapter com as dependências técnicas necessárias. */
	protected FeaturedCategorySlotEntity() {}
	/** Inicializa o adapter com as dependências técnicas necessárias. */
	FeaturedCategorySlotEntity(FeaturedCategorySlot slot) {
		id = slot.id(); homePageId = slot.homePageId(); categoryId = slot.categoryId();
		position = slot.position(); createdAt = slot.createdAt(); updatedAt = slot.updatedAt();
	}

	/** Retorna o valor persistido de {@code id}. */
	UUID id() { return id; }
	/** Retorna o valor persistido de {@code homePageId}. */
	UUID homePageId() { return homePageId; }
	/** Retorna o valor persistido de {@code categoryId}. */
	UUID categoryId() { return categoryId; }
	/** Retorna o valor persistido de {@code position}. */
	int position() { return position; }
	/** Retorna o valor persistido de {@code createdAt}. */
	Instant createdAt() { return createdAt; }
	/** Retorna o valor persistido de {@code updatedAt}. */
	Instant updatedAt() { return updatedAt; }
}
