package com.findback.claim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.findback.auth.jwt.AuthUser;
import com.findback.category.Category;
import com.findback.category.RiskLevel;
import com.findback.claim.dto.DeclineClaimRequest;
import com.findback.claim.dto.DeskClaimResponse;
import com.findback.common.audit.AuditService;
import com.findback.common.exception.ConflictException;
import com.findback.common.exception.ForbiddenActionException;
import com.findback.common.exception.RuleViolationException;
import com.findback.common.mail.EmailService;
import com.findback.desk.Desk;
import com.findback.handover.HandoverService;
import com.findback.handover.dto.ReturnItemRequest;
import com.findback.item.Item;
import com.findback.item.ItemAnswerRepository;
import com.findback.item.ItemRepository;
import com.findback.item.ItemStatus;
import com.findback.place.Place;
import com.findback.user.Role;
import com.findback.user.User;
import com.findback.user.UserRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ClaimReviewServiceTest {

	@Mock
	private ClaimRepository claimRepository;

	@Mock
	private ClaimAnswerRepository claimAnswerRepository;

	@Mock
	private ItemRepository itemRepository;

	@Mock
	private ItemAnswerRepository itemAnswerRepository;

	@Mock
	private UserRepository userRepository;

	@Mock
	private EmailService emailService;

	@Mock
	private AuditService auditService;

	private ClaimReviewService claimReviewService;
	private HandoverService handoverService;

	@BeforeEach
	void setUp() {
		claimReviewService = new ClaimReviewService(
				claimRepository,
				claimAnswerRepository,
				itemRepository,
				itemAnswerRepository,
				userRepository,
				emailService,
				auditService);
		handoverService = new HandoverService(
				claimRepository,
				itemRepository,
				itemAnswerRepository,
				userRepository,
				auditService);
	}

	private Desk desk(Long id, String name) {
		Desk desk = new Desk(name, "Location");
		ReflectionTestUtils.setField(desk, "id", id);
		return desk;
	}

	private User user(Long id, String email, Role role, Desk desk) {
		User user = new User(email, "hash", "Test User", "23CSE" + id, null);
		user.setRole(role);
		user.setDesk(desk);
		user.setEmailVerified(true);
		ReflectionTestUtils.setField(user, "id", id);
		return user;
	}

	private Item item(Long id, User finder, Desk desk, ItemStatus status) {
		Category category = new Category("Wallet", RiskLevel.HIGH, false, 3, false);
		Place place = new Place("Library");
		Item item = new Item("F-1001", finder, null, category, place, desk, LocalDate.of(2026, 12, 23), null, "Brown leather", null);
		item.setStatus(status);
		ReflectionTestUtils.setField(item, "id", id);
		return item;
	}

	private Claim claim(Long id, Item item, User claimant, ClaimStatus status) {
		Claim claim = new Claim(item, claimant);
		claim.setStatus(status);
		ReflectionTestUtils.setField(claim, "id", id);
		return claim;
	}

	@Test
	void ownClaimRefusedOnAccept() {
		Desk desk = desk(1L, "Library desk");
		User staff = user(10L, "staff@test.com", Role.DESK_STAFF, desk);
		User finder = user(2L, "finder@test.com", Role.USER, null);
		Item item = item(100L, finder, desk, ItemStatus.OPEN);
		Claim ownClaim = claim(200L, item, staff, ClaimStatus.PENDING);
		AuthUser authStaff = new AuthUser(10L, "staff@test.com", Role.DESK_STAFF, 1L);

		when(claimRepository.findItemIdById(200L)).thenReturn(Optional.of(100L));
		when(itemRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(item));
		when(claimRepository.findByIdWithDetails(200L)).thenReturn(Optional.of(ownClaim));

		ForbiddenActionException ex = assertThrows(
				ForbiddenActionException.class,
				() -> claimReviewService.acceptClaim(authStaff, 200L));
		assertEquals("You cannot review your own claim", ex.getMessage());
	}

	@Test
	void ownClaimRefusedOnDecline() {
		Desk desk = desk(1L, "Library desk");
		User staff = user(10L, "staff@test.com", Role.DESK_STAFF, desk);
		User finder = user(2L, "finder@test.com", Role.USER, null);
		Item item = item(100L, finder, desk, ItemStatus.OPEN);
		Claim ownClaim = claim(200L, item, staff, ClaimStatus.PENDING);
		AuthUser authStaff = new AuthUser(10L, "staff@test.com", Role.DESK_STAFF, 1L);

		when(claimRepository.findByIdWithDetails(200L)).thenReturn(Optional.of(ownClaim));

		ForbiddenActionException ex = assertThrows(
				ForbiddenActionException.class,
				() -> claimReviewService.declineClaim(authStaff, 200L, new DeclineClaimRequest("Wrong answers")));
		assertEquals("You cannot review your own claim", ex.getMessage());
	}

	@Test
	void acceptMarksOtherPendingClaimsNotSelected() {
		Desk desk = desk(1L, "Library desk");
		User staff = user(10L, "staff@test.com", Role.DESK_STAFF, desk);
		User finder = user(2L, "finder@test.com", Role.USER, null);
		User claimant = user(3L, "claimant@test.com", Role.USER, null);
		Item item = item(100L, finder, desk, ItemStatus.OPEN);
		Claim pendingClaim = claim(200L, item, claimant, ClaimStatus.PENDING);
		AuthUser authStaff = new AuthUser(10L, "staff@test.com", Role.DESK_STAFF, 1L);

		when(claimRepository.findItemIdById(200L)).thenReturn(Optional.of(100L));
		when(itemRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(item));
		when(claimRepository.findByIdWithDetails(200L)).thenReturn(Optional.of(pendingClaim));
		when(userRepository.getReferenceById(10L)).thenReturn(staff);
		when(claimRepository.markOtherPendingClaimsNotSelected(eq(100L), eq(200L), eq(staff), any(Instant.class)))
				.thenReturn(2);
		when(itemAnswerRepository.findByItemIdWithTemplate(100L)).thenReturn(List.of());
		when(claimAnswerRepository.findByClaimIdInWithItemAnswer(List.of(200L))).thenReturn(List.of());

		DeskClaimResponse response = claimReviewService.acceptClaim(authStaff, 200L);

		assertEquals(ClaimStatus.ACCEPTED, response.status());
		assertEquals(ItemStatus.CLAIM_ACCEPTED, item.getStatus());
		assertEquals(200L, item.getAcceptedClaimId());
		verify(claimRepository).markOtherPendingClaimsNotSelected(eq(100L), eq(200L), eq(staff), any(Instant.class));
		verify(emailService).sendEmail(eq("claimant@test.com"), any(), any());
	}

	@Test
	void acceptNonPendingClaimRefused() {
		Desk desk = desk(1L, "Library desk");
		User finder = user(2L, "finder@test.com", Role.USER, null);
		User claimant = user(3L, "claimant@test.com", Role.USER, null);
		Item item = item(100L, finder, desk, ItemStatus.OPEN);
		Claim declinedClaim = claim(200L, item, claimant, ClaimStatus.DECLINED);
		AuthUser authStaff = new AuthUser(10L, "staff@test.com", Role.DESK_STAFF, 1L);

		when(claimRepository.findItemIdById(200L)).thenReturn(Optional.of(100L));
		when(itemRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(item));
		when(claimRepository.findByIdWithDetails(200L)).thenReturn(Optional.of(declinedClaim));

		assertThrows(ConflictException.class, () -> claimReviewService.acceptClaim(authStaff, 200L));
	}

	@Test
	void declineWithoutReasonRefused() {
		AuthUser authStaff = new AuthUser(10L, "staff@test.com", Role.DESK_STAFF, 1L);

		assertThrows(
				RuleViolationException.class,
				() -> claimReviewService.declineClaim(authStaff, 200L, new DeclineClaimRequest("  ")));
	}

	@Test
	void returnWithIdVerifiedFalseAndNoReasonRefused() {
		Desk desk = desk(1L, "Library desk");
		User finder = user(2L, "finder@test.com", Role.USER, null);
		User claimant = user(3L, "claimant@test.com", Role.USER, null);
		Item item = item(100L, finder, desk, ItemStatus.CLAIM_ACCEPTED);
		item.setAcceptedClaimId(200L);
		Claim acceptedClaim = claim(200L, item, claimant, ClaimStatus.ACCEPTED);
		AuthUser authStaff = new AuthUser(10L, "staff@test.com", Role.DESK_STAFF, 1L);

		when(itemRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(item));
		when(claimRepository.findByIdWithDetails(200L)).thenReturn(Optional.of(acceptedClaim));

		assertThrows(
				RuleViolationException.class,
				() -> handoverService.returnItem(authStaff, 100L, new ReturnItemRequest(false, "")));
	}

	@Test
	void returnNonAcceptedItemRefused() {
		Desk desk = desk(1L, "Library desk");
		User finder = user(2L, "finder@test.com", Role.USER, null);
		Item item = item(100L, finder, desk, ItemStatus.OPEN);
		AuthUser authStaff = new AuthUser(10L, "staff@test.com", Role.DESK_STAFF, 1L);

		when(itemRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(item));

		assertThrows(
				ConflictException.class,
				() -> handoverService.returnItem(authStaff, 100L, new ReturnItemRequest(true, null)));
	}

	@Test
	void otherDeskRefusedOnAcceptAndReturn() {
		Desk otherDesk = desk(2L, "Security desk");
		User finder = user(2L, "finder@test.com", Role.USER, null);
		User claimant = user(3L, "claimant@test.com", Role.USER, null);
		Item item = item(100L, finder, otherDesk, ItemStatus.OPEN);
		Claim pendingClaim = claim(200L, item, claimant, ClaimStatus.PENDING);
		AuthUser authStaff = new AuthUser(10L, "staff@test.com", Role.DESK_STAFF, 1L);

		when(claimRepository.findItemIdById(200L)).thenReturn(Optional.of(100L));
		when(itemRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(item));
		when(claimRepository.findByIdWithDetails(200L)).thenReturn(Optional.of(pendingClaim));
		when(itemRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(item));

		assertThrows(ForbiddenActionException.class, () -> claimReviewService.acceptClaim(authStaff, 200L));
		assertThrows(
				ForbiddenActionException.class,
				() -> handoverService.returnItem(authStaff, 100L, new ReturnItemRequest(true, null)));
	}
}
