package com.spacefit.storefrontcontent.infrastructure.persistence;

import com.spacefit.storefrontcontent.domain.home.HomePageConfiguration;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "home_page_configuration", schema = "storefront_content")
class HomePageConfigurationEntity {

	@Id private UUID id;
	@Column(name = "logical_key", nullable = false, length = 16) private String logicalKey;
	@Version @Column(nullable = false) private long version;
	@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;
	@Column(name = "updated_by", nullable = false) private UUID updatedBy;

	protected HomePageConfigurationEntity() {}

	HomePageConfigurationEntity(HomePageConfiguration home) {
		id = home.id();
		logicalKey = HomePageConfiguration.LOGICAL_KEY;
		version = home.version();
		createdAt = home.createdAt();
		apply(home);
	}

	void apply(HomePageConfiguration home) {
		updatedAt = home.updatedAt();
		updatedBy = home.updatedBy();
	}

	UUID id() { return id; }
	long version() { return version; }
	Instant createdAt() { return createdAt; }
	Instant updatedAt() { return updatedAt; }
	UUID updatedBy() { return updatedBy; }
}
