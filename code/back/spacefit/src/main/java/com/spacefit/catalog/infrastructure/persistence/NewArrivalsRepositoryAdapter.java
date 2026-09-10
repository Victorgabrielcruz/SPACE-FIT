package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.StorefrontImageView;
import com.spacefit.catalog.StorefrontCategoryView;
import com.spacefit.catalog.StorefrontProductView;
import com.spacefit.catalog.StorefrontVariantView;
import com.spacefit.catalog.application.port.NewArrivalsRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Adapter (Hexagonal Architecture) que implementa o port {@link NewArrivalsRepository} da
 * camada de application, delegando a {@link SpringDataNewArrivalsRepository} a execução de
 * consultas SQL nativas e agrupando as linhas retornadas (produto/variante/imagem/tag) em
 * projeções agregadas para a vitrine da loja (storefront).
 */
@Repository
class NewArrivalsRepositoryAdapter implements NewArrivalsRepository {

	private final SpringDataNewArrivalsRepository products;

	/** @param products repositório Spring Data das projeções de vitrine */
	NewArrivalsRepositoryAdapter(SpringDataNewArrivalsRepository products) {
		this.products = products;
	}

	/**
	 * Implementa {@link NewArrivalsRepository#findSellableProducts(Instant, Instant, int)},
	 * buscando produtos ativos, publicados dentro da janela de datas informada (criados entre
	 * {@code createdFrom}, inclusive quando não nulo, e {@code referenceTime}), pertencentes a
	 * categorias públicas e com ao menos uma variante ativa e com estoque disponível, ordenados
	 * do mais recente para o mais antigo e limitados pela quantidade informada.
	 *
	 * @param createdFrom   início (inclusivo) da janela de criação; {@code null} remove o
	 *                      limite inferior
	 * @param referenceTime instante de referência (limite superior, inclusivo) usado para
	 *                      considerar apenas produtos já publicados
	 * @param limit         quantidade máxima de produtos a retornar
	 * @return lista de produtos vendáveis dentro da janela informada, mais recentes primeiro
	 */
	@Override
	@Transactional(readOnly = true)
	public List<StorefrontProductView> findSellableProducts(Instant createdFrom,
			Instant referenceTime, int limit) {
		return products(products.findSellableProducts(createdFrom, referenceTime, limit));
	}

	/**
	 * Implementa {@link NewArrivalsRepository#findSellableProductsByIds(Collection, Instant)},
	 * retornando, dentre os identificadores informados, apenas os produtos vendáveis (ativos,
	 * já publicados até o instante de referência, em categoria pública e com estoque
	 * disponível em ao menos uma variante ativa).
	 *
	 * @param productIds    identificadores de produtos a filtrar; se vazio, retorna lista vazia
	 *                      sem consultar o banco
	 * @param referenceTime instante de referência usado para considerar apenas produtos já
	 *                      publicados
	 * @return lista de produtos vendáveis dentre os identificadores informados
	 */
	@Override
	@Transactional(readOnly = true)
	public List<StorefrontProductView> findSellableProductsByIds(Collection<UUID> productIds,
			Instant referenceTime) {
		if (productIds.isEmpty()) return List.of();
		return products(products.findSellableProductsByIds(productIds, referenceTime));
	}

	/**
	 * Implementa {@link NewArrivalsRepository#findPublicCategoriesByIds(Collection)},
	 * retornando, dentre os identificadores informados, apenas as categorias públicas (isto é,
	 * cuja cadeia completa de ancestrais está ativa).
	 *
	 * @param categoryIds identificadores de categorias a filtrar; se vazio, retorna lista vazia
	 *                    sem consultar o banco
	 * @return lista de categorias públicas dentre os identificadores informados
	 */
	@Override
	@Transactional(readOnly = true)
	public List<StorefrontCategoryView> findPublicCategoriesByIds(Collection<UUID> categoryIds) {
		if (categoryIds.isEmpty()) return List.of();
		return categories(products.findPublicCategoriesByIds(categoryIds));
	}

