package com.spacefit.storefrontcontent.infrastructure.persistence;

import com.spacefit.storefrontcontent.application.port.FeaturedCategorySlotRepository;
import com.spacefit.storefrontcontent.domain.categoryspotlight.FeaturedCategorySlot;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
class FeaturedCategorySlotRepositoryAdapter implements FeaturedCategorySlotRepository {

	private final SpringDataFeaturedCategoryRepository slots;
	FeaturedCategorySlotRepositoryAdapter(SpringDataFeaturedCategoryRepository slots) { this.slots = slots; }

	@Override
	public List<FeaturedCategorySlot> findByHomePageId(UUID homePageId) {
		return slots.findByHomePageIdOrderByPositionAscIdAsc(homePageId).stream()
				.map(StorefrontContentPersistenceMapper::featured).toList();
	}

	@Override
	public List<FeaturedCategorySlot> findByHomePageIdForUpdate(UUID homePageId) {
		return slots.findByHomePageIdForUpdate(homePageId).stream()
				.map(StorefrontContentPersistenceMapper::featured).toList();
	}

	@Override
	public List<FeaturedCategorySlot> replace(UUID homePageId, List<FeaturedCategorySlot> replacement) {
		slots.deleteByHomePageId(homePageId);
		slots.flush();
		return slots.saveAllAndFlush(replacement.stream().map(FeaturedCategorySlotEntity::new).toList())
				.stream().map(StorefrontContentPersistenceMapper::featured).toList();
	}

	@Override
	public int removeByCategoryId(UUID categoryId) {
		return slots.deleteByCategoryId(categoryId);
	}
}
