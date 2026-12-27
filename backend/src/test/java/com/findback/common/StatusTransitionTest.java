package com.findback.common;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.findback.claim.ClaimStatus;
import com.findback.common.exception.ConflictException;
import com.findback.item.ItemStatus;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class StatusTransitionTest {

	@Test
	void itemStatusTransitionsMatchSpecification() {
		Map<ItemStatus, Set<ItemStatus>> expected = new EnumMap<>(ItemStatus.class);
		expected.put(ItemStatus.PENDING_DROP, Set.of(ItemStatus.OPEN, ItemStatus.CANCELLED));
		expected.put(ItemStatus.OPEN, Set.of(ItemStatus.CLAIM_ACCEPTED, ItemStatus.CANCELLED, ItemStatus.EXPIRED));
		expected.put(ItemStatus.CLAIM_ACCEPTED, Set.of(ItemStatus.RETURNED, ItemStatus.OPEN));
		expected.put(ItemStatus.RETURNED, Set.of());
		expected.put(ItemStatus.CANCELLED, Set.of());
		expected.put(ItemStatus.EXPIRED, Set.of());

		for (ItemStatus from : ItemStatus.values()) {
			for (ItemStatus to : ItemStatus.values()) {
				boolean allowed = expected.get(from).contains(to);
				assertEquals(allowed, from.canTransitionTo(to), from + " -> " + to);
				if (allowed) {
					assertDoesNotThrow(() -> from.assertCanTransitionTo(to));
				} else {
					assertThrows(ConflictException.class, () -> from.assertCanTransitionTo(to));
				}
			}
		}
	}

	@Test
	void claimStatusTransitionsMatchSpecification() {
		Map<ClaimStatus, Set<ClaimStatus>> expected = new EnumMap<>(ClaimStatus.class);
		expected.put(ClaimStatus.PENDING, Set.of(
				ClaimStatus.ACCEPTED, ClaimStatus.DECLINED, ClaimStatus.NOT_SELECTED, ClaimStatus.WITHDRAWN));
		expected.put(ClaimStatus.ACCEPTED, Set.of(ClaimStatus.DECLINED));
		expected.put(ClaimStatus.DECLINED, Set.of());
		expected.put(ClaimStatus.NOT_SELECTED, Set.of());
		expected.put(ClaimStatus.WITHDRAWN, Set.of());

		for (ClaimStatus from : ClaimStatus.values()) {
			for (ClaimStatus to : ClaimStatus.values()) {
				boolean allowed = expected.get(from).contains(to);
				assertEquals(allowed, from.canTransitionTo(to), from + " -> " + to);
				if (allowed) {
					assertDoesNotThrow(() -> from.assertCanTransitionTo(to));
				} else {
					assertThrows(ConflictException.class, () -> from.assertCanTransitionTo(to));
				}
			}
		}
	}
}
