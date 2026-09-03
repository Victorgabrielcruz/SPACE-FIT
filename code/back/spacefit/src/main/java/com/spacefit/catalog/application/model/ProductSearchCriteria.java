package com.spacefit.catalog.application.model;

import java.util.UUID;

public record ProductSearchCriteria(String query, UUID categoryId, Boolean active, Boolean featured) {}
