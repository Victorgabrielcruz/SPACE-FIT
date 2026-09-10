package com.spacefit.catalog.api.admin;

import java.util.UUID;

/**
 * Payload enviado pelo administrador para mover uma categoria dentro da árvore de categorias do catálogo,
 * alterando sua categoria pai.
 *
 * @param parentId identificador da nova categoria pai; {@code null} indica que a categoria passará
 *                 a ser uma categoria raiz (sem categoria pai)
 */
public record MoveCategoryRequest(UUID parentId) {}
