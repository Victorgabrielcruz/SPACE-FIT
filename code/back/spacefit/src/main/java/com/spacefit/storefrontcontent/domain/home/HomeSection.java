package com.spacefit.storefrontcontent.domain.home;

import com.spacefit.storefrontcontent.domain.DomainValidationException;
import com.spacefit.storefrontcontent.domain.TextValues;

import java.util.Objects;
import java.util.UUID;

/** Representa {@code HomeSection} e concentra as regras de negócio relacionadas no módulo de conteúdo da vitrine. */
public final class HomeSection {

	private final UUID id;
	private final UUID homePageId;
	private final HomeSectionType type;
	private String title;
	private boolean enabled;
	private int position;

	/** Inicializa {@code HomeSection} e valida as invariantes necessárias. */
	private HomeSection(UUID id, UUID homePageId, HomeSectionType type, String title,
			boolean enabled, int position) {
		this.id = Objects.requireNonNull(id, "Home section id is required");
		this.homePageId = Objects.requireNonNull(homePageId, "Home page id is required");
		this.type = Objects.requireNonNull(type, "Home section type is required");
		this.title = TextValues.optional(title, 120, "Home section title");
		this.enabled = enabled;
		this.position = requirePosition(position);
	}

	/** Cria uma nova instância válida para iniciar seu ciclo de vida. */
	public static HomeSection create(UUID id, UUID homePageId, HomeSectionType type, String title,
			boolean enabled, int position) {
		return new HomeSection(id, homePageId, type, title, enabled, position);
	}

	/** Reconstrói uma instância previamente persistida, reaplicando suas invariantes. */
	public static HomeSection restore(UUID id, UUID homePageId, HomeSectionType type, String title,
			boolean enabled, int position) {
		return new HomeSection(id, homePageId, type, title, enabled, position);
	}

	/** Atualiza o estado da entidade após validar as regras de mutação. */
	void update(String title, boolean enabled) {
		this.title = TextValues.optional(title, 120, "Home section title");
		this.enabled = enabled;
	}

	/** Altera a posição do item preservando as invariantes de ordenação. */
	void reorder(int position) {
		this.position = requirePosition(position);
	}

	/** Garante a pré-condição necessária para continuar a operação. */
	private static int requirePosition(int position) {
		if (position < 0) {
			throw new DomainValidationException("Home section position cannot be negative");
		}
		return position;
	}

	/** Retorna o valor de {@code id}. */
	public UUID id() { return id; }
	/** Retorna o valor de {@code homePageId}. */
	public UUID homePageId() { return homePageId; }
	/** Retorna o valor de {@code type}. */
	public HomeSectionType type() { return type; }
	/** Retorna o valor de {@code title}. */
	public String title() { return title; }
	/** Executa a operação de domínio {@code enabled} preservando as invariantes do agregado. */
	public boolean enabled() { return enabled; }
	/** Retorna o valor de {@code position}. */
	public int position() { return position; }
}
