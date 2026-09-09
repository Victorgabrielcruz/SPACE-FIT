package com.spacefit.storefrontcontent.application.port;

import java.util.UUID;

public interface StorefrontHomeCache {

	void invalidate(UUID correlationId);
}
