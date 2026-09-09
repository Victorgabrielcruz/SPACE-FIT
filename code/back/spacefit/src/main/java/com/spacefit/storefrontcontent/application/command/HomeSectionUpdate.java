package com.spacefit.storefrontcontent.application.command;

import java.util.UUID;

public record HomeSectionUpdate(UUID sectionId, String title, boolean enabled) {}
