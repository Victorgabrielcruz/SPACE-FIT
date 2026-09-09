package com.spacefit.storefrontcontent.application.command;

import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.FocalPoint;

import java.util.UUID;

public record MusaFitDraftCommand(String internalName, String name, String subtitle, String quote,
		UUID desktopMediaId, UUID mobileMediaId, String imageAlt, boolean decorativeImage,
		FocalPoint focalPoint, ContentLink link, int position) {}
