package com.spacefit.payment;

import com.spacefit.payment.domain.PaymentValidationException;

import java.net.URI;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/** Only Pix display fields. Never contains a provider response or payment credential. */
public record PixInstructionsView(UUID paymentId, UUID attemptId, String copyAndPaste,
		String qrCodeBase64, String ticketUrl, Instant expiresAt) {
	public PixInstructionsView {
		if (expiresAt != null) expiresAt = expiresAt.truncatedTo(ChronoUnit.MICROS);
		if (paymentId == null || attemptId == null || copyAndPaste == null
				&& qrCodeBase64 == null && ticketUrl == null) invalid();
		if (copyAndPaste != null && (copyAndPaste.isBlank() || copyAndPaste.length() > 4096
				|| copyAndPaste.chars().anyMatch(Character::isISOControl))) invalid();
		if (qrCodeBase64 != null && (qrCodeBase64.isBlank() || qrCodeBase64.length() > 131072
				|| !qrCodeBase64.matches("[A-Za-z0-9+/]+={0,2}"))) invalid();
		if (ticketUrl != null) {
			try {
				URI uri = URI.create(ticketUrl);
				String host = uri.getHost();
				if (ticketUrl.length() > 2048 || !"https".equalsIgnoreCase(uri.getScheme())
						|| uri.getUserInfo() != null || uri.getFragment() != null || host == null
						|| !(host.equals("mercadopago.com.br")
								|| host.endsWith(".mercadopago.com.br")
								|| host.equals("mercadopago.com")
								|| host.endsWith(".mercadopago.com"))) invalid();
			} catch (IllegalArgumentException exception) {
				invalid();
			}
		}
	}

	private static void invalid() {
		throw new PaymentValidationException("Pix display instructions are invalid");
	}
}
