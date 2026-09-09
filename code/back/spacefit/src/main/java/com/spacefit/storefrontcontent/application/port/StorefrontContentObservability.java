package com.spacefit.storefrontcontent.application.port;

import java.time.Duration;

public interface StorefrontContentObservability {

	StorefrontContentObservability NO_OP = new StorefrontContentObservability() {};

	default void composition(Duration duration, boolean preview) {}
	default void invalidCatalogReference() {}
}
