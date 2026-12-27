package com.findback.claim;

import com.findback.common.exception.ConflictException;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

public enum ClaimStatus {
	PENDING,
	ACCEPTED,
	DECLINED,
	NOT_SELECTED,
	WITHDRAWN;

	private static final Map<ClaimStatus, Set<ClaimStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(ClaimStatus.class);

	static {
		ALLOWED_TRANSITIONS.put(PENDING, Set.of(ACCEPTED, DECLINED, NOT_SELECTED, WITHDRAWN));
		// Only used by the not-collected scheduled job.
		ALLOWED_TRANSITIONS.put(ACCEPTED, Set.of(DECLINED));
		ALLOWED_TRANSITIONS.put(DECLINED, Set.of());
		ALLOWED_TRANSITIONS.put(NOT_SELECTED, Set.of());
		ALLOWED_TRANSITIONS.put(WITHDRAWN, Set.of());
	}

	public boolean canTransitionTo(ClaimStatus next) {
		return next != null && ALLOWED_TRANSITIONS.getOrDefault(this, Set.of()).contains(next);
	}

	public void assertCanTransitionTo(ClaimStatus next) {
		assertCanTransitionTo(next, "Cannot transition claim status from " + this + " to " + next);
	}

	public void assertCanTransitionTo(ClaimStatus next, String message) {
		if (!canTransitionTo(next)) {
			throw new ConflictException(message);
		}
	}
}
