package com.spacefit.storefrontcontent.application.command;

/** Transporta, de forma imutável, os dados de {@code StorefrontMediaUploadCommand} entre a API e a aplicação. */
public record StorefrontMediaUploadCommand(String originalFileName, String contentType, byte[] content) {

	/** Valida os metadados básicos e copia defensivamente o conteúdo recebido. */
	public StorefrontMediaUploadCommand {
		content = content == null ? null : content.clone();
	}

	/** Retorna uma cópia defensiva dos bytes enviados, ou {@code null} quando ausentes. */
	@Override
	public byte[] content() {
		return content == null ? null : content.clone();
	}
}
