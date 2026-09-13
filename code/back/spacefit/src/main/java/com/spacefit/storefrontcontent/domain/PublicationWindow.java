package com.spacefit.storefrontcontent.domain;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

/** Representa o valor imutável {@code PublicationWindow} usado pelo domínio de conteúdo da vitrine. */
public record PublicationWindow(Instant from, Instant until) {

	/** Valida a janela semiaberta, exigindo início estritamente anterior ao fim. */
	public PublicationWindow {
		if (from != null && until != null && !from.isBefore(until)) {
			throw new InvalidPublicationWindowException();
		}
	}

	/** Cria o valor de domínio correspondente a {@code unbounded}. */
	public static PublicationWindow unbounded() {
		return new PublicationWindow(null, null);
	}

	/** Indica se o instante de referência pertence à janela de publicação. */
	public boolean includes(Instant instant) {
		Objects.requireNonNull(instant, "Publication reference time is required");
		return (from == null || !instant.isBefore(from)) && (until == null || instant.isBefore(until));
	}

	/** Indica se o instante de referência pertence à janela de publicação. */
	public boolean includes(Clock clock) {
		return includes(Objects.requireNonNull(clock, "Publication clock is required").instant());
	}
}
