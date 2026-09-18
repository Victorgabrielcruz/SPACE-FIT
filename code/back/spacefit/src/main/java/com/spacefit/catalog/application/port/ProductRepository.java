package com.spacefit.catalog.application.port;

import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.PageResult;
import com.spacefit.catalog.application.model.ProductSearchCriteria;
import com.spacefit.catalog.application.model.CatalogSummaryView;
import com.spacefit.catalog.application.model.CategoryProductCount;
import com.spacefit.catalog.application.model.CatalogColorCount;
import com.spacefit.catalog.domain.product.Product;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.UUID;
import java.time.Instant;

/**
 * Port de saída (outbound) que abstrai a persistência e consulta de produtos do catálogo,
 * implementado por um adapter JPA na camada de infraestrutura.
 */
public interface ProductRepository {

	/**
	 * Busca um produto pelo identificador.
	 *
	 * @param id identificador do produto
	 * @return o produto encontrado, ou {@link Optional#empty()} caso não exista
	 */
	Optional<Product> findById(UUID id);

	/**
	 * Busca um produto pelo identificador aplicando bloqueio pessimista, garantindo consistência
	 * em operações concorrentes de escrita (ex.: reserva/baixa de estoque).
	 *
	 * @param id identificador do produto
	 * @return o produto encontrado, ou {@link Optional#empty()} caso não exista
	 */
	Optional<Product> findByIdForUpdate(UUID id);

	/**
	 * Busca o produto ao qual uma variante pertence.
	 *
	 * @param variantId identificador da variante (SKU)
	 * @return o produto encontrado, ou {@link Optional#empty()} caso a variante não exista
	 */
	Optional<Product> findByVariantId(UUID variantId);

	/**
	 * Busca o produto ao qual uma variante pertence, aplicando bloqueio pessimista.
	 *
	 * @param variantId identificador da variante (SKU)
	 * @return o produto encontrado, ou {@link Optional#empty()} caso a variante não exista
	 */
	Optional<Product> findByVariantIdForUpdate(UUID variantId);

	/**
	 * Busca o produto que contém uma variante com o SKU normalizado informado.
	 *
	 * @param normalizedSku código SKU já normalizado (ex.: maiúsculas, sem espaços)
	 * @return o produto encontrado, ou {@link Optional#empty()} caso nenhum possua esse SKU
	 */
	Optional<Product> findBySku(String normalizedSku);

	/**
	 * Busca o produto que contém uma variante com o código de barras normalizado informado.
	 *
	 * @param normalizedBarcode código de barras já normalizado
	 * @return o produto encontrado, ou {@link Optional#empty()} caso nenhum possua esse código de barras
	 */
	Optional<Product> findByBarcode(String normalizedBarcode);

	/**
	 * Busca os produtos que possuem alguma das variantes informadas.
	 *
	 * @param variantIds identificadores das variantes (SKUs) a buscar
	 * @return lista de produtos correspondentes às variantes informadas
	 */
	List<Product> findByVariantIds(Collection<UUID> variantIds);

	/**
	 * Verifica se existe algum produto ativo associado à categoria informada.
	 *
	 * @param categoryId identificador da categoria
	 * @return {@code true} se existir ao menos um produto ativo associado à categoria
	 */
	boolean existsActiveByCategoryId(UUID categoryId);

	/**
	 * Verifica se existe algum produto associado à categoria informada, independente do status.
	 *
	 * @param categoryId identificador da categoria
	 * @return {@code true} se existir ao menos um produto associado à categoria
	 */
	boolean existsByCategoryId(UUID categoryId);

	/**
	 * Conta, para cada categoria informada, a quantidade total e ativa de produtos associados.
	 *
	 * @param categoryIds identificadores das categorias a contar
	 * @return mapa de identificador de categoria para sua respectiva contagem de produtos
	 */
	Map<UUID, CategoryProductCount> countByCategoryIds(Collection<UUID> categoryIds);

	/**
	 * Agrega as cores disponíveis em produtos e variantes ativos das categorias informadas.
	 *
	 * @param categoryIds categorias públicas consideradas na consulta
	 * @return cores disponíveis com a quantidade de produtos distintos
	 */
	List<CatalogColorCount> countActiveColorsByCategoryIds(Collection<UUID> categoryIds);

	/**
	 * Verifica se já existe uma variante cadastrada com o SKU normalizado informado, excluindo
	 * uma variante específica da verificação (útil em atualizações).
	 *
	 * @param normalizedSku código SKU já normalizado a verificar
	 * @param excludedVariantId identificador de variante a ser ignorada na verificação, ou {@code null}
	 * @return {@code true} se o SKU já estiver em uso por outra variante
	 */
	boolean existsSku(String normalizedSku, UUID excludedVariantId);

	/**
	 * Verifica se já existe uma variante cadastrada com o código de barras normalizado informado,
	 * excluindo uma variante específica da verificação (útil em atualizações).
	 *
	 * @param normalizedBarcode código de barras já normalizado a verificar
	 * @param excludedVariantId identificador de variante a ser ignorada na verificação, ou {@code null}
	 * @return {@code true} se o código de barras já estiver em uso por outra variante
	 */
	boolean existsBarcode(String normalizedBarcode, UUID excludedVariantId);

	/**
	 * Persiste (cria ou atualiza) um produto, incluindo suas variantes e imagens.
	 *
	 * @param product produto a ser persistido
	 * @return o produto persistido, com seus dados atualizados
	 */
	Product save(Product product);

	/**
	 * Remove a marcação de variante primária/principal de uma variante específica.
	 *
	 * @param variantId identificador da variante a ter a marcação de primária removida
	 */
	void clearPrimaryVariant(UUID variantId);

	/**
	 * Remove um produto da persistência.
	 *
	 * @param product produto a ser removido
	 */
	void delete(Product product);

	/**
	 * Calcula o resumo agregado do catálogo de produtos a partir de determinada data de criação.
	 *
	 * @param createdFrom instante mínimo (inclusive) de criação considerado para o indicador de novos produtos
	 * @return resumo agregado do catálogo
	 */
	CatalogSummaryView summary(Instant createdFrom);

	/**
	 * Busca produtos de forma paginada, aplicando os filtros e ordenação informados.
	 *
	 * @param criteria critérios de busca e ordenação a serem aplicados
	 * @param pageRequest parâmetros de paginação (página e tamanho)
	 * @return página com os produtos encontrados
	 */
	PageResult<Product> search(ProductSearchCriteria criteria, PageRequest pageRequest);
}
