package com.spacefit.storefrontcontent.application.model;

import com.spacefit.storefrontcontent.domain.categoryspotlight.FeaturedCategorySlot;
import com.spacefit.storefrontcontent.domain.home.HomePageConfiguration;
import com.spacefit.storefrontcontent.domain.home.HomeSection;
import com.spacefit.storefrontcontent.domain.home.HomeSectionType;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Transporta, de forma imutável, os dados de {@code HomeConfigurationAdminView} entre a API e a aplicação. */
public record HomeConfigurationAdminView(UUID id, long version, Instant createdAt, Instant updatedAt,
		UUID updatedBy, List<Section> sections, List<FeaturedCategory> featuredCategories) {

	/** Copia defensivamente as coleções expostas pela projeção administrativa. */
	public HomeConfigurationAdminView {
		sections = List.copyOf(sections);
		featuredCategories = List.copyOf(featuredCategories);
	}

	/** Converte o objeto de domínio na projeção imutável correspondente. */
	public static HomeConfigurationAdminView from(HomePageConfiguration home,
			List<FeaturedCategorySlot> featuredCategories) {
		return new HomeConfigurationAdminView(home.id(), home.version(), home.createdAt(), home.updatedAt(),
				home.updatedBy(), home.sections().stream().map(Section::from).toList(),
				featuredCategories.stream().sorted(Comparator.comparingInt(FeaturedCategorySlot::position))
						.map(FeaturedCategory::from).toList());
	}

	/** Transporta, de forma imutável, os dados de {@code Section} entre a API e a aplicação. */
	public record Section(UUID id, HomeSectionType type, String title, boolean enabled, int position) {
		/** Converte o objeto de domínio na projeção imutável correspondente. */
		static Section from(HomeSection section) {
			return new Section(section.id(), section.type(), section.title(),
					section.enabled(), section.position());
		}
	}

	/** Transporta, de forma imutável, os dados de {@code FeaturedCategory} entre a API e a aplicação. */
	public record FeaturedCategory(UUID slotId, UUID categoryId, int position) {
		/** Converte o objeto de domínio na projeção imutável correspondente. */
		static FeaturedCategory from(FeaturedCategorySlot slot) {
			return new FeaturedCategory(slot.id(), slot.categoryId(), slot.position());
		}
	}
}
