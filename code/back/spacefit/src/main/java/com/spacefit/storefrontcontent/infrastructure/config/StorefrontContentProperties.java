package com.spacefit.storefrontcontent.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("spacefit.storefront-content")
public class StorefrontContentProperties {
	private Duration homeCacheTtl = Duration.ofSeconds(60);
	public Duration getHomeCacheTtl() { return homeCacheTtl; }
	public void setHomeCacheTtl(Duration homeCacheTtl) { this.homeCacheTtl = homeCacheTtl; }
	public void validate() {
		if (homeCacheTtl == null || homeCacheTtl.isNegative() || homeCacheTtl.isZero()) {
			throw new IllegalStateException("Storefront home cache TTL must be positive");
		}
	}
}
