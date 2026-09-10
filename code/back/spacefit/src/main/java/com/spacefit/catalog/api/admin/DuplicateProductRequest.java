package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.Size;

/**
 * Payload enviado pelo administrador para solicitar a duplicação de um produto existente,
 * criando uma nova cópia do produto no catálogo.
 *
 * @param name nome opcional a ser atribuído ao produto duplicado; quando não informado,
 *             a aplicação pode gerar um nome derivado do produto original
 */
public record DuplicateProductRequest(@Size(max = 180) String name) {}
