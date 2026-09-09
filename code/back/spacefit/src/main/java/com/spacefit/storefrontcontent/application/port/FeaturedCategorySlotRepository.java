package com.spacefit.storefrontcontent.application.port;

import com.spacefit.storefrontcontent.domain.categoryspotlight.FeaturedCategorySlot;

import java.util.List;
import java.util.UUID;

public interface FeaturedCategorySlotRepository {

	List<FeaturedCategorySlot> findByHomePageId(UUID homePageId);

	List<FeaturedCategorySlot> findByHomePageIdForUpdate(UUID homePageId);

	List<FeaturedCategorySlot> replace(UUID homePageId, List<FeaturedCategorySlot> slots);

	int removeByCategoryId(UUID categoryId);
}
