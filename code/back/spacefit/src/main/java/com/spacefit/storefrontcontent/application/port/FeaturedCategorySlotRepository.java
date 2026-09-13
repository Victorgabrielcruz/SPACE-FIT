package com.spacefit.storefrontcontent.application.port;

import com.spacefit.storefrontcontent.domain.categoryspotlight.FeaturedCategorySlot;

import java.util.List;
import java.util.UUID;

/** Define a porta de persistência para {@code FeaturedCategorySlotRepository} sem acoplar a aplicação à tecnologia de banco. */
public interface FeaturedCategorySlotRepository {

	/** Busca os dados solicitados conforme o contrato da porta. */
	List<FeaturedCategorySlot> findByHomePageId(UUID homePageId);

	/** Busca o agregado com bloqueio de escrita para uma mutação transacional. */
	List<FeaturedCategorySlot> findByHomePageIdForUpdate(UUID homePageId);

	/** Executa a operação de aplicação {@code replace} conforme o contrato desta classe. */
	List<FeaturedCategorySlot> replace(UUID homePageId, List<FeaturedCategorySlot> slots);

	/** Executa a operação de aplicação {@code removeByCategoryId} conforme o contrato desta classe. */
	int removeByCategoryId(UUID categoryId);
}
