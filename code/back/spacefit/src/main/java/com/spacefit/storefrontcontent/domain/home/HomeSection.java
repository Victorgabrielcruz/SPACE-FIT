package com.spacefit.storefrontcontent.domain.home;

import com.spacefit.storefrontcontent.domain.DomainValidationException;
import com.spacefit.storefrontcontent.domain.TextValues;

import java.util.Objects;
import java.util.UUID;

public final class HomeSection {

	private final UUID id;
	private final UUID homePageId;
	private final HomeSectionType type;
	private String title;
	private boolean enabled;
	private int position;

	private HomeSection(UUID id, UUID homePageId, HomeSectionType type, String title,
			boolean enabled, int position) {
		this.id = Objects.requireNonNull(id, "Home section id is required");
		this.homePageId = Objects.requireNonNull(homePageId, "Home page id is required");
		this.type = Objects.requireNonNull(type, "Home section type is required");
		this.title = TextValues.optional(title, 120, "Home section title");
		this.enabled = enabled;
		this.position = requirePosition(position);
	}

	public static HomeSection create(UUID id, UUID homePageId, HomeSectionType type, String title,
			boolean enabled, int position) {
		return new HomeSection(id, homePageId, type, title, enabled, position);
	}

	public static HomeSection restore(UUID id, UUID homePageId, HomeSectionType type, String title,
			boolean enabled, int position) {
		return new HomeSection(id, homePageId, type, title, enabled, position);
	}

	void update(String title, boolean enabled) {
		this.title = TextValues.optional(title, 120, "Home section title");
		this.enabled = enabled;
	}

	void reorder(int position) {
		this.position = requirePosition(position);
	}

	private static int requirePosition(int position) {
		if (position < 0) {
			throw new DomainValidationException("Home section position cannot be negative");
		}
		return position;
	}

	public UUID id() { return id; }
	public UUID homePageId() { return homePageId; }
	public HomeSectionType type() { return type; }
	public String title() { return title; }
	public boolean enabled() { return enabled; }
	public int position() { return position; }
}
