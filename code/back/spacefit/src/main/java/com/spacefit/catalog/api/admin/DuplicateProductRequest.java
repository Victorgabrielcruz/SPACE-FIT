package com.spacefit.catalog.api.admin;

import jakarta.validation.constraints.Size;

public record DuplicateProductRequest(@Size(max = 180) String name) {}
