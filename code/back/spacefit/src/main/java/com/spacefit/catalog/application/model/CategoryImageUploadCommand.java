package com.spacefit.catalog.application.model;

public record CategoryImageUploadCommand(String contentType, byte[] content, String imageAlt) {

	public CategoryImageUploadCommand {
		content = content == null ? null : content.clone();
	}

	@Override
	public byte[] content() {
		return content == null ? null : content.clone();
	}
}
