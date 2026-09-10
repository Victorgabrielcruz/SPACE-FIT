package com.spacefit.catalog.domain.category;

import com.spacefit.catalog.domain.CatalogConflictException;

/**
 * Exceção lançada quando já existe uma categoria com o mesmo nome normalizado
 * entre os irmãos de um mesmo nível da hierarquia, protegendo a invariante de
 * unicidade de nome entre categorias com o mesmo pai.
 */
public final class DuplicateCategoryNameException extends CatalogConflictException {

	/**
	 * Cria a exceção com a mensagem padrão de duplicidade de nome de categoria.
	 */
	public DuplicateCategoryNameException() {
		super("A category with the same name already exists under this parent");
	}
}
