package com.spacefit.storefrontcontent.application.command;

import java.util.List;
import java.util.UUID;

/** Transporta, de forma imutável, os dados de {@code SetFeaturedCategoriesCommand} entre a API e a aplicação. */
public record SetFeaturedCategoriesCommand(long expectedHomeVersion, List<UUID> categoryIds) {

	/** Valida e copia defensivamente a seleção ordenada de categorias. */
	public SetFeaturedCategoriesCommand {
		categoryIds = categoryIds == null ? null : List.copyOf(categoryIds);
	}
}
