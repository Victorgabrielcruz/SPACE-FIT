package com.spacefit.storefrontcontent.domain.hero;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

/** Representa {@code HeroBannerSelector} e concentra as regras de negócio relacionadas no módulo de conteúdo da vitrine. */
public final class HeroBannerSelector {

	private static final Comparator<HeroBanner> PUBLIC_ORDER = Comparator
			.comparingInt(HeroBanner::priority).reversed()
			.thenComparing(HeroBanner::publishedFrom, Comparator.nullsLast(Comparator.reverseOrder()))
			.thenComparing(HeroBanner::updatedAt, Comparator.reverseOrder())
			.thenComparing(HeroBanner::id);

	/** Inicializa {@code HeroBannerSelector} e valida as invariantes necessárias. */
	private HeroBannerSelector() {
	}

	/** Executa a operação de domínio {@code select} preservando as invariantes do agregado. */
	public static Optional<HeroBanner> select(Collection<HeroBanner> heroes, Instant referenceTime) {
		Objects.requireNonNull(heroes, "Heroes are required");
		Objects.requireNonNull(referenceTime, "Hero selection time is required");
		return heroes.stream().filter(Objects::nonNull)
				.filter(hero -> hero.effectivelyPublishedAt(referenceTime))
				.sorted(PUBLIC_ORDER).findFirst();
	}

	/** Executa a operação de domínio {@code select} preservando as invariantes do agregado. */
	public static Optional<HeroBanner> select(Collection<HeroBanner> heroes, Clock clock) {
		return select(heroes, Objects.requireNonNull(clock, "Hero selection clock is required").instant());
	}

	/** Executa a operação de domínio {@code selectPreview} preservando as invariantes do agregado. */
	public static Optional<HeroBanner> selectPreview(Collection<HeroBanner> heroes) {
		Objects.requireNonNull(heroes, "Heroes are required");
		return heroes.stream().filter(Objects::nonNull)
				.filter(hero -> hero.status() != com.spacefit.storefrontcontent.domain.PublicationStatus.ARCHIVED)
				.sorted(Comparator.comparingInt(HeroBanner::priority).reversed()
						.thenComparing(HeroBanner::updatedAt, Comparator.reverseOrder())
						.thenComparing(HeroBanner::id))
				.findFirst();
	}
}
