package com.spacefit.storefrontcontent.infrastructure.persistence;

import com.spacefit.storefrontcontent.domain.categoryspotlight.FeaturedCategorySlot;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "featured_category_slot", schema = "storefront_content")
class FeaturedCategorySlotEntity {

	@Id private UUID id;
	@Column(name = "home_page_id", nullable = false) private UUID homePageId;
	@Column(name = "category_id", nullable = false) private UUID categoryId;
	@Column(nullable = false) private int position;
	@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;

	protected FeaturedCategorySlotEntity() {}
	FeaturedCategorySlotEntity(FeaturedCategorySlot slot) {
		id = slot.id(); homePageId = slot.homePageId(); categoryId = slot.categoryId();
		position = slot.position(); createdAt = slot.createdAt(); updatedAt = slot.updatedAt();
	}

	UUID id() { return id; }
	UUID homePageId() { return homePageId; }
	UUID categoryId() { return categoryId; }
	int position() { return position; }
	Instant createdAt() { return createdAt; }
	Instant updatedAt() { return updatedAt; }
}
