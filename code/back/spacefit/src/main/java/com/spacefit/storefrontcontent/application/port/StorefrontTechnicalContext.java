package com.spacefit.storefrontcontent.application.port;

import java.util.Map;
import java.util.UUID;

public interface StorefrontTechnicalContext {

	UUID requireActorId();

	UUID correlationId();

	void audit(String action, String resourceType, String resourceId, Map<String, String> metadata);
}
