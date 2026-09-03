package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.NotNull;

public record ProductFeaturedRequest(@NotNull Boolean featured) {}
