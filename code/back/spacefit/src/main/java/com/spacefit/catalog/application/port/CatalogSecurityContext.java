package com.spacefit.catalog.application.port;

import java.util.Map;
import java.util.UUID;

/** Security and audit boundary supplied by the technical infrastructure. */
public interface CatalogSecurityContext {

	UUID requireActorId();

	void audit(String action, String resourceType, UUID resourceId, Map<String, String> metadata);
}
