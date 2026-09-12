package com.spacefit.storefrontcontent.application.model;

import com.spacefit.catalog.NewArrivalsView;
import com.spacefit.catalog.StorefrontCategoryView;
import com.spacefit.storefrontcontent.domain.FocalPoint;
import com.spacefit.storefrontcontent.domain.home.HomeSectionType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Transporta, de forma imutável, os dados de {@code StorefrontHomeView} entre a API e a aplicação. */
public record StorefrontHomeView(Instant generatedAt, boolean preview, List<Section> sections,
		List<PreviewWarning> warnings) {

	/** Copia defensivamente seções e avisos para preservar a imutabilidade da resposta. */
	public StorefrontHomeView {
		sections = List.copyOf(sections);
		warnings = List.copyOf(warnings);
	}

	/** Transporta, de forma imutável, os dados de {@code Section} entre a API e a aplicação. */
	public record Section(HomeSectionType type, String title, int position, Payload payload) {}

	/** Define o contrato de aplicação {@code Payload}. */
	public sealed interface Payload permits HeroPayload, FeaturedCategoriesPayload,
			NewArrivalsPayload, MusaFitPayload {}

	/** Transporta, de forma imutável, os dados de {@code HeroPayload} entre a API e a aplicação. */
	public record HeroPayload(Hero hero) implements Payload {}

	/** Transporta, de forma imutável, os dados de {@code FeaturedCategoriesPayload} entre a API e a aplicação. */
	public record FeaturedCategoriesPayload(List<StorefrontCategoryView> categories) implements Payload {
		/** Copia defensivamente as categorias retornadas pelo catálogo. */
		public FeaturedCategoriesPayload {
			categories = List.copyOf(categories);
		}
	}

	/** Transporta, de forma imutável, os dados de {@code NewArrivalsPayload} entre a API e a aplicação. */
	public record NewArrivalsPayload(NewArrivalsView newArrivals) implements Payload {}

	/** Transporta, de forma imutável, os dados de {@code MusaFitPayload} entre a API e a aplicação. */
	public record MusaFitPayload(List<Musa> features) implements Payload {
		/** Copia defensivamente os destaques Musa Fit selecionados. */
		public MusaFitPayload {
			features = List.copyOf(features);
		}
	}

	/** Transporta, de forma imutável, os dados de {@code Hero} entre a API e a aplicação. */
	public record Hero(String eyebrow, String title, String description, UUID desktopMediaId,
			UUID mobileMediaId, String imageAlt, boolean decorativeImage, FocalPoint focalPoint,
			ResolvedLink cta) {}

	/** Transporta, de forma imutável, os dados de {@code Musa} entre a API e a aplicação. */
	public record Musa(String name, String subtitle, String quote, UUID desktopMediaId,
			UUID mobileMediaId, String imageAlt, boolean decorativeImage, FocalPoint focalPoint,
			ResolvedLink cta) {}

	/** Transporta, de forma imutável, os dados de {@code ResolvedLink} entre a API e a aplicação. */
	public record ResolvedLink(String label, String href) {}

	/** Transporta, de forma imutável, os dados de {@code PreviewWarning} entre a API e a aplicação. */
	public record PreviewWarning(String code, String message, UUID resourceId) {}
}
