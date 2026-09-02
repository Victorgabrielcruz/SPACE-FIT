package com.spacefit.shared;

import java.util.UUID;

/** Provides one stable correlation identifier for the current technical flow. */
public interface CorrelationContext {

	String REQUEST_ATTRIBUTE = CorrelationContext.class.getName() + ".correlationId";

	UUID correlationId();
}
