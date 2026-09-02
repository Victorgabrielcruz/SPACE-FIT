package com.spacefit.identity;

import java.util.Optional;
import java.util.UUID;

/** Minimal read boundary exposed by Identity to other modules. */
public interface IdentityQueryApi {

	Optional<IdentityUserStatus> findUserStatus(UUID userId);
}
