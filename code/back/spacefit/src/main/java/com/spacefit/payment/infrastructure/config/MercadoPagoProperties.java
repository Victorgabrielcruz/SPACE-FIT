package com.spacefit.payment.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/** Private Mercado Pago settings. Never include values in diagnostics or responses. */
@ConfigurationProperties("spacefit.payment.mercado-pago")
public class MercadoPagoProperties {
	private String accessToken;
	private String publicKey;
	private String webhookSecret;
	private String notificationUrl;

	public String getAccessToken() { return accessToken; }
	public void setAccessToken(String accessToken) { this.accessToken = accessToken; }
	public String getPublicKey() { return publicKey; }
	public void setPublicKey(String publicKey) { this.publicKey = publicKey; }
	public String getWebhookSecret() { return webhookSecret; }
	public void setWebhookSecret(String webhookSecret) { this.webhookSecret = webhookSecret; }
	public String getNotificationUrl() { return notificationUrl; }
	public void setNotificationUrl(String notificationUrl) { this.notificationUrl = notificationUrl; }

	public List<String> missingFields() {
		List<String> missing = new ArrayList<>();
		if (blank(accessToken)) missing.add("access-token");
		if (blank(publicKey)) missing.add("public-key");
		if (blank(webhookSecret)) missing.add("webhook-secret");
		if (blank(notificationUrl)) missing.add("notification-url");
		return List.copyOf(missing);
	}

	public boolean isComplete() {
		return missingFields().isEmpty();
	}

	/** Reject supplied but malformed values without echoing credentials. */
	public void validate() {
		validateOpaque("access-token", accessToken);
		validateOpaque("public-key", publicKey);
		validateOpaque("webhook-secret", webhookSecret);
		if (!blank(notificationUrl)) {
			try {
				URI uri = URI.create(notificationUrl);
				if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
						|| uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null
						|| !"/api/v1/payments/webhooks/mercado-pago".equals(uri.getPath())
						|| uri.getHost().equalsIgnoreCase("localhost")) {
					throw new IllegalArgumentException();
				}
			} catch (IllegalArgumentException exception) {
				throw new IllegalStateException("Invalid Mercado Pago notification-url");
			}
		}
	}

	private static void validateOpaque(String field, String value) {
		if (!blank(value) && (value.length() < 8 || !value.equals(value.trim())
				|| value.chars().anyMatch(Character::isWhitespace) || value.contains("..."))) {
			throw new IllegalStateException("Invalid Mercado Pago " + field);
		}
	}

	private static boolean blank(String value) {
		return value == null || value.isBlank();
	}
}
