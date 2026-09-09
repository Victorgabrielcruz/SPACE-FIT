package com.spacefit.storefrontcontent.api.admin;

import com.spacefit.storefrontcontent.domain.FocalPoint;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record FocalPointRequest(@Min(0) @Max(100) int x, @Min(0) @Max(100) int y) {
	FocalPoint toDomain() { return new FocalPoint(x, y); }
}
