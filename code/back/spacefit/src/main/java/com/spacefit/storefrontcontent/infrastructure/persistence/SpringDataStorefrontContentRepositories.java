package com.spacefit.storefrontcontent.infrastructure.persistence;

import com.spacefit.storefrontcontent.domain.PublicationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface SpringDataHomeRepository extends JpaRepository<HomePageConfigurationEntity, UUID> {
	Optional<HomePageConfigurationEntity> findByLogicalKey(String logicalKey);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select home from HomePageConfigurationEntity home where home.logicalKey = :logicalKey")
	Optional<HomePageConfigurationEntity> findByLogicalKeyForUpdate(@Param("logicalKey") String logicalKey);
}

interface SpringDataHomeSectionRepository extends JpaRepository<HomeSectionEntity, UUID> {
	List<HomeSectionEntity> findByHomePageIdOrderByPositionAscIdAsc(UUID homePageId);
}

interface SpringDataHeroRepository extends JpaRepository<HeroBannerEntity, UUID> {
	@Query("select hero from HeroBannerEntity hero where hero.id = :id")
	Optional<HeroBannerEntity> findByIdForUpdate(@Param("id") UUID id);

	@Query("""
			select hero from HeroBannerEntity hero
			where hero.status = :published
			  and (hero.publishedFrom is null or hero.publishedFrom <= :referenceTime)
			  and (hero.publishedUntil is null or hero.publishedUntil > :referenceTime)
			order by hero.priority desc, hero.publishedFrom desc nulls last, hero.updatedAt desc, hero.id asc
			""")
	List<HeroBannerEntity> findEffectiveAt(@Param("published") PublicationStatus published,
			@Param("referenceTime") Instant referenceTime);

	@Query("""
			select hero from HeroBannerEntity hero where hero.status <> :archived
			order by hero.priority desc, hero.updatedAt desc, hero.id asc
			""")
	List<HeroBannerEntity> findPreviewCandidates(@Param("archived") PublicationStatus archived);
}

interface SpringDataMusaFitRepository extends JpaRepository<MusaFitFeatureEntity, UUID> {
	@Query("select feature from MusaFitFeatureEntity feature where feature.id = :id")
	Optional<MusaFitFeatureEntity> findByIdForUpdate(@Param("id") UUID id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select feature from MusaFitFeatureEntity feature order by feature.id")
	List<MusaFitFeatureEntity> findAllForUpdate();

	@Query("""
			select feature from MusaFitFeatureEntity feature
			where feature.status = :published
			  and (feature.publishedFrom is null or feature.publishedFrom <= :referenceTime)
			  and (feature.publishedUntil is null or feature.publishedUntil > :referenceTime)
			order by feature.position asc, feature.id asc
			""")
	List<MusaFitFeatureEntity> findEffectiveAt(@Param("published") PublicationStatus published,
			@Param("referenceTime") Instant referenceTime, Pageable page);

	@Query("""
			select feature from MusaFitFeatureEntity feature where feature.status <> :archived
			order by feature.position asc, feature.id asc
			""")
	List<MusaFitFeatureEntity> findPreviewCandidates(@Param("archived") PublicationStatus archived,
			Pageable page);
}

interface SpringDataStorefrontMediaRepository extends JpaRepository<StorefrontMediaEntity, UUID> {
	@Query(value = """
			select exists (
			  select 1 from storefront_content.hero_banner hero
			  where hero.desktop_media_id = :mediaId or hero.mobile_media_id = :mediaId
			  union all
			  select 1 from storefront_content.musa_fit_feature feature
			  where feature.desktop_media_id = :mediaId or feature.mobile_media_id = :mediaId
			)
			""", nativeQuery = true)
	boolean isReferenced(@Param("mediaId") UUID mediaId);

	@Query(value = """
			select exists (
			  select 1 from storefront_content.hero_banner hero
			  where (hero.desktop_media_id = :mediaId or hero.mobile_media_id = :mediaId)
			    and hero.status = 'PUBLISHED'
			    and (hero.published_from is null or hero.published_from <= :referenceTime)
			    and (hero.published_until is null or hero.published_until > :referenceTime)
			  union all
			  select 1 from storefront_content.musa_fit_feature feature
			  where (feature.desktop_media_id = :mediaId or feature.mobile_media_id = :mediaId)
			    and feature.status = 'PUBLISHED'
			    and (feature.published_from is null or feature.published_from <= :referenceTime)
			    and (feature.published_until is null or feature.published_until > :referenceTime)
			)
			""", nativeQuery = true)
	boolean isPubliclyReferenced(@Param("mediaId") UUID mediaId,
			@Param("referenceTime") Instant referenceTime);
}

interface SpringDataFeaturedCategoryRepository extends JpaRepository<FeaturedCategorySlotEntity, UUID> {
	List<FeaturedCategorySlotEntity> findByHomePageIdOrderByPositionAscIdAsc(UUID homePageId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select slot from FeaturedCategorySlotEntity slot
			where slot.homePageId = :homePageId order by slot.id
			""")
	List<FeaturedCategorySlotEntity> findByHomePageIdForUpdate(@Param("homePageId") UUID homePageId);

	void deleteByHomePageId(UUID homePageId);
}
