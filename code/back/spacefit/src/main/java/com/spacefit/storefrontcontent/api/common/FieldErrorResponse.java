package com.spacefit.storefrontcontent.api.common;

/** Representa a resposta HTTP imutável {@code FieldErrorResponse}, sem expor detalhes internos do domínio. */
public record FieldErrorResponse(String field, String message) {}
