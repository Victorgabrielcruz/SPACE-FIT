package com.spacefit.storefrontcontent.domain;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

public record PublicationWindow(Instant from, Instant until) {

	public PublicationWindow {
		if (from != null && until != null && !from.isBefore(until)) {
			throw new InvalidPublicationWindowException();
		}
	}

	public static PublicationWindow unbounded() {
		return new PublicationWindow(null, null);
	}

	public boolean includes(Instant instant) {
		Objects.requireNonNull(instant, "Publication reference time is required");
		return (from == null || !instant.isBefore(from)) && (until == null || instant.isBefore(until));
	}

	public boolean includes(Clock clock) {
		return includes(Objects.requireNonNull(clock, "Publication clock is required").instant());
	}
}
