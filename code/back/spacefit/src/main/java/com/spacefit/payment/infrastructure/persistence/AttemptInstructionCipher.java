package com.spacefit.payment.infrastructure.persistence;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;

/** AES-256-GCM with a fresh nonce and attempt-bound authenticated data. Key material never enters the database. */
public final class AttemptInstructionCipher {
	private static final int KEY_BYTES = 32;
	private static final int NONCE_BYTES = 12;
	private static final int TAG_BITS = 128;
	private final SecureRandom random = new SecureRandom();
	private final String keyId;
	private final SecretKeySpec key;

	public AttemptInstructionCipher(String keyId, String base64Key) {
		if ((keyId == null || keyId.isBlank()) && (base64Key == null || base64Key.isBlank())) {
			this.keyId = null;
			this.key = null;
			return;
		}
		if (keyId == null || keyId.isBlank() || !keyId.equals(keyId.trim()) || keyId.length() > 100
				|| base64Key == null || base64Key.isBlank()) {
			throw new IllegalArgumentException("Payment instruction encryption configuration is incomplete or invalid");
		}
		byte[] decoded;
		try {
			decoded = Base64.getDecoder().decode(base64Key);
		} catch (IllegalArgumentException exception) {
			throw new IllegalArgumentException("Payment instruction encryption key must be Base64", exception);
		}
		if (decoded.length != KEY_BYTES) {
			throw new IllegalArgumentException("Payment instruction encryption key must have 32 bytes");
		}
		this.keyId = keyId;
		this.key = new SecretKeySpec(decoded, "AES");
		java.util.Arrays.fill(decoded, (byte) 0);
	}

	public boolean isConfigured() {
		return key != null;
	}

	public Encrypted encrypt(UUID attemptId, byte[] plaintext) {
		requireConfigured();
		byte[] nonce = new byte[NONCE_BYTES];
		random.nextBytes(nonce);
		try {
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, nonce));
			cipher.updateAAD(aad(attemptId));
			return new Encrypted(cipher.doFinal(plaintext), nonce, keyId);
		} catch (GeneralSecurityException exception) {
			throw new IllegalStateException("Payment instruction encryption failed", exception);
		}
	}

	public byte[] decrypt(UUID attemptId, byte[] ciphertext, byte[] nonce, String storedKeyId) {
		requireConfigured();
		if (!keyId.equals(storedKeyId) || nonce == null || nonce.length != NONCE_BYTES) {
			throw new IllegalStateException("Payment instruction encryption key or nonce is unavailable");
		}
		try {
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, nonce));
			cipher.updateAAD(aad(attemptId));
			return cipher.doFinal(ciphertext);
		} catch (GeneralSecurityException exception) {
			throw new IllegalStateException("Payment instruction authentication failed", exception);
		}
	}

	private void requireConfigured() {
		if (key == null) throw new IllegalStateException("Payment instruction encryption is not configured");
	}

	private static byte[] aad(UUID attemptId) {
		if (attemptId == null) throw new IllegalArgumentException("Attempt id is required");
		return ByteBuffer.allocate(16).putLong(attemptId.getMostSignificantBits())
				.putLong(attemptId.getLeastSignificantBits()).array();
	}

	public record Encrypted(byte[] ciphertext, byte[] nonce, String keyId) { }
}
