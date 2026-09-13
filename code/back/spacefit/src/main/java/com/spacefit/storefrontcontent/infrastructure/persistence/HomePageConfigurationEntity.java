package com.spacefit.storefrontcontent.infrastructure.persistence;

import com.spacefit.storefrontcontent.domain.home.HomePageConfiguration;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

/** Representa a entidade JPA interna {@code HomePageConfigurationEntity}; não deve atravessar a fronteira da infraestrutura. */
@Entity
@Table(name = "home_page_configuration", schema = "storefront_content")
class HomePageConfigurationEntity {

	@Id private UUID id;
	@Column(name = "logical_key", nullable = false, length = 16) private String logicalKey;
	@Version @Column(nullable = false) private long version;
	@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;
	@Column(name = "updated_by", nullable = false) private UUID updatedBy;

	/** Inicializa o adapter com as dependências técnicas necessárias. */
	protected HomePageConfigurationEntity() {}

	/** Inicializa o adapter com as dependências técnicas necessárias. */
	HomePageConfigurationEntity(HomePageConfiguration home) {
		id = home.id();
		logicalKey = HomePageConfiguration.LOGICAL_KEY;
		version = home.version();
		createdAt = home.createdAt();
		apply(home);
	}

	/** Copia para a entidade o estado atual do agregado de domínio. */
	void apply(HomePageConfiguration home) {
		updatedAt = home.updatedAt();
		updatedBy = home.updatedBy();
	}

	/** Retorna o valor persistido de {@code id}. */
	UUID id() { return id; }
	/** Retorna o valor persistido de {@code version}. */
	long version() { return version; }
	/** Retorna o valor persistido de {@code createdAt}. */
	Instant createdAt() { return createdAt; }
	/** Retorna o valor persistido de {@code updatedAt}. */
	Instant updatedAt() { return updatedAt; }
	/** Retorna o valor persistido de {@code updatedBy}. */
	UUID updatedBy() { return updatedBy; }
}
