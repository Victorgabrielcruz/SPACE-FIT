package com.spacefit.catalog.application;

import java.util.Map;

final class CatalogImageUploadValidator {

	private static final Map<String, byte[]> SIGNATURES = Map.of(
			"image/jpeg", new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff},
			"image/png", new byte[] {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a});

	private CatalogImageUploadValidator() {}

	static void validate(String contentType, byte[] content, long maximumSize) {
		if (content == null || content.length == 0) {
			throw new InvalidImageUploadException("Image file is required");
		}
		if (content.length > maximumSize) {
			throw new InvalidImageUploadException("Image file exceeds the maximum allowed size");
		}
		byte[] signature = SIGNATURES.get(contentType);
		if (signature == null || !startsWith(content, signature)) {
			throw new InvalidImageUploadException("Only valid JPEG or PNG images are accepted");
		}
	}

	private static boolean startsWith(byte[] content, byte[] signature) {
		if (content.length < signature.length) return false;
		for (int index = 0; index < signature.length; index++) {
			if (content[index] != signature[index]) return false;
		}
		return true;
	}
}
