package com.spacefit.catalog.application.port;

import java.util.UUID;

@FunctionalInterface
public interface CatalogEventIdGenerator {
	UUID generate();
}
