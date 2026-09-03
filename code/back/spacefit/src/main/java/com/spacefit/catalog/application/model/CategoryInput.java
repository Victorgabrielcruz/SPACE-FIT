package com.spacefit.catalog.application.model;

import java.util.UUID;

public record CategoryInput(String name, String description, UUID parentId) {}
