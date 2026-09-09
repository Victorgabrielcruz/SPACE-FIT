package com.spacefit.storefrontcontent.api;

import com.spacefit.catalog.NewArrivalsView;
import com.spacefit.catalog.StorefrontCategoryView;
import com.spacefit.storefrontcontent.application.model.StorefrontHomeView;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import com.spacefit.storefrontcontent.domain.home.HomeSectionType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StorefrontHomeResponse(Instant generatedAt, boolean preview, List<Section> sections,
		List<Warning> warnings) {

	public static StorefrontHomeResponse from(StorefrontHomeView view) {
		return new StorefrontHomeResponse(view.generatedAt(), view.preview(),
				view.sections().stream().map(Section::from).toList(),
				view.warnings().stream().map(Warning::from).toList());
	}

	public record Section(HomeSectionType type, String title, int position, Payload payload) {
		static Section from(StorefrontHomeView.Section section) {
			return new Section(section.type(), section.title(), section.position(),
					StorefrontHomeResponse.payload(section.payload()));
		}
	}

	public sealed interface Payload permits HeroPayload, FeaturedCategoriesPayload,
			NewArrivalsPayload, MusaFitPayload {}

	public record HeroPayload(Hero hero) implements Payload {}
	public record FeaturedCategoriesPayload(List<StorefrontCategoryView> categories) implements Payload {}
	public record NewArrivalsPayload(NewArrivalsView newArrivals) implements Payload {}
	public record MusaFitPayload(List<Musa> features) implements Payload {}

	public record Hero(String eyebrow, String title, String description, String desktopImageUrl,
			String mobileImageUrl, String imageAlt, boolean decorativeImage, FocalPoint focalPoint,
			StorefrontHomeView.ResolvedLink cta) {}

	public record Musa(String name, String subtitle, String quote, String desktopImageUrl,
			String mobileImageUrl, String imageAlt, boolean decorativeImage, FocalPoint focalPoint,
			StorefrontHomeView.ResolvedLink cta) {}

	public record Warning(String code, String message, UUID resourceId) {
		static Warning from(StorefrontHomeView.PreviewWarning warning) {
			return new Warning(warning.code(), warning.message(), warning.resourceId());
		}
	}

	private static Payload payload(StorefrontHomeView.Payload payload) {
		return switch (payload) {
			case StorefrontHomeView.HeroPayload value -> new HeroPayload(hero(value.hero()));
			case StorefrontHomeView.FeaturedCategoriesPayload value ->
					new FeaturedCategoriesPayload(value.categories());
			case StorefrontHomeView.NewArrivalsPayload value -> new NewArrivalsPayload(value.newArrivals());
			case StorefrontHomeView.MusaFitPayload value -> new MusaFitPayload(
					value.features().stream().map(StorefrontHomeResponse::musa).toList());
		};
	}

	private static Hero hero(StorefrontHomeView.Hero hero) {
		if (hero == null) return null;
		return new Hero(hero.eyebrow(), hero.title(), hero.description(), mediaUrl(hero.desktopMediaId()),
				mediaUrl(hero.mobileMediaId()), hero.imageAlt(), hero.decorativeImage(), hero.focalPoint(), hero.cta());
	}

	private static Musa musa(StorefrontHomeView.Musa musa) {
		return new Musa(musa.name(), musa.subtitle(), musa.quote(), mediaUrl(musa.desktopMediaId()),
				mediaUrl(musa.mobileMediaId()), musa.imageAlt(), musa.decorativeImage(), musa.focalPoint(), musa.cta());
	}

	private static String mediaUrl(UUID mediaId) {
		return mediaId == null ? null : "/api/v1/storefront-content/media/" + mediaId + "/content";
	}
}
