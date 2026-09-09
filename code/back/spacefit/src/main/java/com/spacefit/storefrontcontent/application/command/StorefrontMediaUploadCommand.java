package com.spacefit.storefrontcontent.application.command;

public record StorefrontMediaUploadCommand(String originalFileName, String contentType, byte[] content) {

	public StorefrontMediaUploadCommand {
		content = content == null ? null : content.clone();
	}

	@Override
	public byte[] content() {
		return content == null ? null : content.clone();
	}
}
