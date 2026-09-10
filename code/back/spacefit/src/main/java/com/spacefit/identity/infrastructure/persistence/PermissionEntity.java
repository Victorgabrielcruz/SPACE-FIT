package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.domain.authorization.PermissionCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;
import java.util.UUID;

/**
 * Entidade JPA que mapeia o objeto de domínio {@link Permission} para a tabela
 * {@code identity.permission}.
 *
 * <p>Representa o catálogo de permissões do sistema, mantido através de migrations versionadas
 * (não editável arbitrariamente via API). A conversão entre esta entidade e o objeto de domínio
 * {@link Permission} é feita por {@link IdentityPersistenceMapper}, mantendo o modelo de domínio
 * isolado de anotações e detalhes específicos do JPA/Hibernate.</p>
 */
@Entity
@Table(name = "permission", schema = "identity")
class PermissionEntity {

	@Id
	private UUID id;

	@Enumerated(EnumType.STRING)
	@Column(name = "code", nullable = false, unique = true, length = 80)
	private PermissionCode code;

	@Column(name = "description", nullable = false, length = 255)
	private String description;

	/**
	 * Construtor padrão exigido pelo JPA/Hibernate para instanciação via reflexão.
	 */
	protected PermissionEntity() {
	}

	/** @return o identificador único da permissão */
	UUID id() {
		return id;
	}

	/** @return o código único e imutável da permissão */
	PermissionCode code() {
		return code;
	}

	/** @return a descrição operacional da permissão */
	String description() {
		return description;
	}

	/**
	 * Compara esta entidade com outro objeto, considerando-as iguais quando compartilham o mesmo
	 * identificador.
	 *
	 * @param other objeto a ser comparado
	 * @return {@code true} se {@code other} for uma {@link PermissionEntity} com o mesmo
	 *         identificador
	 */
	@Override
	public boolean equals(Object other) {
		return this == other || other instanceof PermissionEntity permission && Objects.equals(id, permission.id);
	}

	/**
	 * Calcula o código hash desta entidade com base em seu identificador.
	 *
	 * @return o hash code baseado em {@code id}, ou {@code 0} caso o identificador seja nulo
	 */
	@Override
	public int hashCode() {
		return id == null ? 0 : id.hashCode();
	}
}
