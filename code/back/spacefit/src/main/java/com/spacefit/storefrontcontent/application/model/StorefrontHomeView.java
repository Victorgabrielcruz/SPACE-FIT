package com.spacefit.storefrontcontent.application.model;

import com.spacefit.catalog.NewArrivalsView;
import com.spacefit.catalog.StorefrontCategoryView;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import com.spacefit.storefrontcontent.domain.home.HomeSectionType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StorefrontHomeView(Instant generatedAt, boolean preview, List<Section> sections,
		List<PreviewWarning> warnings) {

	public StorefrontHomeView {
		sections = List.copyOf(sections);
		warnings = List.copyOf(warnings);
	}

	public record Section(HomeSectionType type, String title, int position, Payload payload) {}

	public sealed interface Payload permits HeroPayload, FeaturedCategoriesPayload,
			NewArrivalsPayload, MusaFitPayload {}

	public record HeroPayload(Hero hero) implements Payload {}

	public record FeaturedCategoriesPayload(List<StorefrontCategoryView> categories) implements Payload {
		public FeaturedCategoriesPayload {
			categories = List.copyOf(categories);
		}
	}

	public record NewArrivalsPayload(NewArrivalsView newArrivals) implements Payload {}

	public record MusaFitPayload(List<Musa> features) implements Payload {
		public MusaFitPayload {
			features = List.copyOf(features);
		}
	}

	public record Hero(String eyebrow, String title, String description, UUID desktopMediaId,
			UUID mobileMediaId, String imageAlt, boolean decorativeImage, FocalPoint focalPoint,
			ResolvedLink cta) {}

	public record Musa(String name, String subtitle, String quote, UUID desktopMediaId,
			UUID mobileMediaId, String imageAlt, boolean decorativeImage, FocalPoint focalPoint,
			ResolvedLink cta) {}

	public record ResolvedLink(String label, String href) {}

	public record PreviewWarning(String code, String message, UUID resourceId) {}
}
