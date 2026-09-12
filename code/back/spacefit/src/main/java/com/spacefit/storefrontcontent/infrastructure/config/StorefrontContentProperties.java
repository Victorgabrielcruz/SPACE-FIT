package com.spacefit.storefrontcontent.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** Agrupa propriedades externas tipadas e validadas para {@code StorefrontContentProperties}. */
@ConfigurationProperties("spacefit.storefront-content")
public class StorefrontContentProperties {
	private Duration homeCacheTtl = Duration.ofSeconds(60);
	/** Retorna a propriedade configurada correspondente. */
	public Duration getHomeCacheTtl() { return homeCacheTtl; }
	/** Define a propriedade externa correspondente durante o binding de configuração. */
	public void setHomeCacheTtl(Duration homeCacheTtl) { this.homeCacheTtl = homeCacheTtl; }
	/** Valida a coerência e a presença das propriedades obrigatórias. */
	public void validate() {
		if (homeCacheTtl == null || homeCacheTtl.isNegative() || homeCacheTtl.isZero()) {
			throw new IllegalStateException("Storefront home cache TTL must be positive");
		}
	}
}
