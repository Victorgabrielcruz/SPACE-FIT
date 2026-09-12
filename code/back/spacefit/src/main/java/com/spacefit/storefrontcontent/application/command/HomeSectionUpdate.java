package com.spacefit.storefrontcontent.application.command;

import java.util.UUID;

/** Transporta, de forma imutável, os dados de {@code HomeSectionUpdate} entre a API e a aplicação. */
public record HomeSectionUpdate(UUID sectionId, String title, boolean enabled) {}
