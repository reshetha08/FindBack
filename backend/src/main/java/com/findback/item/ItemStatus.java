package com.findback.item;

import com.findback.common.exception.ConflictException;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

public enum ItemStatus {
	PENDING_DROP,
	OPEN,
	CLAIM_ACCEPTED,
	RETURNED,
	CANCELLED,
	EXPIRED;

	private static final Map<ItemStatus, Set<ItemStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(ItemStatus.class);

	static {
		ALLOWED_TRANSITIONS.put(PENDING_DROP, Set.of(OPEN, CANCELLED));
		ALLOWED_TRANSITIONS.put(OPEN, Set.of(CLAIM_ACCEPTED, CANCELLED, EXPIRED));
		ALLOWED_TRANSITIONS.put(CLAIM_ACCEPTED, Set.of(RETURNED, OPEN));
		ALLOWED_TRANSITIONS.put(RETURNED, Set.of());
		ALLOWED_TRANSITIONS.put(CANCELLED, Set.of());
		ALLOWED_TRANSITIONS.put(EXPIRED, Set.of());
	}

	public boolean canTransitionTo(ItemStatus next) {
		return next != null && ALLOWED_TRANSITIONS.getOrDefault(this, Set.of()).contains(next);
	}

	public void assertCanTransitionTo(ItemStatus next) {
		assertCanTransitionTo(next, "Cannot transition item status from " + this + " to " + next);
	}

	public void assertCanTransitionTo(ItemStatus next, String message) {
		if (!canTransitionTo(next)) {
			throw new ConflictException(message);
		}
	}
}
