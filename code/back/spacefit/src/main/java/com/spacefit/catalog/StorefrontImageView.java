package com.spacefit.catalog;

import java.util.UUID;

public record StorefrontImageView(UUID id, String url, int position, boolean primary) {}
