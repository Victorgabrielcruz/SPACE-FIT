package com.spacefit.storefrontcontent.domain;

/** Representa o valor imutável {@code FocalPoint} usado pelo domínio de conteúdo da vitrine. */
public record FocalPoint(int x, int y) {

	/** Valida que as coordenadas percentuais permaneçam entre zero e cem. */
	public FocalPoint {
		if (x < 0 || x > 100 || y < 0 || y > 100) {
			throw new DomainValidationException("Focal point coordinates must be between 0 and 100");
		}
	}

	/** Cria o valor de domínio correspondente a {@code centered}. */
	public static FocalPoint centered() {
		return new FocalPoint(50, 50);
	}
}