	/**
	 * Implementa {@link NewArrivalsRepository#findPublicCategories()}, retornando todas as
	 * categorias públicas (com toda a cadeia de ancestrais ativa), ordenadas com as categorias
	 * raiz primeiro.
	 *
	 * @return lista de todas as categorias públicas
	 */
	@Override
	@Transactional(readOnly = true)
	public List<StorefrontCategoryView> findPublicCategories() {
		return categories(products.findPublicCategories());
	}

	/**
	 * Converte as linhas de projeção de categoria em objetos de visão da vitrine.
	 *
	 * @param rows linhas retornadas pela consulta nativa de categorias
	 * @return lista de visões de categoria para a vitrine
	 */
	private static List<StorefrontCategoryView> categories(List<StorefrontCategoryRowProjection> rows) {
		return rows.stream().map(row -> new StorefrontCategoryView(row.getCategoryId(), row.getCategoryName(),
				row.getPublicPath(), row.getImageUrl(), row.getImageAlt(), row.getParentId(),
				row.getCategoryPosition())).toList();
	}

	/**
	 * Agrupa as linhas planas (produto x variante x imagem x tag) retornadas pela consulta
	 * nativa em uma lista de produtos, preservando a ordem de chegada dos produtos.
	 *
	 * @param rows linhas retornadas pela consulta nativa de novidades
	 * @return lista de visões de produto para a vitrine, com variantes, imagens e tags agrupadas
	 */
	private static List<StorefrontProductView> products(List<NewArrivalRowProjection> rows) {
		Map<UUID, ProductProjectionBuilder> grouped = new LinkedHashMap<>();
		for (NewArrivalRowProjection row : rows) {
			grouped.computeIfAbsent(row.getProductId(), ignored -> new ProductProjectionBuilder(row)).add(row);
		}
		return grouped.values().stream().map(ProductProjectionBuilder::build).toList();
	}

	/**
	 * Builder auxiliar que acumula, a partir das linhas planas de um mesmo produto, o conjunto
	 * ordenado de tags, variantes e imagens até a construção final da visão do produto.
	 */
	private static final class ProductProjectionBuilder {
		private final UUID id;
		private final UUID categoryId;
		private final String name;
		private final String description;
		private final String brand;
		private final BigDecimal price;
		private final BigDecimal promotionalPrice;
		private final boolean featured;
		private final TreeSet<String> tags = new TreeSet<>();
		private final Map<UUID, StorefrontVariantView> variants = new LinkedHashMap<>();
		private final Map<UUID, StorefrontImageView> images = new LinkedHashMap<>();

		/** @param row primeira linha da projeção, usada para inicializar os dados do produto */
		private ProductProjectionBuilder(NewArrivalRowProjection row) {
			id = row.getProductId();
			categoryId = row.getCategoryId();
			name = row.getProductName();
			description = row.getProductDescription();
			brand = row.getProductBrand();
			price = row.getProductPrice();
			promotionalPrice = row.getPromotionalPrice();
			featured = row.getProductFeatured();
		}

		/**
		 * Incorpora uma linha da consulta plana ao produto em construção, eliminando
		 * duplicações produzidas pelos joins de tags, variantes e imagens.
		 *
		 * @param row linha projetada a agregar
		 */
		private void add(NewArrivalRowProjection row) {
			if (row.getProductTag() != null) {
				tags.add(row.getProductTag());
			}
			variants.putIfAbsent(row.getVariantId(), new StorefrontVariantView(row.getVariantId(),
					row.getVariantSku(), row.getVariantColor(), row.getVariantSize(),
					row.getVariantBarcode(), row.getVariantPrice()));
			if (row.getImageId() != null) {
				images.putIfAbsent(row.getImageId(), new StorefrontImageView(row.getImageId(),
						row.getImageUrl(), row.getImagePosition(), Boolean.TRUE.equals(row.getImagePrimary())));
			}
		}

		/**
		 * Finaliza a agregação da projeção e cria a visão imutável da vitrine.
		 *
		 * @return produto de vitrine montado a partir das linhas agregadas
		 */
		private StorefrontProductView build() {
			return new StorefrontProductView(id, categoryId, name, description, brand, price,
					promotionalPrice, featured, List.copyOf(tags), List.copyOf(variants.values()),
					List.copyOf(images.values()));
		}
	}
}
