package com.spacefit.storefrontcontent.application.port;

import java.util.UUID;

public interface StorefrontTechnicalContext {

	UUID requireActorId();

	UUID correlationId();
}
