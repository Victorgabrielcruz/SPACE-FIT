package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.application.model.AuthenticatedIdentity;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serial;
import java.time.Clock;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Implementação de {@link UserDetails} do Spring Security que representa o usuário autenticado
 * no contexto do módulo Identity.
 *
 * <p>Também implementa {@link AuthenticatedIdentity}, o contrato de aplicação usado para expor o
 * usuário atualmente autenticado a casos de uso independentes do framework de segurança
 * utilizado. Encapsula os dados essenciais para autorização (roles e permissões, convertidos em
 * {@link GrantedAuthority} com os prefixos convencionais do Spring Security, como
 * {@code ROLE_OWNER}) e para as verificações de conta do Spring Security (habilitada, bloqueada,
 * etc.), sem nunca expor o hash de senha após a autenticação bem-sucedida (ver
 * {@link #withoutCredentials()}). O campo {@code passwordHash} é {@code transient} para nunca ser
 * serializado, inclusive quando este principal for armazenado na sessão HTTP gerenciada pelo
 * Spring Session JDBC.</p>
 */
public final class IdentityPrincipal implements UserDetails, AuthenticatedIdentity {

	@Serial
	private static final long serialVersionUID = 1L;

	private final UUID userId;
	private final String email;
	private final transient String passwordHash;
	private final boolean active;
	private final boolean accountNonLocked;
	private final Set<RoleCode> roles;
	private final Set<PermissionCode> permissions;
	private final Set<GrantedAuthority> authorities;

	/**
	 * Constrói um principal de identidade com todos os seus atributos, derivando as
	 * {@link GrantedAuthority} a partir das roles e permissões informadas.
	 *
	 * @param userId identificador único do usuário
	 * @param email e-mail do usuário, usado como username
	 * @param passwordHash hash da senha do usuário, ou {@code null} quando as credenciais já
	 *        foram removidas (ver {@link #withoutCredentials()})
	 * @param active {@code true} se a conta está ativa (habilitada)
	 * @param accountNonLocked {@code true} se a conta não está temporariamente bloqueada
	 * @param roles conjunto de códigos de roles atribuídas ao usuário
	 * @param permissions conjunto de códigos de permissões efetivas do usuário
	 */
	private IdentityPrincipal(UUID userId, String email, String passwordHash, boolean active,
			boolean accountNonLocked, Set<RoleCode> roles, Set<PermissionCode> permissions) {
		this.userId = userId;
		this.email = email;
		this.passwordHash = passwordHash;
		this.active = active;
		this.accountNonLocked = accountNonLocked;
		this.roles = Set.copyOf(roles);
		this.permissions = Set.copyOf(permissions);
		LinkedHashSet<GrantedAuthority> mappedAuthorities = new LinkedHashSet<>();
		roles.forEach(role -> mappedAuthorities.add(new SimpleGrantedAuthority("ROLE_" + role.name())));
		permissions.forEach(permission -> mappedAuthorities.add(new SimpleGrantedAuthority(permission.name())));
		this.authorities = Set.copyOf(mappedAuthorities);
	}

	/**
	 * Cria um {@link IdentityPrincipal} a partir de um agregado de domínio {@link User},
	 * extraindo suas roles e permissões efetivas.
	 *
	 * @param user agregado de domínio do usuário autenticado
	 * @param clock relógio usado para avaliar se o usuário está atualmente bloqueado
	 *        temporariamente
	 * @return um novo {@link IdentityPrincipal} representando o usuário informado, incluindo seu
	 *         hash de senha (para uso durante a validação de autenticação)
	 */
	public static IdentityPrincipal from(User user, Clock clock) {
		Set<RoleCode> roles = user.roles().stream().map(role -> role.code()).collect(java.util.stream.Collectors.toSet());
		Set<PermissionCode> permissions = user.roles().stream()
				.flatMap(role -> role.permissions().stream())
				.map(permission -> permission.code())
				.collect(java.util.stream.Collectors.toSet());
		return new IdentityPrincipal(user.id(), user.email().value(), user.passwordHash().value(), user.active(),
				!user.isLockedAt(clock.instant()), roles, permissions);
	}

	/**
	 * Retorna o identificador único do usuário autenticado.
	 *
	 * @return o identificador (UUID) do usuário
	 */
	public UUID userId() {
		return userId;
	}

	/**
	 * Retorna os códigos de roles atribuídas ao usuário autenticado.
	 *
	 * @return o conjunto imutável de códigos de roles do usuário
	 */
	public Set<RoleCode> roles() {
		return roles;
	}

	/**
	 * Retorna os códigos de permissões efetivas do usuário autenticado (derivadas de suas
	 * roles).
	 *
	 * @return o conjunto imutável de códigos de permissões do usuário
	 */
	public Set<PermissionCode> permissions() {
		return permissions;
	}

	/**
	 * Cria uma cópia deste principal sem o hash de senha, destinada a ser mantida no
	 * {@link org.springframework.security.core.context.SecurityContext} e na sessão HTTP após a
	 * autenticação bem-sucedida, evitando reter o segredo em memória além do necessário.
	 *
	 * @return uma cópia deste principal com o hash de senha removido
	 */
	public IdentityPrincipal withoutCredentials() {
		return new IdentityPrincipal(userId, email, null, active, accountNonLocked, roles, permissions);
	}

	/**
	 * Retorna as autoridades concedidas a este principal, derivadas das suas roles (prefixadas
	 * com {@code ROLE_}) e permissões.
	 *
	 * @return a coleção de {@link GrantedAuthority} deste principal
	 */
	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return authorities;
	}

	/**
	 * Retorna o hash de senha deste principal.
	 *
	 * @return o hash de senha, ou {@code null} caso as credenciais já tenham sido removidas
	 */
	@Override
	public String getPassword() {
		return passwordHash;
	}

	/**
	 * Retorna o nome de usuário (e-mail) deste principal.
	 *
	 * @return o e-mail do usuário, usado como username pelo Spring Security
	 */
	@Override
	public String getUsername() {
		return email;
	}

	/**
	 * Indica se a conta do usuário não expirou.
	 *
	 * @return sempre {@code true}, pois o módulo Identity não implementa expiração de conta
	 */
	@Override
	public boolean isAccountNonExpired() {
		return true;
	}

	/**
	 * Indica se a conta do usuário não está temporariamente bloqueada por tentativas de login
	 * falhas.
	 *
	 * @return {@code true} se a conta não está bloqueada no momento da criação deste principal
	 */
	@Override
	public boolean isAccountNonLocked() {
		return accountNonLocked;
	}

	/**
	 * Indica se as credenciais do usuário não expiraram.
	 *
	 * @return sempre {@code true}, pois o módulo Identity não implementa expiração de senha
	 */
	@Override
	public boolean isCredentialsNonExpired() {
		return true;
	}

	/**
	 * Indica se a conta do usuário está habilitada (ativa).
	 *
	 * @return {@code true} se o usuário está ativo
	 */
	@Override
	public boolean isEnabled() {
		return active;
	}

	/**
	 * Retorna uma representação textual segura deste principal, contendo apenas o identificador
	 * do usuário e suas roles, nunca o e-mail completo ou o hash de senha.
	 *
	 * @return representação textual deste principal
	 */
	@Override
	public String toString() {
		return "IdentityPrincipal[userId=" + userId + ", roles=" + roles + "]";
	}
}
