package com.spacefit.storefrontcontent.api;

import com.spacefit.catalog.NewArrivalsView;
import com.spacefit.catalog.StorefrontCategoryView;
import com.spacefit.storefrontcontent.application.model.StorefrontHomeView;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import com.spacefit.storefrontcontent.domain.home.HomeSectionType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Representa a resposta HTTP imutável {@code StorefrontHomeResponse}, sem expor detalhes internos do domínio. */
public record StorefrontHomeResponse(Instant generatedAt, boolean preview, List<Section> sections,
		List<Warning> warnings) {

	/** Converte a projeção da aplicação no contrato público correspondente. */
	public static StorefrontHomeResponse from(StorefrontHomeView view) {
		return new StorefrontHomeResponse(view.generatedAt(), view.preview(),
				view.sections().stream().map(Section::from).toList(),
				view.warnings().stream().map(Warning::from).toList());
	}

	/** Representa o DTO imutável {@code Section} usado pela API de conteúdo da vitrine. */
	public record Section(HomeSectionType type, String title, int position, Payload payload) {
		/** Converte a projeção da aplicação no contrato público correspondente. */
		static Section from(StorefrontHomeView.Section section) {
			return new Section(section.type(), section.title(), section.position(),
					StorefrontHomeResponse.payload(section.payload()));
		}
	}

	/** Marca a hierarquia fechada de payloads {@code Payload} retornada pela API. */
	public sealed interface Payload permits HeroPayload, FeaturedCategoriesPayload,
			NewArrivalsPayload, MusaFitPayload {}

	/** Representa o DTO imutável {@code HeroPayload} usado pela API de conteúdo da vitrine. */
	public record HeroPayload(Hero hero) implements Payload {}
	/** Representa o DTO imutável {@code FeaturedCategoriesPayload} usado pela API de conteúdo da vitrine. */
	public record FeaturedCategoriesPayload(List<StorefrontCategoryView> categories) implements Payload {}
	/** Representa o DTO imutável {@code NewArrivalsPayload} usado pela API de conteúdo da vitrine. */
	public record NewArrivalsPayload(NewArrivalsView newArrivals) implements Payload {}
	/** Representa o DTO imutável {@code MusaFitPayload} usado pela API de conteúdo da vitrine. */
	public record MusaFitPayload(List<Musa> features) implements Payload {}

	/** Representa o DTO imutável {@code Hero} usado pela API de conteúdo da vitrine. */
	public record Hero(String eyebrow, String title, String description, String desktopImageUrl,
			String mobileImageUrl, String imageAlt, boolean decorativeImage, FocalPoint focalPoint,
			StorefrontHomeView.ResolvedLink cta) {}

	/** Representa o DTO imutável {@code Musa} usado pela API de conteúdo da vitrine. */
	public record Musa(String name, String subtitle, String quote, String desktopImageUrl,
			String mobileImageUrl, String imageAlt, boolean decorativeImage, FocalPoint focalPoint,
			StorefrontHomeView.ResolvedLink cta) {}

	/** Representa o DTO imutável {@code Warning} usado pela API de conteúdo da vitrine. */
	public record Warning(String code, String message, UUID resourceId) {
		/** Converte a projeção da aplicação no contrato público correspondente. */
		static Warning from(StorefrontHomeView.PreviewWarning warning) {
			return new Warning(warning.code(), warning.message(), warning.resourceId());
		}
	}

	/** Executa a operação HTTP {@code payload} deste contrato. */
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

	/** Executa a operação HTTP {@code hero} deste contrato. */
	private static Hero hero(StorefrontHomeView.Hero hero) {
		if (hero == null) return null;
		return new Hero(hero.eyebrow(), hero.title(), hero.description(), mediaUrl(hero.desktopMediaId()),
				mediaUrl(hero.mobileMediaId()), hero.imageAlt(), hero.decorativeImage(), hero.focalPoint(), hero.cta());
	}

	/** Executa a operação HTTP {@code musa} deste contrato. */
	private static Musa musa(StorefrontHomeView.Musa musa) {
		return new Musa(musa.name(), musa.subtitle(), musa.quote(), mediaUrl(musa.desktopMediaId()),
				mediaUrl(musa.mobileMediaId()), musa.imageAlt(), musa.decorativeImage(), musa.focalPoint(), musa.cta());
	}

	/** Executa a operação HTTP {@code mediaUrl} deste contrato. */
	private static String mediaUrl(UUID mediaId) {
		return mediaId == null ? null : "/api/v1/storefront-content/media/" + mediaId + "/content";
	}
}
