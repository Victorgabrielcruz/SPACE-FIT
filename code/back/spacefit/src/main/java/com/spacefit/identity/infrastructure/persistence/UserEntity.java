package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.domain.user.User;
import com.spacefit.identity.domain.user.CustomerRegistrationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Entidade JPA que mapeia o agregado de domínio {@link User} para a tabela
 * {@code identity.app_user}.
 *
 * <p>Além dos atributos escalares do usuário (e-mail, hash de senha, status de ativação,
 * controle de tentativas de login, timestamps e versão para controle de concorrência otimista),
 * mantém o relacionamento muitos-para-muitos com {@link RoleEntity} através da tabela de junção
 * {@code identity.user_role}. A conversão entre esta entidade e o agregado de domínio
 * {@link User} é feita por {@link IdentityPersistenceMapper}, mantendo o domínio isolado de
 * anotações JPA.</p>
 */
@Entity
@Table(name = "app_user", schema = "identity")
class UserEntity {

	@Id
	private UUID id;

	@Column(name = "email", nullable = false, unique = true, length = 320)
	private String email;

	@Column(name = "password_hash", nullable = false, length = 255)
	private String passwordHash;

	@Column(name = "active", nullable = false)
	private boolean active;

	@Enumerated(EnumType.STRING)
	@Column(name = "customer_registration_status", nullable = false, length = 24)
	private CustomerRegistrationStatus customerRegistrationStatus;

	@Column(name = "customer_id")
	private UUID customerId;

	@Column(name = "failed_login_attempts", nullable = false)
	private int failedLoginAttempts;

	@Column(name = "locked_until")
	private Instant lockedUntil;

	@Column(name = "last_login_at")
	private Instant lastLoginAt;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	@Column(name = "version", nullable = false)
	private long version;

	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(name = "user_role", schema = "identity",
			joinColumns = @JoinColumn(name = "user_id"),
			inverseJoinColumns = @JoinColumn(name = "role_id"))
	private Set<RoleEntity> roles = new LinkedHashSet<>();

	/**
	 * Construtor padrão exigido pelo JPA/Hibernate para instanciação via reflexão.
	 */
	protected UserEntity() {
	}

	/**
	 * Cria uma nova entidade de usuário a partir de um agregado de domínio e do conjunto de
	 * entidades de role já persistidas correspondentes às roles do usuário.
	 *
	 * @param user agregado de domínio do qual os dados serão copiados
	 * @param roles entidades de role persistidas correspondentes às roles do usuário
	 */
	UserEntity(User user, Set<RoleEntity> roles) {
		this.id = user.id();
		this.version = user.version();
		apply(user, roles);
	}

	/**
	 * Atualiza os campos desta entidade com os valores atuais do agregado de domínio informado,
	 * substituindo também o conjunto de roles associadas.
	 *
	 * @param user agregado de domínio contendo o estado atualizado do usuário
	 * @param roles entidades de role persistidas correspondentes às roles do usuário
	 */
	void apply(User user, Set<RoleEntity> roles) {
		this.email = user.email().value();
		this.passwordHash = user.passwordHash().value();
		this.active = user.active();
		this.customerRegistrationStatus = user.customerRegistrationStatus();
		this.customerId = user.customerId();
		this.failedLoginAttempts = user.failedLoginAttempts();
		this.lockedUntil = user.lockedUntil();
		this.lastLoginAt = user.lastLoginAt();
		this.createdAt = user.createdAt();
		this.updatedAt = user.updatedAt();
		this.roles.clear();
		this.roles.addAll(roles);
	}

	/** @return o identificador único do usuário */
	UUID id() { return id; }
	/** @return o e-mail normalizado do usuário */
	String email() { return email; }
	/** @return o hash da senha do usuário */
	String passwordHash() { return passwordHash; }
	/** @return {@code true} se o usuário está ativo */
	boolean active() { return active; }
	/** @return o status atual do registro de cliente associado ao usuário */
	CustomerRegistrationStatus customerRegistrationStatus() { return customerRegistrationStatus; }
	/** @return o identificador do cliente associado, ou {@code null} se não houver */
	UUID customerId() { return customerId; }
	/** @return o número de tentativas de login falhas consecutivas */
	int failedLoginAttempts() { return failedLoginAttempts; }
	/** @return o instante até quando o usuário permanece bloqueado, ou {@code null} se não bloqueado */
	Instant lockedUntil() { return lockedUntil; }
	/** @return o instante do último login bem-sucedido, ou {@code null} se nunca autenticado */
	Instant lastLoginAt() { return lastLoginAt; }
	/** @return o instante de criação do usuário */
	Instant createdAt() { return createdAt; }
	/** @return o instante da última atualização do usuário */
	Instant updatedAt() { return updatedAt; }
	/** @return a versão usada para controle de concorrência otimista */
	long version() { return version; }
	/** @return o conjunto de roles associadas a este usuário */
	Set<RoleEntity> roles() { return roles; }
}
