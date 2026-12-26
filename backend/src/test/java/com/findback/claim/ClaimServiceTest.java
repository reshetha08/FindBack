package com.findback.claim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.findback.auth.jwt.AuthUser;
import com.findback.category.Category;
import com.findback.category.RiskLevel;
import com.findback.claim.dto.ClaimAnswerRequest;
import com.findback.claim.dto.CreateClaimRequest;
import com.findback.common.audit.AuditService;
import com.findback.common.exception.ConflictException;
import com.findback.common.exception.RuleViolationException;
import com.findback.common.exception.TooManyRequestsException;
import com.findback.desk.Desk;
import com.findback.item.Item;
import com.findback.item.ItemAnswer;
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
class ClaimServiceTest {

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
	private AuditService auditService;

	private ClaimService claimService;

	@BeforeEach
	void setUp() {
		claimService = new ClaimService(
				claimRepository,
				claimAnswerRepository,
				itemRepository,
				itemAnswerRepository,
				userRepository,
				auditService,
				3);
	}

	private User verifiedUser(Long id, String email, String regNo) {
		User user = new User(email, "hash", "Test User", regNo, null);
		user.setEmailVerified(true);
		ReflectionTestUtils.setField(user, "id", id);
		return user;
	}

	private Item openItem(Long id, User finder, RiskLevel riskLevel, boolean isIdCard) {
		Category category = new Category("Earphones", riskLevel, isIdCard, riskLevel == RiskLevel.MEDIUM ? 2 : 0, true);
		Place place = new Place("Library");
		Desk desk = new Desk("Library desk", "Entrance");
		Item item = new Item("F-1001", finder, null, category, place, desk, LocalDate.of(2026, 12, 23), "Black", "Sony", null);
		item.setStatus(ItemStatus.OPEN);
		ReflectionTestUtils.setField(item, "id", id);
		return item;
	}

	private ItemAnswer itemAnswer(Long id, Item item, String question, String answer) {
		ItemAnswer ia = new ItemAnswer(item, null, question, false, answer);
		ReflectionTestUtils.setField(ia, "id", id);
		return ia;
	}

	@Test
	void ownItemIsRefused() {
		User finder = verifiedUser(1L, "finder@test.com", "23CSE001");
		Item item = openItem(10L, finder, RiskLevel.LOW, false);
		AuthUser authUser = new AuthUser(1L, "finder@test.com", Role.USER, null);

		when(userRepository.findById(1L)).thenReturn(Optional.of(finder));
		when(itemRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(item));

		RuleViolationException ex = assertThrows(
				RuleViolationException.class,
				() -> claimService.createClaim(authUser, 10L, new CreateClaimRequest(List.of())));
		assertEquals("You cannot claim your own item", ex.getMessage());
		verify(claimRepository, never()).saveAndFlush(any());
	}

	@Test
	void missingAnswerIsRefused() {
		User finder = verifiedUser(1L, "finder@test.com", "23CSE001");
		User claimant = verifiedUser(2L, "claimant@test.com", "23CSE002");
		Item item = openItem(10L, finder, RiskLevel.MEDIUM, false);
		ItemAnswer q1 = itemAnswer(100L, item, "Brand?", "Sony");
		ItemAnswer q2 = itemAnswer(101L, item, "Case colour?", "Black");
		AuthUser authUser = new AuthUser(2L, "claimant@test.com", Role.USER, null);

		when(userRepository.findById(2L)).thenReturn(Optional.of(claimant));
		when(itemRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(item));
		when(claimRepository.existsByItemIdAndClaimantId(10L, 2L)).thenReturn(false);
		when(claimRepository.countByClaimantIdAndCreatedAtAfter(eq(2L), any(Instant.class))).thenReturn(0L);
		when(itemAnswerRepository.findByItemIdWithTemplate(10L)).thenReturn(List.of(q1, q2));

		CreateClaimRequest request = new CreateClaimRequest(List.of(new ClaimAnswerRequest(100L, "Sony")));

		assertThrows(RuleViolationException.class, () -> claimService.createClaim(authUser, 10L, request));
		verify(claimRepository, never()).saveAndFlush(any());
	}

	@Test
	void duplicateClaimIsRefused() {
		User finder = verifiedUser(1L, "finder@test.com", "23CSE001");
		User claimant = verifiedUser(2L, "claimant@test.com", "23CSE002");
		Item item = openItem(10L, finder, RiskLevel.LOW, false);
		AuthUser authUser = new AuthUser(2L, "claimant@test.com", Role.USER, null);

		when(userRepository.findById(2L)).thenReturn(Optional.of(claimant));
		when(itemRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(item));
		when(claimRepository.existsByItemIdAndClaimantId(10L, 2L)).thenReturn(true);

		assertThrows(
				ConflictException.class,
				() -> claimService.createClaim(authUser, 10L, new CreateClaimRequest(List.of())));
		verify(claimRepository, never()).saveAndFlush(any());
	}

	@Test
	void dailyLimitIsRefused() {
		User finder = verifiedUser(1L, "finder@test.com", "23CSE001");
		User claimant = verifiedUser(2L, "claimant@test.com", "23CSE002");
		Item item = openItem(10L, finder, RiskLevel.LOW, false);
		AuthUser authUser = new AuthUser(2L, "claimant@test.com", Role.USER, null);

		when(userRepository.findById(2L)).thenReturn(Optional.of(claimant));
		when(itemRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(item));
		when(claimRepository.existsByItemIdAndClaimantId(10L, 2L)).thenReturn(false);
		when(claimRepository.countByClaimantIdAndCreatedAtAfter(eq(2L), any(Instant.class))).thenReturn(3L);

		assertThrows(
				TooManyRequestsException.class,
				() -> claimService.createClaim(authUser, 10L, new CreateClaimRequest(List.of())));
		verify(claimRepository, never()).saveAndFlush(any());
	}
}
