package com.spacefit.identity.domain.authorization;

import com.spacefit.identity.domain.DomainValidationException;

import java.util.Objects;
import java.util.UUID;

/**
 * Entidade de domínio que representa uma permissão granular do sistema, identificada por um
 * {@link PermissionCode} único e acompanhada de uma descrição legível para humanos.
 *
 * <p>Permissões são atribuídas a {@link Role roles}, que por sua vez são atribuídas a usuários,
 * formando o modelo de controle de acesso baseado em papéis (RBAC) do SPACE-FIT. A igualdade
 * entre instâncias desta classe é definida exclusivamente pelo {@code code}, permitindo o uso
 * seguro em {@link java.util.Set} e mapas mesmo quando a descrição varia.</p>
 */
public final class Permission {

	private static final int MAX_DESCRIPTION_LENGTH = 255;

	private final UUID id;
	private final PermissionCode code;
	private final String description;

	/**
	 * Cria uma permissão validando seus dados obrigatórios.
	 *
	 * @param id identificador único da permissão; obrigatório
	 * @param code código único da permissão; obrigatório
	 * @param description descrição legível da permissão; obrigatória, não pode estar em branco e
	 *        limitada a {@value #MAX_DESCRIPTION_LENGTH} caracteres
	 * @throws DomainValidationException se {@code description} for nula, em branco ou exceder o
	 *         tamanho máximo permitido
	 */
	public Permission(UUID id, PermissionCode code, String description) {
		this.id = Objects.requireNonNull(id, "Permission id is required");
		this.code = Objects.requireNonNull(code, "Permission code is required");
		this.description = normalizeDescription(description);
	}

	/**
	 * Normaliza e valida a descrição da permissão.
	 *
	 * @param description descrição bruta informada
	 * @return a descrição normalizada (sem espaços nas extremidades)
	 * @throws DomainValidationException se a descrição for nula, em branco ou exceder o tamanho
	 *         máximo permitido
	 */
	private static String normalizeDescription(String description) {
		if (description == null || description.isBlank()) {
			throw new DomainValidationException("Permission description is required");
		}
		String normalized = description.trim();
		if (normalized.length() > MAX_DESCRIPTION_LENGTH) {
			throw new DomainValidationException("Permission description exceeds 255 characters");
		}
		return normalized;
	}

	/** @return o identificador único desta permissão */
	public UUID id() {
		return id;
	}

	/** @return o código único que identifica esta permissão */
	public PermissionCode code() {
		return code;
	}

	/** @return a descrição legível desta permissão */
	public String description() {
		return description;
	}

	/**
	 * Duas permissões são consideradas iguais quando possuem o mesmo {@link #code()}, independente
	 * de {@code id} ou {@code description}.
	 *
	 * @param other objeto a ser comparado
	 * @return {@code true} se {@code other} for uma {@link Permission} com o mesmo código
	 */
	@Override
	public boolean equals(Object other) {
		return this == other || other instanceof Permission permission && code == permission.code;
	}

	/**
	 * @return o hash code baseado exclusivamente no {@link #code()}, consistente com {@link #equals(Object)}
	 */
	@Override
	public int hashCode() {
		return code.hashCode();
	}
}
