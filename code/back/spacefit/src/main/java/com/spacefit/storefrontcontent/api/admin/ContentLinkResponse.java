package com.spacefit.storefrontcontent.api.admin;

import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.ContentLinkType;

import java.util.UUID;

public record ContentLinkResponse(ContentLinkType type, UUID targetId, String internalPath,
		String ctaLabel) {

	public static ContentLinkResponse from(ContentLink link) {
		return new ContentLinkResponse(link.type(), link.targetId(), link.internalPath(), link.ctaLabel());
	}
}
