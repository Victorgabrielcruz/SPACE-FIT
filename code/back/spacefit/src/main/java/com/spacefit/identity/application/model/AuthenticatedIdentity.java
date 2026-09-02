package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.RoleCode;

import java.util.Set;
import java.util.UUID;

/**
 * Safe identity projection shared with inbound adapters. It deliberately omits
 * credentials, session identifiers and internal login counters.
 */
public interface AuthenticatedIdentity {

	UUID userId();

	Set<RoleCode> roles();

	Set<PermissionCode> permissions();
}
