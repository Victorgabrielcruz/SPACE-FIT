package com.spacefit.storefrontcontent.api.admin;

import com.spacefit.storefrontcontent.domain.FocalPoint;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** Representa e valida os dados de entrada HTTP de {@code FocalPointRequest}. */
public record FocalPointRequest(@Min(0) @Max(100) int x, @Min(0) @Max(100) int y) {
	/** Converte o DTO no value object equivalente do domínio. */
	FocalPoint toDomain() { return new FocalPoint(x, y); }
}
