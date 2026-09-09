package com.spacefit.storefrontcontent.infrastructure.persistence;

import com.spacefit.storefrontcontent.domain.home.HomeSection;
import com.spacefit.storefrontcontent.domain.home.HomeSectionType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "home_section", schema = "storefront_content")
class HomeSectionEntity {

	@Id private UUID id;
	@Column(name = "home_page_id", nullable = false) private UUID homePageId;
	@Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private HomeSectionType type;
	@Column(length = 120) private String title;
	@Column(nullable = false) private boolean enabled;
	@Column(nullable = false) private int position;

	protected HomeSectionEntity() {}

	HomeSectionEntity(HomeSection section) {
		id = section.id();
		apply(section);
	}

	void apply(HomeSection section) {
		homePageId = section.homePageId();
		type = section.type();
		title = section.title();
		enabled = section.enabled();
		position = section.position();
	}

	void temporaryPosition(int value) { position = value; }
	UUID id() { return id; }
	UUID homePageId() { return homePageId; }
	HomeSectionType type() { return type; }
	String title() { return title; }
	boolean enabled() { return enabled; }
	int position() { return position; }
}
