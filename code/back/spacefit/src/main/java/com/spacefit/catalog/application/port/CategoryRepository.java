package com.spacefit.catalog.application.port;

import com.spacefit.catalog.domain.category.Category;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port de saída (outbound) que abstrai a persistência de categorias do catálogo, implementado
 * por um adapter JPA na camada de infraestrutura.
 */
public interface CategoryRepository {

	/**
	 * Busca uma categoria pelo identificador.
	 *
	 * @param id identificador da categoria
	 * @return a categoria encontrada, ou {@link Optional#empty()} caso não exista
	 */
	Optional<Category> findById(UUID id);

	/**
	 * Busca uma categoria pelo identificador aplicando bloqueio pessimista, garantindo
	 * consistência em operações concorrentes de escrita (ex.: reordenação de categorias).
	 *
	 * @param id identificador da categoria
	 * @return a categoria encontrada, ou {@link Optional#empty()} caso não exista
	 */
	Optional<Category> findByIdForUpdate(UUID id);

	/**
	 * Busca todas as categorias irmãs (mesmo pai) de uma categoria.
	 *
	 * @param parentId identificador da categoria pai, ou {@code null} para buscar categorias raiz
	 * @return lista das categorias irmãs
	 */
	List<Category> findSiblings(UUID parentId);

	/**
	 * Busca todas as categorias cadastradas no catálogo.
	 *
	 * @return lista com todas as categorias
	 */
	List<Category> findAll();

	/**
	 * Verifica se a categoria informada possui pelo menos uma subcategoria ativa.
	 *
	 * @param categoryId identificador da categoria pai
	 * @return {@code true} se existir ao menos uma subcategoria ativa
	 */
	boolean existsActiveChild(UUID categoryId);

	/**
	 * Verifica se a categoria informada possui pelo menos uma subcategoria, independente do status.
	 *
	 * @param categoryId identificador da categoria pai
	 * @return {@code true} se existir ao menos uma subcategoria
	 */
	boolean existsChild(UUID categoryId);

	/**
	 * Remove uma categoria da persistência.
	 *
	 * @param category categoria a ser removida
	 */
	void delete(Category category);

	/**
	 * Persiste uma lista de categorias, útil para operações em lote (ex.: reordenação).
	 *
	 * @param categories categorias a serem persistidas
	 * @return as categorias persistidas, com seus dados atualizados
	 */
	List<Category> saveAll(List<Category> categories);

	/**
	 * Persiste (cria ou atualiza) uma categoria.
	 *
	 * @param category categoria a ser persistida
	 * @return a categoria persistida, com seus dados atualizados
	 */
	Category save(Category category);
}
