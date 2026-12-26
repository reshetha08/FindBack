package com.findback.claim;

import com.findback.auth.jwt.AuthUser;
import com.findback.category.RiskLevel;
import com.findback.claim.dto.ClaimAnswerRequest;
import com.findback.claim.dto.ClaimResponse;
import com.findback.claim.dto.CreateClaimRequest;
import com.findback.claim.dto.DeskClaimPageResponse;
import com.findback.claim.dto.DeskClaimResponse;
import com.findback.claim.dto.ItemQuestionResponse;
import com.findback.common.audit.AuditService;
import com.findback.common.exception.ConflictException;
import com.findback.common.exception.ForbiddenActionException;
import com.findback.common.exception.NotFoundException;
import com.findback.common.exception.RuleViolationException;
import com.findback.common.exception.TooManyRequestsException;
import com.findback.item.Item;
import com.findback.item.ItemAnswer;
import com.findback.item.ItemAnswerRepository;
import com.findback.item.ItemRepository;
import com.findback.item.ItemStatus;
import com.findback.user.Role;
import com.findback.user.User;
import com.findback.user.UserRepository;
import com.findback.user.UserStatus;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClaimService {

	private static final int MAX_PAGE_SIZE = 50;
	private static final int MAX_ANSWER_LENGTH = 500;

	private final ClaimRepository claimRepository;
	private final ClaimAnswerRepository claimAnswerRepository;
	private final ItemRepository itemRepository;
	private final ItemAnswerRepository itemAnswerRepository;
	private final UserRepository userRepository;
	private final AuditService auditService;
	private final int maxClaimsPerDay;

	public ClaimService(
			ClaimRepository claimRepository,
			ClaimAnswerRepository claimAnswerRepository,
			ItemRepository itemRepository,
			ItemAnswerRepository itemAnswerRepository,
			UserRepository userRepository,
			AuditService auditService,
			@Value("${app.claims.max-per-day:3}") int maxClaimsPerDay) {
		this.claimRepository = claimRepository;
		this.claimAnswerRepository = claimAnswerRepository;
		this.itemRepository = itemRepository;
		this.itemAnswerRepository = itemAnswerRepository;
		this.userRepository = userRepository;
		this.auditService = auditService;
		this.maxClaimsPerDay = maxClaimsPerDay;
	}

	@Transactional(readOnly = true)
	public List<ItemQuestionResponse> getItemQuestions(Long itemId) {
		Item item = itemRepository.findByIdWithDetails(itemId)
				.orElseThrow(() -> new NotFoundException("Item not found"));
		if (item.getStatus() != ItemStatus.OPEN || item.getCategory().isIdCard()) {
			throw new NotFoundException("Item not found");
		}
		if (item.getCategory().getRiskLevel() == RiskLevel.LOW) {
			return List.of();
		}
		return itemAnswerRepository.findByItemIdWithTemplate(itemId).stream()
				.map(ItemQuestionResponse::from)
				.toList();
	}

	@Transactional
	public ClaimResponse createClaim(AuthUser currentUser, Long itemId, CreateClaimRequest request) {
		User claimant = userRepository.findById(currentUser.id())
				.orElseThrow(() -> new NotFoundException("User not found"));
		if (claimant.getStatus() != UserStatus.ACTIVE || !claimant.isEmailVerified()) {
			throw new ForbiddenActionException("Only verified active users can submit claims");
		}

		Item item = itemRepository.findByIdWithDetails(itemId)
				.orElseThrow(() -> new NotFoundException("Item not found"));
		if (item.getStatus() != ItemStatus.OPEN) {
			throw new NotFoundException("Item not found");
		}

		if (item.getCategory().isIdCard()) {
			String ownerRegNo = item.getIdCardRegNo();
			String claimantRegNo = claimant.getRegNo();
			if (ownerRegNo == null || claimantRegNo == null || !ownerRegNo.equalsIgnoreCase(claimantRegNo)) {
				throw new NotFoundException("Item not found");
			}
		}

		if (item.getFinder().getId().equals(claimant.getId())) {
			throw new RuleViolationException("You cannot claim your own item");
		}

		if (claimRepository.existsByItemIdAndClaimantId(item.getId(), claimant.getId())) {
			throw new ConflictException("You have already submitted a claim for this item");
		}

		Instant since = Instant.now().minus(24, ChronoUnit.HOURS);
		if (claimRepository.countByClaimantIdAndCreatedAtAfter(claimant.getId(), since) >= maxClaimsPerDay) {
			throw new TooManyRequestsException("Daily claim limit reached (" + maxClaimsPerDay + " claims per 24 hours)");
		}

		List<ClaimAnswerRequest> answerRequests = (request != null && request.answers() != null)
				? request.answers()
				: List.of();
		List<ClaimAnswer> answersToSave = validateAndPrepareAnswers(item, answerRequests);

		Claim savedClaim;
		try {
			savedClaim = claimRepository.saveAndFlush(new Claim(item, claimant));
		} catch (DataIntegrityViolationException ex) {
			throw new ConflictException("You have already submitted a claim for this item");
		}

		if (!answersToSave.isEmpty()) {
			List<ClaimAnswer> boundAnswers = new ArrayList<>(answersToSave.size());
			for (ClaimAnswer answer : answersToSave) {
				boundAnswers.add(new ClaimAnswer(savedClaim, answer.getItemAnswer(), answer.getAnswerText()));
			}
			claimAnswerRepository.saveAll(boundAnswers);
		}

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("claimId", savedClaim.getId());
		details.put("itemId", item.getId());
		auditService.log(claimant.getId(), "CLAIM_CREATED", "CLAIM", savedClaim.getId(), details);

		return ClaimResponse.from(savedClaim);
	}

	@Transactional(readOnly = true)
	public List<ClaimResponse> listMyClaims(Long userId) {
		return claimRepository.findByClaimantIdWithItemDetails(userId).stream()
				.map(ClaimResponse::from)
				.toList();
	}

	@Transactional
	public ClaimResponse withdrawClaim(AuthUser currentUser, Long claimId) {
		Claim claim = claimRepository.findByIdWithDetails(claimId)
				.orElseThrow(() -> new NotFoundException("Claim not found"));
		if (!claim.getClaimant().getId().equals(currentUser.id())) {
			throw new NotFoundException("Claim not found");
		}
		if (claim.getStatus() != ClaimStatus.PENDING) {
			throw new ConflictException("Only PENDING claims can be withdrawn");
		}

		claim.setStatus(ClaimStatus.WITHDRAWN);

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("claimId", claim.getId());
		details.put("itemId", claim.getItem().getId());
		auditService.log(currentUser.id(), "CLAIM_WITHDRAWN", "CLAIM", claim.getId(), details);

		return ClaimResponse.from(claim);
	}

	@Transactional(readOnly = true)
	public DeskClaimPageResponse listDeskClaims(AuthUser staff, ClaimStatus status, int page, int size) {
		Long staffDeskId = requireStaffDeskId(staff);
		if (page < 0) {
			throw new RuleViolationException("page must be greater than or equal to 0");
		}
		if (size < 1) {
			throw new RuleViolationException("size must be greater than or equal to 1");
		}

		ClaimStatus effectiveStatus = status != null ? status : ClaimStatus.PENDING;
		int effectiveSize = Math.min(size, MAX_PAGE_SIZE);
		Pageable pageable = PageRequest.of(
				page,
				effectiveSize,
				Sort.by(Sort.Order.asc("createdAt"), Sort.Order.asc("id")));

		Page<Claim> claimsPage = claimRepository.findByItemDeskIdAndStatus(staffDeskId, effectiveStatus, pageable);
		List<Claim> claims = claimsPage.getContent();

		Map<Long, List<ItemAnswer>> finderAnswersByItem = loadFinderAnswersByItem(claims);
		Map<Long, Map<Long, String>> claimantAnswersByClaim = loadClaimantAnswersByClaim(claims);

		Page<DeskClaimResponse> dtoPage = claimsPage.map(claim -> toDeskClaimResponse(
				claim,
				finderAnswersByItem.getOrDefault(claim.getItem().getId(), List.of()),
				claimantAnswersByClaim.getOrDefault(claim.getId(), Map.of())));
		return DeskClaimPageResponse.from(dtoPage);
	}

	private List<ClaimAnswer> validateAndPrepareAnswers(Item item, List<ClaimAnswerRequest> answerRequests) {
		boolean expectsNoAnswers = item.getCategory().isIdCard() || item.getCategory().getRiskLevel() == RiskLevel.LOW;
		if (expectsNoAnswers) {
			if (!answerRequests.isEmpty()) {
				throw new RuleViolationException("This item does not accept verification answers");
			}
			return List.of();
		}

		List<ItemAnswer> itemAnswers = itemAnswerRepository.findByItemIdWithTemplate(item.getId());
		Map<Long, ItemAnswer> questionMap = new HashMap<>();
		for (ItemAnswer itemAnswer : itemAnswers) {
			questionMap.put(itemAnswer.getId(), itemAnswer);
		}

		Map<Long, String> submitted = new LinkedHashMap<>();
		for (ClaimAnswerRequest req : answerRequests) {
			if (req == null || req.questionId() == null) {
				throw new RuleViolationException("questionId is required for every answer");
			}
			if (!questionMap.containsKey(req.questionId())) {
				throw new RuleViolationException("Unknown questionId: " + req.questionId());
			}
			if (submitted.containsKey(req.questionId())) {
				throw new RuleViolationException("Duplicate answer for questionId: " + req.questionId());
			}
			if (req.answerText() == null || req.answerText().isBlank()) {
				throw new RuleViolationException("answerText must not be blank");
			}
			String trimmed = req.answerText().trim();
			if (trimmed.length() > MAX_ANSWER_LENGTH) {
				throw new RuleViolationException("answerText must not exceed " + MAX_ANSWER_LENGTH + " characters");
			}
			submitted.put(req.questionId(), trimmed);
		}

		if (submitted.size() != questionMap.size()) {
			throw new RuleViolationException("You must answer all " + questionMap.size() + " questions for this item");
		}

		List<ClaimAnswer> result = new ArrayList<>(itemAnswers.size());
		for (ItemAnswer itemAnswer : itemAnswers) {
			result.add(new ClaimAnswer(null, itemAnswer, submitted.get(itemAnswer.getId())));
		}
		return result;
	}

	private Map<Long, List<ItemAnswer>> loadFinderAnswersByItem(List<Claim> claims) {
		if (claims.isEmpty()) {
			return Map.of();
		}
		List<Long> itemIds = claims.stream().map(c -> c.getItem().getId()).distinct().toList();
		Map<Long, List<ItemAnswer>> result = new LinkedHashMap<>();
		for (ItemAnswer answer : itemAnswerRepository.findByItemIdInWithTemplate(itemIds)) {
			result.computeIfAbsent(answer.getItem().getId(), ignored -> new ArrayList<>()).add(answer);
		}
		return result;
	}

	private Map<Long, Map<Long, String>> loadClaimantAnswersByClaim(List<Claim> claims) {
		if (claims.isEmpty()) {
			return Map.of();
		}
		List<Long> claimIds = claims.stream().map(Claim::getId).toList();
		Map<Long, Map<Long, String>> result = new LinkedHashMap<>();
		for (ClaimAnswer answer : claimAnswerRepository.findByClaimIdInWithItemAnswer(claimIds)) {
			result.computeIfAbsent(answer.getClaim().getId(), ignored -> new HashMap<>())
					.put(answer.getItemAnswer().getId(), answer.getAnswerText());
		}
		return result;
	}

	private DeskClaimResponse toDeskClaimResponse(
			Claim claim,
			List<ItemAnswer> finderAnswers,
			Map<Long, String> claimantAnswers) {
		User claimant = claim.getClaimant();
		Item item = claim.getItem();

		var claimantSummary = new DeskClaimResponse.ClaimantSummary(
				claimant.getId(),
				claimant.getFullName(),
				claimant.getRegNo(),
				claimant.getEmail());
		var itemSummary = new DeskClaimResponse.ClaimItemSummary(
				item.getId(),
				item.getReferenceCode(),
				item.getCategory().getName(),
				item.getCategory().getRiskLevel(),
				item.getPlace().getName(),
				item.getFoundDate(),
				item.getPrivateDescription());

		List<DeskClaimResponse.AnswerComparisonResponse> comparison = new ArrayList<>(finderAnswers.size());
		for (ItemAnswer finderAnswer : finderAnswers) {
			String questionText = finderAnswer.getTemplate() != null
					? finderAnswer.getTemplate().getQuestionText()
					: finderAnswer.getCustomQuestionText();
			comparison.add(new DeskClaimResponse.AnswerComparisonResponse(
					questionText,
					finderAnswer.getAnswerText(),
					claimantAnswers.get(finderAnswer.getId())));
		}

		return new DeskClaimResponse(
				claim.getId(),
				claim.getStatus(),
				claim.getCreatedAt(),
				claimantSummary,
				itemSummary,
				comparison);
	}

	private Long requireStaffDeskId(AuthUser staff) {
		if (staff.role() != Role.DESK_STAFF || staff.deskId() == null) {
			throw new ForbiddenActionException("Only assigned desk staff can perform this action");
		}
		return staff.deskId();
	}
}
