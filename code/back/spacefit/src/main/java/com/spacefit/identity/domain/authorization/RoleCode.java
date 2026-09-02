package com.spacefit.identity.domain.authorization;

public enum RoleCode {
	CUSTOMER(false),
	OWNER(false),
	EMPLOYEE(true),
	MANAGER(true);

	private final boolean reservedForFutureUse;

	RoleCode(boolean reservedForFutureUse) {
		this.reservedForFutureUse = reservedForFutureUse;
	}

	public boolean isReservedForFutureUse() {
		return reservedForFutureUse;
	}
}
