package com.spacefit.shared;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record CurrentActorView(UUID userId, Set<String> authorities) {

	public CurrentActorView {
		userId = Objects.requireNonNull(userId, "Actor user id is required");
		authorities = Set.copyOf(Objects.requireNonNull(authorities, "Actor authorities are required"));
	}

	public boolean hasAuthority(String authority) {
		return authorities.contains(authority);
	}
}
