package com.spacefit.storefrontcontent.api.admin;

import com.spacefit.storefrontcontent.domain.ContentLink;
import com.spacefit.storefrontcontent.domain.ContentLinkType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ContentLinkRequest(@NotNull ContentLinkType type, UUID targetId,
		@Size(max = 512) String internalPath, @Size(max = 40) String ctaLabel) {
	ContentLink toDomain() {
		return new ContentLink(type, targetId, internalPath, ctaLabel);
	}
}
