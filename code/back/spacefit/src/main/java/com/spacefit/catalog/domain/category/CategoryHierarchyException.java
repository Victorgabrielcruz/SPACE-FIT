package com.spacefit.catalog.domain.category;

import com.spacefit.catalog.domain.CatalogConflictException;

/**
 * Exceção lançada quando uma operação sobre a hierarquia de categorias violaria
 * uma invariante estrutural, como a criação de um ciclo na árvore ou a ativação
 * de uma categoria cujo pai não está ativo (visível publicamente).
 */
public final class CategoryHierarchyException extends CatalogConflictException {

	/**
	 * Cria a exceção de hierarquia de categoria com a mensagem descritiva do problema.
	 *
	 * @param message descrição da violação de hierarquia detectada
	 */
	public CategoryHierarchyException(String message) {
		super(message);
	}
}
