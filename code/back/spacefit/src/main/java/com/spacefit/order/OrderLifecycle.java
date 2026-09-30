package com.spacefit.order;

/** Canonical Order states. PAID is retained only to read orders approved before migration. */
public enum OrderLifecycle {
	PENDING_PAYMENT,
	PAID,
	IN_PREPARATION,
	SHIPPED,
	DELIVERED,
	CANCELLED;

	public boolean canTransitionTo(OrderLifecycle next) {
		return switch (this) {
			case PENDING_PAYMENT -> next == IN_PREPARATION || next == CANCELLED;
			case IN_PREPARATION -> next == SHIPPED || next == CANCELLED;
			case SHIPPED -> next == DELIVERED;
			case PAID, DELIVERED, CANCELLED -> false;
		};
	}

	public void requireTransitionTo(OrderLifecycle next) {
		if (next == null || !canTransitionTo(next)) {
			throw new IllegalStateException("Invalid Order lifecycle transition");
		}
	}
}
