package com.spacefit.storefrontcontent.application.port;

import com.spacefit.storefrontcontent.application.model.StorefrontHomeView;

import java.util.Optional;
import java.util.UUID;

public interface StorefrontHomeCache {

	Optional<Entry> get();

	Entry put(StorefrontHomeView home);

	void invalidate(UUID correlationId);

	record Entry(String etag, StorefrontHomeView home) {
		public boolean matches(String ifNoneMatch) {
			if (etag == null || ifNoneMatch == null || ifNoneMatch.isBlank()) return false;
			return java.util.Arrays.stream(ifNoneMatch.split(","))
					.map(String::strip).anyMatch(value -> "*".equals(value) || etag.equals(value));
		}
	}
}
