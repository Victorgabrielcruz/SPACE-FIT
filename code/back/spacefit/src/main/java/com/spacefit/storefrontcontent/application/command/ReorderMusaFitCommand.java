package com.spacefit.storefrontcontent.application.command;

import java.util.List;
import java.util.UUID;

/** Transporta, de forma imutável, os dados de {@code ReorderMusaFitCommand} entre a API e a aplicação. */
public record ReorderMusaFitCommand(List<UUID> orderedIds) {

	/** Valida e copia defensivamente a ordem completa recebida. */
	public ReorderMusaFitCommand {
		orderedIds = orderedIds == null ? null : List.copyOf(orderedIds);
	}
}
