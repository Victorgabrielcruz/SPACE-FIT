package com.spacefit.identity.domain.user;

import com.spacefit.identity.domain.DomainValidationException;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Agregado raiz (Aggregate Root) que representa um usuário do sistema SPACE-FIT.
 *
 * <p>Um {@code User} concentra as regras de negócio relacionadas a autenticação (senha, bloqueio
 * por tentativas inválidas), autorização (roles atribuídas) e ciclo de vida (ativação,
 * desativação, registro de clientes). As principais invariantes protegidas por esta classe são:</p>
 * <ul>
 *   <li>um usuário sempre possui ao menos uma {@link Role} ativa;</li>
 *   <li>o status de registro de cliente ({@link CustomerRegistrationStatus}) é consistente com o
 *       estado {@code active} e com a presença de {@code customerId};</li>
 *   <li>o último usuário ativo com a role {@code OWNER} nunca pode ser desativado nem perder essa
 *       role, evitando que o sistema fique sem administrador (ver {@link LastOwnerException});</li>
 *   <li>tentativas de login falhas acumuladas acima do limite configurado bloqueiam
 *       temporariamente o usuário (ver {@link UserLockedException});</li>
 *   <li>operações sensíveis (login, troca de senha) exigem que o usuário esteja ativo (ver
 *       {@link UserInactiveException}).</li>
 * </ul>
 *
 * <p>Instâncias são criadas exclusivamente através dos factory methods estáticos
 * ({@link #registerCustomer}, {@link #registerCustomerPending}, {@link #createManaged},
 * {@link #restore(UUID, NormalizedEmail, PasswordHash, boolean, int, Instant, Instant, Instant, Instant, long, Set)}
 * e sua sobrecarga), nunca diretamente pelo construtor, que é privado.</p>
 */
public final class User {

	private final UUID id;
	private NormalizedEmail email;
	private PasswordHash passwordHash;
	private boolean active;
	private CustomerRegistrationStatus customerRegistrationStatus;
	private UUID customerId;
	private int failedLoginAttempts;
	private Instant lockedUntil;
	private Instant lastLoginAt;
	private final Instant createdAt;
	private Instant updatedAt;
	private long version;
	private Set<Role> roles;

	/**
	 * Constrói e valida um usuário com todos os campos do agregado.
	 *
	 * @param id identificador único do usuário; obrigatório
	 * @param email e-mail normalizado do usuário; obrigatório
	 * @param passwordHash hash da senha do usuário; obrigatório
	 * @param active indica se o usuário está ativo
	 * @param customerRegistrationStatus status do processo de registro de cliente; obrigatório
	 * @param customerId identificador do cadastro de cliente associado, ou {@code null} se não
	 *        aplicável ou ainda não concluído
	 * @param failedLoginAttempts número de tentativas de login falhas consecutivas; não pode ser negativo
	 * @param lockedUntil instante até o qual o usuário está bloqueado, ou {@code null} se não bloqueado
	 * @param lastLoginAt instante do último login bem-sucedido, ou {@code null} se nunca autenticado
	 * @param createdAt instante de criação do usuário; obrigatório
	 * @param updatedAt instante da última atualização; obrigatório e não pode ser anterior a {@code createdAt}
	 * @param version número de versão usado para controle de concorrência otimista; não pode ser negativo
	 * @param roles conjunto de roles atribuídas ao usuário; deve conter ao menos uma role ativa
	 * @throws DomainValidationException se qualquer invariante do agregado for violada (campos
	 *         obrigatórios ausentes, tentativas de login negativas, timestamps inconsistentes,
	 *         versão negativa, estado de registro de cliente inconsistente ou ausência de roles)
	 */
	private User(UUID id, NormalizedEmail email, PasswordHash passwordHash, boolean active,
			CustomerRegistrationStatus customerRegistrationStatus, UUID customerId,
			int failedLoginAttempts, Instant lockedUntil, Instant lastLoginAt, Instant createdAt,
			Instant updatedAt, long version, Set<Role> roles) {
		this.id = Objects.requireNonNull(id, "User id is required");
		this.email = Objects.requireNonNull(email, "User email is required");
		this.passwordHash = Objects.requireNonNull(passwordHash, "Password hash is required");
		this.active = active;
		this.customerRegistrationStatus = Objects.requireNonNull(customerRegistrationStatus,
				"Customer registration status is required");
		this.customerId = customerId;
		validateCustomerRegistrationState();
		if (failedLoginAttempts < 0) {
			throw new DomainValidationException("Failed login attempts cannot be negative");
		}
		this.failedLoginAttempts = failedLoginAttempts;
		this.lockedUntil = lockedUntil;
		this.lastLoginAt = lastLoginAt;
		this.createdAt = Objects.requireNonNull(createdAt, "Created timestamp is required");
		this.updatedAt = Objects.requireNonNull(updatedAt, "Updated timestamp is required");
		if (updatedAt.isBefore(createdAt)) {
			throw new DomainValidationException("Updated timestamp cannot precede creation");
		}
		if (version < 0) {
			throw new DomainValidationException("User version cannot be negative");
		}
		this.version = version;
		this.roles = validateRoles(roles);
	}

	/**
	 * Registra um novo cliente já ativo imediatamente (fluxo síncrono de auto-registro), com a
	 * role {@code CUSTOMER}.
	 *
	 * @param id identificador único a ser atribuído ao novo usuário
	 * @param email e-mail normalizado do novo cliente
	 * @param passwordHash hash da senha escolhida pelo cliente
	 * @param customerRole a role {@code CUSTOMER}, que deve estar ativa
	 * @param now instante atual, usado como {@code createdAt} e {@code updatedAt}
	 * @return um novo {@code User} ativo, com status de registro de cliente {@code ACTIVE}
	 * @throws DomainValidationException se {@code customerRole} não tiver o código {@link RoleCode#CUSTOMER}
	 * @throws InactiveRoleException se {@code customerRole} estiver inativa
	 */
	public static User registerCustomer(UUID id, NormalizedEmail email, PasswordHash passwordHash,
			Role customerRole, Instant now) {
		Objects.requireNonNull(customerRole, "Customer role is required");
		if (customerRole.code() != RoleCode.CUSTOMER) {
			throw new DomainValidationException("Public registration requires the CUSTOMER role");
		}
		customerRole.requireActive();
		return new User(id, email, passwordHash, true, CustomerRegistrationStatus.ACTIVE, null,
				0, null, null, now, now, 0, Set.of(customerRole));
	}

	/**
	 * Registra um novo cliente cujo cadastro depende de um processo assíncrono/orquestrado ainda
	 * pendente (por exemplo, aguardando confirmação de outro módulo). O usuário é criado inativo
	 * até que {@link #completeCustomerRegistration} ou {@link #failCustomerRegistration} seja chamado.
	 *
	 * @param id identificador único a ser atribuído ao novo usuário
	 * @param email e-mail normalizado do novo cliente
	 * @param passwordHash hash da senha escolhida pelo cliente
	 * @param customerRole a role {@code CUSTOMER}, que deve estar ativa
	 * @param now instante atual, usado como {@code createdAt} e {@code updatedAt}
	 * @return um novo {@code User} inativo, com status de registro de cliente {@code PENDING}
	 * @throws DomainValidationException se {@code customerRole} não tiver o código {@link RoleCode#CUSTOMER}
	 * @throws InactiveRoleException se {@code customerRole} estiver inativa
	 */
	public static User registerCustomerPending(UUID id, NormalizedEmail email, PasswordHash passwordHash,
			Role customerRole, Instant now) {
		Objects.requireNonNull(customerRole, "Customer role is required");
		if (customerRole.code() != RoleCode.CUSTOMER) {
			throw new DomainValidationException("Public registration requires the CUSTOMER role");
		}
		customerRole.requireActive();
		return new User(id, email, passwordHash, false, CustomerRegistrationStatus.PENDING, null,
				0, null, null, now, now, 0, Set.of(customerRole));
	}

	/**
	 * Cria um usuário gerenciado internamente (por exemplo, funcionário ou owner criado por um
	 * administrador), já ativo e sem vínculo com registro de cliente.
	 *
	 * @param id identificador único a ser atribuído ao novo usuário
	 * @param email e-mail normalizado do usuário
	 * @param passwordHash hash da senha inicial do usuário
	 * @param roles conjunto de roles atribuídas ao usuário; deve conter ao menos uma role ativa
	 * @param now instante atual, usado como {@code createdAt} e {@code updatedAt}
	 * @return um novo {@code User} ativo, com status de registro de cliente {@code NOT_APPLICABLE}
	 * @throws DomainValidationException se {@code roles} for inválido (vazio, nulo ou com elemento nulo)
	 * @throws InactiveRoleException se alguma role do conjunto estiver inativa
	 */
	public static User createManaged(UUID id, NormalizedEmail email, PasswordHash passwordHash,
			Set<Role> roles, Instant now) {
		return new User(id, email, passwordHash, true, CustomerRegistrationStatus.NOT_APPLICABLE, null,
				0, null, null, now, now, 0, roles);
	}

	/**
	 * Reconstrói um usuário a partir de dados persistidos, inferindo o status de registro de
	 * cliente a partir da presença da role {@code CUSTOMER} entre as roles informadas.
	 *
	 * <p>Sobrecarga de conveniência usada tipicamente pela camada de persistência quando o
	 * {@code customerId} e o status detalhado de registro não são necessários (usuários já
	 * totalmente ativos ou não vinculados a um registro de cliente).</p>
	 *
	 * @param id identificador único do usuário
	 * @param email e-mail normalizado do usuário
	 * @param passwordHash hash da senha do usuário
	 * @param active se o usuário está ativo
	 * @param failedLoginAttempts número de tentativas de login falhas consecutivas
	 * @param lockedUntil instante até o qual o usuário está bloqueado, ou {@code null}
	 * @param lastLoginAt instante do último login bem-sucedido, ou {@code null}
	 * @param createdAt instante de criação do usuário
	 * @param updatedAt instante da última atualização do usuário
	 * @param version versão usada para controle de concorrência otimista
	 * @param roles conjunto de roles atribuídas ao usuário
	 * @return o {@code User} reconstruído a partir dos dados informados
	 * @throws DomainValidationException se qualquer invariante do agregado for violada
	 */
	public static User restore(UUID id, NormalizedEmail email, PasswordHash passwordHash, boolean active,
			int failedLoginAttempts, Instant lockedUntil, Instant lastLoginAt, Instant createdAt,
			Instant updatedAt, long version, Set<Role> roles) {
		CustomerRegistrationStatus status = roles.stream().anyMatch(role -> role.code() == RoleCode.CUSTOMER)
				? CustomerRegistrationStatus.ACTIVE : CustomerRegistrationStatus.NOT_APPLICABLE;
		return new User(id, email, passwordHash, active, status, null, failedLoginAttempts, lockedUntil,
				lastLoginAt, createdAt, updatedAt, version, roles);
	}

	/**
	 * Reconstrói um usuário a partir de dados persistidos, incluindo o status detalhado de
	 * registro de cliente e o identificador do cadastro de cliente associado.
	 *
	 * <p>Sobrecarga usada tipicamente pela camada de persistência quando é necessário preservar
	 * fielmente o estado completo do fluxo de registro de cliente (por exemplo, registros
	 * {@code PENDING} ou {@code FAILED}).</p>
	 *
	 * @param id identificador único do usuário
	 * @param email e-mail normalizado do usuário
	 * @param passwordHash hash da senha do usuário
	 * @param active se o usuário está ativo
	 * @param customerRegistrationStatus status do processo de registro de cliente
	 * @param customerId identificador do cadastro de cliente associado, ou {@code null}
	 * @param failedLoginAttempts número de tentativas de login falhas consecutivas
	 * @param lockedUntil instante até o qual o usuário está bloqueado, ou {@code null}
	 * @param lastLoginAt instante do último login bem-sucedido, ou {@code null}
	 * @param createdAt instante de criação do usuário
	 * @param updatedAt instante da última atualização do usuário
	 * @param version versão usada para controle de concorrência otimista
	 * @param roles conjunto de roles atribuídas ao usuário
	 * @return o {@code User} reconstruído a partir dos dados informados
	 * @throws DomainValidationException se qualquer invariante do agregado for violada
	 */
	public static User restore(UUID id, NormalizedEmail email, PasswordHash passwordHash, boolean active,
			CustomerRegistrationStatus customerRegistrationStatus, UUID customerId, int failedLoginAttempts,
			Instant lockedUntil, Instant lastLoginAt, Instant createdAt, Instant updatedAt, long version,
			Set<Role> roles) {
		return new User(id, email, passwordHash, active, customerRegistrationStatus, customerId,
				failedLoginAttempts, lockedUntil, lastLoginAt, createdAt, updatedAt, version, roles);
	}

	/**
	 * Conclui com sucesso um registro de cliente pendente, associando o usuário ao identificador
	 * do cadastro de cliente criado em outro módulo e ativando o usuário.
	 *
	 * <p>Se o registro já estiver {@code ACTIVE} com o mesmo {@code registeredCustomerId}, a
	 * operação é idempotente e não faz nada. Caso o registro não esteja {@code PENDING} (nem já
	 * {@code ACTIVE} com o mesmo id), a operação é rejeitada.</p>
	 *
	 * @param registeredCustomerId identificador do cadastro de cliente recém-criado; obrigatório
	 * @param now instante atual, usado para atualizar {@code updatedAt}
	 * @throws DomainValidationException se o registro já estiver {@code ACTIVE} com um
	 *         {@code customerId} diferente, ou se o status atual não for {@code PENDING}
	 */
	public void completeCustomerRegistration(UUID registeredCustomerId, Instant now) {
		Objects.requireNonNull(registeredCustomerId, "Customer id is required");
		if (customerRegistrationStatus == CustomerRegistrationStatus.ACTIVE) {
			if (!Objects.equals(customerId, registeredCustomerId)) {
				throw new DomainValidationException("Customer registration result conflicts with the active user");
			}
			return;
		}
		if (customerRegistrationStatus != CustomerRegistrationStatus.PENDING) {
			throw new DomainValidationException("Customer registration is not pending");
		}
		customerId = registeredCustomerId;
		customerRegistrationStatus = CustomerRegistrationStatus.ACTIVE;
		active = true;
		touch(now);
	}

	/**
	 * Marca como falho um registro de cliente pendente, desativando o usuário.
	 *
	 * <p>É idempotente quando o status já for {@code FAILED}. Caso o status atual não seja
	 * {@code PENDING} (nem já {@code FAILED}), a operação é rejeitada.</p>
	 *
	 * @param now instante atual, usado para atualizar {@code updatedAt}
	 * @throws DomainValidationException se o status atual não for {@code PENDING}
	 */
	public void failCustomerRegistration(Instant now) {
		if (customerRegistrationStatus == CustomerRegistrationStatus.FAILED) {
			return;
		}
		if (customerRegistrationStatus != CustomerRegistrationStatus.PENDING) {
			throw new DomainValidationException("Customer registration is not pending");
		}
		customerRegistrationStatus = CustomerRegistrationStatus.FAILED;
		active = false;
		touch(now);
	}

	/**
	 * Valida a consistência entre {@code customerRegistrationStatus}, {@code active} e
	 * {@code customerId}.
	 *
	 * @throws DomainValidationException se um registro {@code PENDING} ou {@code FAILED} estiver
	 *         marcado como {@code active}, ou se {@code customerId} estiver presente sem o status
	 *         {@code ACTIVE}
	 */
	private void validateCustomerRegistrationState() {
		if (customerRegistrationStatus == CustomerRegistrationStatus.PENDING && active) {
			throw new DomainValidationException("Pending customer registration cannot be active");
		}
		if (customerRegistrationStatus == CustomerRegistrationStatus.FAILED && active) {
			throw new DomainValidationException("Failed customer registration cannot be active");
		}
		if (customerId != null && customerRegistrationStatus != CustomerRegistrationStatus.ACTIVE) {
			throw new DomainValidationException("Customer id requires an active customer registration");
		}
	}

	/**
	 * Registra uma tentativa de login malsucedida, incrementando o contador de falhas e
	 * bloqueando temporariamente o usuário quando o limite de tentativas for atingido.
	 *
	 * <p>Se o bloqueio anterior já tiver expirado no momento informado, o contador é reiniciado
	 * antes de contabilizar a nova falha.</p>
	 *
	 * @param now instante atual da tentativa de login
	 * @param maximumAttempts número máximo de tentativas falhas permitidas antes do bloqueio; deve
	 *        ser positivo
	 * @param lockDuration duração do bloqueio aplicado ao atingir o limite de tentativas; deve ser
	 *        positiva
	 * @throws UserInactiveException se o usuário estiver inativo
	 * @throws DomainValidationException se {@code maximumAttempts} não for positivo ou
	 *         {@code lockDuration} não for uma duração positiva
	 * @throws UserLockedException se o usuário já estiver bloqueado no instante informado
	 */
	public void recordLoginFailure(Instant now, int maximumAttempts, Duration lockDuration) {
		requireActive();
		Objects.requireNonNull(now, "Current timestamp is required");
		if (maximumAttempts < 1) {
			throw new DomainValidationException("Maximum login attempts must be positive");
		}
		if (lockDuration == null || lockDuration.isZero() || lockDuration.isNegative()) {
			throw new DomainValidationException("Lock duration must be positive");
		}
		if (isLockedAt(now)) {
			throw new UserLockedException(lockedUntil);
		}
		if (lockedUntil != null && !now.isBefore(lockedUntil)) {
			failedLoginAttempts = 0;
			lockedUntil = null;
		}
		failedLoginAttempts++;
		if (failedLoginAttempts >= maximumAttempts) {
			lockedUntil = now.plus(lockDuration);
		}
		touch(now);
	}

	/**
	 * Registra um login bem-sucedido, zerando o contador de tentativas falhas, removendo qualquer
	 * bloqueio ativo e atualizando o instante do último login.
	 *
	 * @param now instante atual do login bem-sucedido
	 * @throws UserInactiveException se o usuário estiver inativo
	 * @throws UserLockedException se o usuário ainda estiver bloqueado no instante informado
	 */
	public void recordLoginSuccess(Instant now) {
		requireActive();
		Objects.requireNonNull(now, "Current timestamp is required");
		if (isLockedAt(now)) {
			throw new UserLockedException(lockedUntil);
		}
		failedLoginAttempts = 0;
		lockedUntil = null;
		lastLoginAt = now;
		touch(now);
	}

	/**
	 * Ativa o usuário, caso ainda não esteja ativo. Operação idempotente: se o usuário já
	 * estiver ativo, nada acontece.
	 *
	 * @param now instante atual, usado para atualizar {@code updatedAt} caso o estado mude
	 */
	public void activate(Instant now) {
		if (!active) {
			active = true;
			touch(now);
		}
	}

	/**
	 * Desativa o usuário, removendo qualquer bloqueio ativo. Operação idempotente: se o usuário
	 * já estiver inativo, nada acontece.
	 *
	 * @param anotherActiveOwnerExists indica se existe outro usuário ativo com a role
	 *        {@code OWNER}, usado para proteger a invariante do último owner
	 * @param now instante atual, usado para atualizar {@code updatedAt} caso o estado mude
	 * @throws LastOwnerException se este usuário for o último {@code OWNER} ativo do sistema e
	 *         {@code anotherActiveOwnerExists} for {@code false}
	 */
	public void deactivate(boolean anotherActiveOwnerExists, Instant now) {
		if (!active) {
			return;
		}
		protectLastOwner(anotherActiveOwnerExists, false);
		active = false;
		lockedUntil = null;
		touch(now);
	}

	/**
	 * Substitui o conjunto de roles atribuídas ao usuário, validando as novas roles e protegendo
	 * a invariante do último {@code OWNER} ativo.
	 *
	 * @param newRoles novo conjunto de roles a atribuir ao usuário; deve conter ao menos uma role
	 *        ativa
	 * @param anotherActiveOwnerExists indica se existe outro usuário ativo com a role
	 *        {@code OWNER}, usado para proteger a invariante do último owner
	 * @param now instante atual, usado para atualizar {@code updatedAt}
	 * @throws DomainValidationException se {@code newRoles} for inválido (vazio, nulo ou com elemento nulo)
	 * @throws InactiveRoleException se alguma das novas roles estiver inativa
	 * @throws LastOwnerException se este usuário for o último {@code OWNER} ativo do sistema, as
	 *         novas roles não incluírem {@code OWNER} e {@code anotherActiveOwnerExists} for {@code false}
	 */
	public void replaceRoles(Set<Role> newRoles, boolean anotherActiveOwnerExists, Instant now) {
		Set<Role> validatedRoles = validateRoles(newRoles);
		boolean willRemainOwner = validatedRoles.stream().anyMatch(role -> role.code() == RoleCode.OWNER);
		protectLastOwner(anotherActiveOwnerExists, willRemainOwner);
		roles = validatedRoles;
		touch(now);
	}

	/**
	 * Substitui o hash de senha atual do usuário.
	 *
	 * @param newPasswordHash novo hash de senha; obrigatório
	 * @param now instante atual, usado para atualizar {@code updatedAt}
	 */
	public void changePasswordHash(PasswordHash newPasswordHash, Instant now) {
		passwordHash = Objects.requireNonNull(newPasswordHash, "Password hash is required");
		touch(now);
	}

	/**
	 * Verifica se o usuário está bloqueado no instante informado.
	 *
	 * @param now instante a ser avaliado
	 * @return {@code true} se o usuário possuir um bloqueio ({@code lockedUntil}) ainda vigente
	 *         no instante informado; {@code false} caso contrário
	 */
	public boolean isLockedAt(Instant now) {
		Objects.requireNonNull(now, "Current timestamp is required");
		return lockedUntil != null && now.isBefore(lockedUntil);
	}

	/**
	 * Verifica se o usuário possui a role informada, independentemente do usuário estar ativo.
	 *
	 * @param roleCode código da role a verificar
	 * @return {@code true} se o usuário possuir uma role com o código informado
	 */
	public boolean hasRole(RoleCode roleCode) {
		return roles.stream().anyMatch(role -> role.code() == roleCode);
	}

	/**
	 * Verifica se o usuário, estando ativo, possui a permissão informada através de alguma de
	 * suas roles.
	 *
	 * @param permissionCode código da permissão a verificar
	 * @return {@code true} se o usuário estiver ativo e alguma de suas roles conceder a permissão
	 *         informada; {@code false} caso contrário (inclusive se o usuário estiver inativo)
	 */
	public boolean hasPermission(PermissionCode permissionCode) {
		return active && roles.stream().anyMatch(role -> role.grants(permissionCode));
	}

	/**
	 * Garante que o usuário está ativo antes de operações sensíveis (login, alterações de estado).
	 *
	 * @throws UserInactiveException se o usuário estiver inativo
	 */
	private void requireActive() {
		if (!active) {
			throw new UserInactiveException();
		}
	}

	/**
	 * Protege a invariante do último {@code OWNER} ativo do sistema.
	 *
	 * @param anotherActiveOwnerExists indica se existe outro usuário ativo com a role {@code OWNER}
	 * @param willRemainOwner indica se este usuário continuará com a role {@code OWNER} após a operação
	 * @throws LastOwnerException se este usuário for ativo, possuir atualmente a role
	 *         {@code OWNER}, não for continuar com essa role após a operação e não existir outro
	 *         owner ativo no sistema
	 */
	private void protectLastOwner(boolean anotherActiveOwnerExists, boolean willRemainOwner) {
		if (active && hasRole(RoleCode.OWNER) && !willRemainOwner && !anotherActiveOwnerExists) {
			throw new LastOwnerException();
		}
	}

	/**
	 * Atualiza o timestamp de última modificação do usuário, garantindo que ele nunca retroceda.
	 *
	 * @param now novo instante de atualização
	 * @throws DomainValidationException se {@code now} for anterior ao {@code updatedAt} atual
	 */
	private void touch(Instant now) {
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Updated timestamp cannot move backwards");
		}
		updatedAt = now;
	}

	/**
	 * Valida um conjunto de roles a ser atribuído ao usuário, garantindo que não seja vazio, não
	 * contenha elementos nulos e que todas as roles estejam ativas.
	 *
	 * @param roles conjunto bruto de roles informado
	 * @return uma cópia imutável do conjunto de roles, preservando a ordem de inserção
	 * @throws DomainValidationException se {@code roles} for {@code null}, vazio ou contiver elemento nulo
	 * @throws InactiveRoleException se alguma role do conjunto estiver inativa
	 */
	private static Set<Role> validateRoles(Set<Role> roles) {
		if (roles == null || roles.isEmpty()) {
			throw new DomainValidationException("User must have at least one role");
		}
		LinkedHashSet<Role> copy = new LinkedHashSet<>(roles);
		if (copy.contains(null)) {
			throw new DomainValidationException("User roles cannot contain null");
		}
		copy.forEach(Role::requireActive);
		return Collections.unmodifiableSet(copy);
	}

	/** @return o identificador único deste usuário */
	public UUID id() { return id; }
	/** @return o e-mail normalizado deste usuário */
	public NormalizedEmail email() { return email; }
	/** @return o hash da senha atual deste usuário */
	public PasswordHash passwordHash() { return passwordHash; }
	/** @return {@code true} se o usuário estiver ativo */
	public boolean active() { return active; }
	/** @return o status atual do processo de registro de cliente deste usuário */
	public CustomerRegistrationStatus customerRegistrationStatus() { return customerRegistrationStatus; }
	/** @return o identificador do cadastro de cliente associado, ou {@code null} se não aplicável */
	public UUID customerId() { return customerId; }
	/** @return o número de tentativas de login falhas consecutivas */
	public int failedLoginAttempts() { return failedLoginAttempts; }
	/** @return o instante até o qual o usuário está bloqueado, ou {@code null} se não bloqueado */
	public Instant lockedUntil() { return lockedUntil; }
	/** @return o instante do último login bem-sucedido, ou {@code null} se nunca autenticado */
	public Instant lastLoginAt() { return lastLoginAt; }
	/** @return o instante de criação deste usuário */
	public Instant createdAt() { return createdAt; }
	/** @return o instante da última atualização deste usuário */
	public Instant updatedAt() { return updatedAt; }
	/** @return a versão atual do usuário, usada para controle de concorrência otimista */
	public long version() { return version; }
	/** @return o conjunto imutável de roles atualmente atribuídas ao usuário */
	public Set<Role> roles() { return roles; }
}
