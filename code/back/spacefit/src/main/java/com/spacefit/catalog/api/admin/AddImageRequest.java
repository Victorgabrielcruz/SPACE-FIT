package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record AddImageRequest(@NotBlank @Size(max = 2048) String url,
		@PositiveOrZero int position) {}
