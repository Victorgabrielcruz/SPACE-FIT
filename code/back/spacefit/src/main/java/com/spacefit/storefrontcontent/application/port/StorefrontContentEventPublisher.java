package com.spacefit.storefrontcontent.application.port;

import java.util.UUID;

public interface StorefrontContentEventPublisher {

	void homeContentChanged(UUID correlationId);
}
