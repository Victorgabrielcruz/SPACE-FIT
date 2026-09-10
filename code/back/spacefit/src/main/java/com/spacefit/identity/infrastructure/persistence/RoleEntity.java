package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.domain.authorization.RoleCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Entidade JPA que mapeia o objeto de domínio {@link Role} para a tabela {@code identity.role}.
 *
 * <p>Além dos atributos próprios (código, descrição e status ativo/inativo), mantém o
 * relacionamento muitos-para-muitos com {@link PermissionEntity} através da tabela de junção
 * {@code identity.role_permission}, carregado de forma preguiçosa ({@link FetchType#LAZY}). A
 * conversão entre esta entidade e o objeto de domínio {@link Role} é feita por
 * {@link IdentityPersistenceMapper}.</p>
 */
@Entity
@Table(name = "role", schema = "identity")
class RoleEntity {

	@Id
	private UUID id;

	@Enumerated(EnumType.STRING)
	@Column(name = "code", nullable = false, unique = true, length = 40)
	private RoleCode code;

	@Column(name = "description", nullable = false, length = 255)
	private String description;

	@Column(name = "active", nullable = false)
	private boolean active;

	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(name = "role_permission", schema = "identity",
			joinColumns = @JoinColumn(name = "role_id"),
			inverseJoinColumns = @JoinColumn(name = "permission_id"))
	private Set<PermissionEntity> permissions = new LinkedHashSet<>();

	/**
	 * Construtor padrão exigido pelo JPA/Hibernate para instanciação via reflexão.
	 */
	protected RoleEntity() {
	}

	/** @return o identificador único da role */
	UUID id() {
		return id;
	}

	/** @return o código único e imutável da role */
	RoleCode code() {
		return code;
	}

	/** @return a descrição administrativa da role */
	String description() {
		return description;
	}

	/** @return {@code true} se a role está ativa e pode ser atribuída a usuários */
	boolean active() {
		return active;
	}

	/** @return o conjunto de permissões associadas a esta role */
	Set<PermissionEntity> permissions() {
		return permissions;
	}

	/**
	 * Compara esta entidade com outro objeto, considerando-as iguais quando compartilham o mesmo
	 * identificador.
	 *
	 * @param other objeto a ser comparado
	 * @return {@code true} se {@code other} for uma {@link RoleEntity} com o mesmo identificador
	 */
	@Override
	public boolean equals(Object other) {
		return this == other || other instanceof RoleEntity role && Objects.equals(id, role.id);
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
