package com.spacefit.payment.infrastructure.persistence;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AttemptInstructionCipherTest {
	private static final String TEST_KEY = Base64.getEncoder().encodeToString(new byte[32]);

	@Test
	void usesDistinctNoncesAndBindsCiphertextToAttemptId() {
		AttemptInstructionCipher cipher = new AttemptInstructionCipher("test-key", TEST_KEY);
		UUID attemptId = UUID.randomUUID();
		byte[] token = "temporary-provider-token".getBytes(StandardCharsets.UTF_8);
		var first = cipher.encrypt(attemptId, token);
		var second = cipher.encrypt(attemptId, token);

		assertArrayEquals(token, cipher.decrypt(attemptId, first.ciphertext(), first.nonce(), first.keyId()));
		assertFalse(java.util.Arrays.equals(first.nonce(), second.nonce()));
		assertFalse(java.util.Arrays.equals(token, first.ciphertext()));
		assertThrows(IllegalStateException.class, () -> cipher.decrypt(UUID.randomUUID(),
				first.ciphertext(), first.nonce(), first.keyId()));
		byte[] tampered = first.ciphertext().clone();
		tampered[0] ^= 1;
		assertThrows(IllegalStateException.class, () -> cipher.decrypt(attemptId,
				tampered, first.nonce(), first.keyId()));
	}

	@Test
	void requiresAValidRuntimeKeyOnlyWhenEncryptionIsUsed() {
		AttemptInstructionCipher absent = new AttemptInstructionCipher("", "");
		assertThrows(IllegalStateException.class,
				() -> absent.encrypt(UUID.randomUUID(), new byte[] {1}));
		assertThrows(IllegalArgumentException.class,
				() -> new AttemptInstructionCipher("test-key", ""));
		assertThrows(IllegalArgumentException.class,
				() -> new AttemptInstructionCipher("test-key", "invalid-base64"));
		assertThrows(IllegalArgumentException.class,
				() -> new AttemptInstructionCipher("test-key", Base64.getEncoder().encodeToString(new byte[16])));
	}
}
