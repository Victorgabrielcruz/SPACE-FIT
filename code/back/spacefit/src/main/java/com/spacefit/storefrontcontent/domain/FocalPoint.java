package com.spacefit.storefrontcontent.domain;

public record FocalPoint(int x, int y) {

	public FocalPoint {
		if (x < 0 || x > 100 || y < 0 || y > 100) {
			throw new DomainValidationException("Focal point coordinates must be between 0 and 100");
		}
	}

	public static FocalPoint centered() {
		return new FocalPoint(50, 50);
	}
}
