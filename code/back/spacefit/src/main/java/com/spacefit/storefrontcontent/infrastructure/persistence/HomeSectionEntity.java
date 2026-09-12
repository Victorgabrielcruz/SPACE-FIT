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

/** Representa a entidade JPA interna {@code HomeSectionEntity}; não deve atravessar a fronteira da infraestrutura. */
@Entity
@Table(name = "home_section", schema = "storefront_content")
class HomeSectionEntity {

	@Id private UUID id;
	@Column(name = "home_page_id", nullable = false) private UUID homePageId;
	@Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private HomeSectionType type;
	@Column(length = 120) private String title;
	@Column(nullable = false) private boolean enabled;
	@Column(nullable = false) private int position;

	/** Inicializa o adapter com as dependências técnicas necessárias. */
	protected HomeSectionEntity() {}

	/** Inicializa o adapter com as dependências técnicas necessárias. */
	HomeSectionEntity(HomeSection section) {
		id = section.id();
		apply(section);
	}

	/** Copia para a entidade o estado atual do agregado de domínio. */
	void apply(HomeSection section) {
		homePageId = section.homePageId();
		type = section.type();
		title = section.title();
		enabled = section.enabled();
		position = section.position();
	}

	/** Executa a operação técnica {@code temporaryPosition} conforme o contrato do adapter. */
	void temporaryPosition(int value) { position = value; }
	/** Retorna o valor persistido de {@code id}. */
	UUID id() { return id; }
	/** Retorna o valor persistido de {@code homePageId}. */
	UUID homePageId() { return homePageId; }
	/** Retorna o valor persistido de {@code type}. */
	HomeSectionType type() { return type; }
	/** Retorna o valor persistido de {@code title}. */
	String title() { return title; }
	/** Retorna o valor persistido de {@code enabled}. */
	boolean enabled() { return enabled; }
	/** Retorna o valor persistido de {@code position}. */
	int position() { return position; }
}
