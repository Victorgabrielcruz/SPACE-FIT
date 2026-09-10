package com.spacefit.identity.api.admin;

import com.spacefit.identity.domain.authorization.PermissionCode;

/**
 * DTO de resposta que representa uma permissão (permission) do sistema de autorização, associada
 * a uma ou mais roles.
 *
 * @param code código único da permissão (ex.: {@code USER_MANAGE}, {@code AUDIT_READ})
 */
public record PermissionResponse(PermissionCode code) {
}
