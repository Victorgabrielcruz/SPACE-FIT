package com.spacefit.catalog.application.model;

public record ImageUploadCommand(String contentType, byte[] content, int position) {

	public ImageUploadCommand {
		content = content == null ? null : content.clone();
	}

	@Override
	public byte[] content() {
		return content == null ? null : content.clone();
	}
}
