package com.spacefit.identity.application.port;

import java.util.UUID;

@FunctionalInterface
public interface UuidGenerator {

	UUID generate();
}
