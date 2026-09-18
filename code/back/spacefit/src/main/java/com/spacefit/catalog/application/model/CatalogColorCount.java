package com.spacefit.catalog.application.model;

/**
 * Cor disponível na vitrine e quantidade de produtos publicados que a oferecem.
 *
 * @param value nome da cor conforme cadastrado na variante
 * @param productCount quantidade de produtos distintos disponíveis nessa cor
 */
public record CatalogColorCount(String value, long productCount) {
}
