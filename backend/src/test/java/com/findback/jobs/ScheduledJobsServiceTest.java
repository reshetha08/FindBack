package com.findback.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.findback.category.Category;
import com.findback.category.RiskLevel;
import com.findback.claim.Claim;
import com.findback.claim.ClaimAnswerRepository;
import com.findback.claim.ClaimRepository;
import com.findback.claim.ClaimStatus;
import com.findback.common.audit.AuditService;
import com.findback.common.mail.EmailService;
import com.findback.common.storage.PhotoStorage;
import com.findback.desk.Desk;
import com.findback.item.Item;
import com.findback.item.ItemAnswerRepository;
import com.findback.item.ItemRepository;
import com.findback.item.ItemStatus;
import com.findback.place.Place;
import com.findback.user.User;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ScheduledJobsServiceTest {

	private static final Instant NOW = Instant.parse("2026-12-27T02:30:00Z");

	@Mock
	private ItemRepository itemRepository;

	@Mock
	private ItemAnswerRepository itemAnswerRepository;

	@Mock
	private ClaimRepository claimRepository;

	@Mock
	private ClaimAnswerRepository claimAnswerRepository;

	@Mock
	private PhotoStorage photoStorage;

	@Mock
	private AuditService auditService;

	@Mock
	private EmailService emailService;

	private ScheduledJobsService jobsService;

	@BeforeEach
	void setUp() {
		Clock fixedClock = Clock.fixed(NOW, ZoneOffset.UTC);
		JobItemProcessor processor = new JobItemProcessor(
				itemRepository,
				itemAnswerRepository,
				claimRepository,
				claimAnswerRepository,
				photoStorage,
				auditService,
				emailService);
		jobsService = new ScheduledJobsService(
				itemRepository,
				claimRepository,
				processor,
				fixedClock,
				3,
				7,
				14,
				30,
				30);
	}

	private User user(Long id, String email) {
		User user = new User(email, "hash", "Test User", "23CSE" + id, null);
		ReflectionTestUtils.setField(user, "id", id);
		return user;
	}

	private Item item(Long id, User finder, ItemStatus status) {
		Category category = new Category("Phone", RiskLevel.HIGH, false, 3, false);
		Place place = new Place("Library");
		Desk desk = new Desk("Library desk", "Entrance");
		Item item = new Item("F-1001", finder, null, category, place, desk, LocalDate.of(2026, 12, 1), null, "Black phone", null);
		item.setStatus(status);
		item.setPrivatePhotoUrl("https://example.invalid/photo/private");
		ReflectionTestUtils.setField(item, "id", id);
		return item;
	}

	@Test
	void pendingDropCancelsOnlyOldItems() {
		User finder = user(1L, "finder@test.com");
		Item oldItem = item(10L, finder, ItemStatus.PENDING_DROP);
		ReflectionTestUtils.setField(oldItem, "createdAt", NOW.minus(4, ChronoUnit.DAYS));
		Item recentItem = item(11L, finder, ItemStatus.PENDING_DROP);
		ReflectionTestUtils.setField(recentItem, "createdAt", NOW.minus(1, ChronoUnit.DAYS));

		when(itemRepository.findPendingDropIdsCreatedBefore(NOW.minus(3, ChronoUnit.DAYS)))
				.thenReturn(List.of(10L, 11L));
		when(itemRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(oldItem));
		when(itemRepository.findByIdWithDetails(11L)).thenReturn(Optional.of(recentItem));

		int processed = jobsService.runPendingDrop();

		assertEquals(1, processed);
		assertEquals(ItemStatus.CANCELLED, oldItem.getStatus());
		assertEquals(NOW, oldItem.getClosedAt());
		assertEquals(ItemStatus.PENDING_DROP, recentItem.getStatus());
		verify(auditService).log(isNull(), eq("ITEM_AUTO_CANCELLED"), eq("ITEM"), eq(10L), any());
		verify(emailService).sendEmail(eq("finder@test.com"), any(), any());
	}

	@Test
	void notCollectedReopensItemAndDeclinesClaim() {
		User finder = user(1L, "finder@test.com");
		User claimant = user(2L, "claimant@test.com");
		Item item = item(10L, finder, ItemStatus.CLAIM_ACCEPTED);
		item.setAcceptedClaimId(20L);
		Claim claim = new Claim(item, claimant);
		claim.setStatus(ClaimStatus.ACCEPTED);
		claim.setAcceptedAt(NOW.minus(15, ChronoUnit.DAYS));
		ReflectionTestUtils.setField(claim, "id", 20L);

		when(claimRepository.findAcceptedIdsForNotCollected(NOW.minus(14, ChronoUnit.DAYS)))
				.thenReturn(List.of(20L));
		when(claimRepository.findItemIdById(20L)).thenReturn(Optional.of(10L));
		when(itemRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(item));
		when(claimRepository.findByIdWithDetails(20L)).thenReturn(Optional.of(claim));

		int processed = jobsService.runNotCollected();

		assertEquals(1, processed);
		assertEquals(ClaimStatus.DECLINED, claim.getStatus());
		assertEquals("Not collected within 14 days", claim.getDeclineReason());
		assertEquals(ItemStatus.OPEN, item.getStatus());
		assertNull(item.getAcceptedClaimId());
		verify(auditService).log(isNull(), eq("CLAIM_EXPIRED"), eq("CLAIM"), eq(20L), any());
		verify(auditService).log(isNull(), eq("ITEM_REOPENED"), eq("ITEM"), eq(10L), any());
		verify(emailService).sendEmail(eq("claimant@test.com"), any(), any());
	}

	@Test
	void openExpirySkipsItemsWithPendingClaims() {
		User finder = user(1L, "finder@test.com");
		Item oldOpenWithPending = item(10L, finder, ItemStatus.OPEN);
		oldOpenWithPending.setReceivedAt(NOW.minus(31, ChronoUnit.DAYS));
		Item oldOpenNoPending = item(11L, finder, ItemStatus.OPEN);
		oldOpenNoPending.setReceivedAt(NOW.minus(31, ChronoUnit.DAYS));

		when(itemRepository.findOpenIdsForExpiry(NOW.minus(30, ChronoUnit.DAYS)))
				.thenReturn(List.of(10L, 11L));
		when(itemRepository.findById(10L)).thenReturn(Optional.of(oldOpenWithPending));
		when(itemRepository.findById(11L)).thenReturn(Optional.of(oldOpenNoPending));
		when(claimRepository.existsByItemIdAndStatus(10L, ClaimStatus.PENDING)).thenReturn(true);
		when(claimRepository.existsByItemIdAndStatus(11L, ClaimStatus.PENDING)).thenReturn(false);

		int processed = jobsService.runOpenExpiry();

		assertEquals(1, processed);
		assertEquals(ItemStatus.OPEN, oldOpenWithPending.getStatus());
		assertEquals(ItemStatus.EXPIRED, oldOpenNoPending.getStatus());
		assertNotNull(oldOpenNoPending.getClosedAt());
		verify(auditService, never()).log(any(), eq("ITEM_EXPIRED"), eq("ITEM"), eq(10L), any());
		verify(auditService).log(isNull(), eq("ITEM_EXPIRED"), eq("ITEM"), eq(11L), any());
	}

	@Test
	void cleanupIsIdempotent() {
		User finder = user(1L, "finder@test.com");
		Item closedItem = item(10L, finder, ItemStatus.RETURNED);
		closedItem.setClosedAt(NOW.minus(31, ChronoUnit.DAYS));
		closedItem.setIdCardRegNo("23CSE001");

		when(itemRepository.findClosedIdsWithPrivateData(NOW.minus(30, ChronoUnit.DAYS)))
				.thenReturn(List.of(10L));
		when(itemRepository.findById(10L)).thenReturn(Optional.of(closedItem));
		when(claimAnswerRepository.deleteByItemId(10L)).thenReturn(2, 0);
		when(itemAnswerRepository.deleteByItemId(10L)).thenReturn(3, 0);

		int firstRun = jobsService.runCleanup();
		int secondRun = jobsService.runCleanup();

		assertEquals(1, firstRun);
		assertEquals(0, secondRun);
		assertNull(closedItem.getPrivateDescription());
		assertNull(closedItem.getPrivatePhotoUrl());
		assertNull(closedItem.getIdCardRegNo());
		verify(auditService, times(1)).log(isNull(), eq("ITEM_PRIVATE_DATA_PURGED"), eq("ITEM"), eq(10L), any());
	}
}
