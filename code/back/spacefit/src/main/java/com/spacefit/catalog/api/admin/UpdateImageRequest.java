package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateImageRequest(@NotBlank @Size(max = 2048) String url) {}
