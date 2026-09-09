package com.spacefit.storefrontcontent.application.command;

import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.FocalPoint;

import java.util.UUID;

public record HeroDraftCommand(String internalName, String eyebrow, String title, String description,
		UUID desktopMediaId, UUID mobileMediaId, String imageAlt, boolean decorativeImage,
		FocalPoint focalPoint, ContentLink link, int priority) {}
