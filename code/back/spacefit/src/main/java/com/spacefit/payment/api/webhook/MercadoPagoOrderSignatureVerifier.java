package com.spacefit.payment.api.webhook;

import com.spacefit.payment.infrastructure.config.MercadoPagoProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.regex.Pattern;

@Component
public class MercadoPagoOrderSignatureVerifier {
	private static final Pattern ORDER_ID = Pattern.compile("[A-Za-z0-9_-]{1,128}");
	private static final Pattern REQUEST_ID = Pattern.compile("[A-Za-z0-9_-]{1,128}");
	private static final Pattern TIMESTAMP = Pattern.compile("[0-9]{1,20}");
	private static final Pattern DIGEST = Pattern.compile("[0-9a-fA-F]{64}");
	private final MercadoPagoProperties properties;

	public MercadoPagoOrderSignatureVerifier(MercadoPagoProperties properties) {
		this.properties = properties;
	}

	public boolean configured() {
		return properties.getWebhookSecret() != null && !properties.getWebhookSecret().isBlank();
	}

	public String verifiedTimestamp(String orderId, String requestId, String signature) {
		if (!configured() || !matches(ORDER_ID, orderId) || !matches(REQUEST_ID, requestId)
				|| signature == null || signature.length() > 256) return null;

		String timestamp = null;
		String digest = null;
		for (String part : signature.split(",", -1)) {
			String field = part.trim();
			if (field.startsWith("ts=") && timestamp == null) timestamp = field.substring(3);
			else if (field.startsWith("v1=") && digest == null) digest = field.substring(3);
			else return null;
		}
		if (!matches(TIMESTAMP, timestamp) || !matches(DIGEST, digest)) return null;

		// Preserve data.id case: Orders IDs can contain uppercase letters.
		String manifest = "id:" + orderId + ";request-id:" + requestId + ";ts:" + timestamp + ";";
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(properties.getWebhookSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			byte[] expected = mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8));
			byte[] supplied = HexFormat.of().parseHex(digest);
			return MessageDigest.isEqual(expected, supplied) ? timestamp : null;
		} catch (GeneralSecurityException exception) {
			throw new IllegalStateException("HMAC-SHA256 is unavailable", exception);
		}
	}

	private static boolean matches(Pattern pattern, String value) {
		return value != null && pattern.matcher(value).matches();
	}
}
