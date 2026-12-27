package com.findback.claim;

import com.findback.auth.jwt.AuthUser;
import com.findback.claim.dto.DeclineClaimRequest;
import com.findback.claim.dto.DeskClaimResponse;
import com.findback.common.audit.AuditService;
import com.findback.common.exception.ForbiddenActionException;
import com.findback.common.exception.NotFoundException;
import com.findback.common.exception.RuleViolationException;
import com.findback.common.mail.EmailService;
import com.findback.item.Item;
import com.findback.item.ItemAnswer;
import com.findback.item.ItemAnswerRepository;
import com.findback.item.ItemRepository;
import com.findback.item.ItemStatus;
import com.findback.user.Role;
import com.findback.user.User;
import com.findback.user.UserRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClaimReviewService {

	private final ClaimRepository claimRepository;
	private final ClaimAnswerRepository claimAnswerRepository;
	private final ItemRepository itemRepository;
	private final ItemAnswerRepository itemAnswerRepository;
	private final UserRepository userRepository;
	private final EmailService emailService;
	private final AuditService auditService;

	public ClaimReviewService(
			ClaimRepository claimRepository,
			ClaimAnswerRepository claimAnswerRepository,
			ItemRepository itemRepository,
			ItemAnswerRepository itemAnswerRepository,
			UserRepository userRepository,
			EmailService emailService,
			AuditService auditService) {
		this.claimRepository = claimRepository;
		this.claimAnswerRepository = claimAnswerRepository;
		this.itemRepository = itemRepository;
		this.itemAnswerRepository = itemAnswerRepository;
		this.userRepository = userRepository;
		this.emailService = emailService;
		this.auditService = auditService;
	}

	@Transactional
	public DeskClaimResponse acceptClaim(AuthUser staff, Long claimId) {
		Long staffDeskId = requireStaffDeskId(staff);

		// Lock the item row before reading the claim so two staff cannot accept different claims at once.
		Long itemId = claimRepository.findItemIdById(claimId)
				.orElseThrow(() -> new NotFoundException("Claim not found"));
		Item item = itemRepository.findByIdForUpdate(itemId)
				.orElseThrow(() -> new NotFoundException("Item not found"));
		Claim claim = claimRepository.findByIdWithDetails(claimId)
				.orElseThrow(() -> new NotFoundException("Claim not found"));

		requireSameDesk(staffDeskId, claim.getItem());
		if (claim.getClaimant().getId().equals(staff.id())) {
			throw new ForbiddenActionException("You cannot review your own claim");
		}
		claim.getStatus().assertCanTransitionTo(ClaimStatus.ACCEPTED, "Only PENDING claims can be accepted");
		item.getStatus().assertCanTransitionTo(
				ItemStatus.CLAIM_ACCEPTED,
				"Claims can only be accepted while the item is OPEN");

		Instant now = Instant.now();
		User staffUser = userRepository.getReferenceById(staff.id());
		claim.setStatus(ClaimStatus.ACCEPTED);
		claim.setDecidedBy(staffUser);
		claim.setDecidedAt(now);
		claim.setAcceptedAt(now);

		item.setStatus(ItemStatus.CLAIM_ACCEPTED);
		item.setAcceptedClaimId(claim.getId());

		List<Long> otherPendingIds = claimRepository.findOtherPendingClaimIds(item.getId(), claim.getId());
		int notSelectedCount = claimRepository.markOtherPendingClaimsNotSelected(
				item.getId(), claim.getId(), staffUser, now);

		for (Long otherClaimId : otherPendingIds) {
			Map<String, Object> notSelectedDetails = new LinkedHashMap<>();
			notSelectedDetails.put("itemId", item.getId());
			notSelectedDetails.put("acceptedClaimId", claim.getId());
			auditService.log(staff.id(), "CLAIM_NOT_SELECTED", "CLAIM", otherClaimId, notSelectedDetails);
		}

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("itemId", item.getId());
		details.put("notSelectedCount", notSelectedCount);
		auditService.log(staff.id(), "CLAIM_ACCEPTED", "CLAIM", claim.getId(), details);

		String deskName = claim.getItem().getDesk().getName();
		String body = "Hello " + claim.getClaimant().getFullName() + ",\n\n"
				+ "Your claim has been accepted. Please come to " + deskName
				+ " with your college ID card to collect the item.\n";
		emailService.sendEmail(claim.getClaimant().getEmail(), "Your claim was accepted", body);

		return buildDeskClaimResponse(claim);
	}

	@Transactional
	public DeskClaimResponse declineClaim(AuthUser staff, Long claimId, DeclineClaimRequest request) {
		Long staffDeskId = requireStaffDeskId(staff);
		String reason = request != null && request.reason() != null ? request.reason().trim() : "";
		if (reason.length() < 3 || reason.length() > 200) {
			throw new RuleViolationException("Decline reason must be between 3 and 200 characters");
		}

		Claim claim = claimRepository.findByIdWithDetails(claimId)
				.orElseThrow(() -> new NotFoundException("Claim not found"));
		requireSameDesk(staffDeskId, claim.getItem());
		if (claim.getClaimant().getId().equals(staff.id())) {
			throw new ForbiddenActionException("You cannot review your own claim");
		}
		claim.getStatus().assertCanTransitionTo(ClaimStatus.DECLINED, "Only PENDING claims can be declined");

		Instant now = Instant.now();
		User staffUser = userRepository.getReferenceById(staff.id());
		claim.setStatus(ClaimStatus.DECLINED);
		claim.setDecidedBy(staffUser);
		claim.setDecidedAt(now);
		claim.setDeclineReason(reason);

		Map<String, Object> details = new LinkedHashMap<>();
		details.put("itemId", claim.getItem().getId());
		details.put("reason", reason);
		auditService.log(staff.id(), "CLAIM_DECLINED", "CLAIM", claim.getId(), details);

		String body = "Hello " + claim.getClaimant().getFullName() + ",\n\n"
				+ "Your claim was declined.\nReason: " + reason + "\n";
		emailService.sendEmail(claim.getClaimant().getEmail(), "Your claim was declined", body);

		return buildDeskClaimResponse(claim);
	}

	private DeskClaimResponse buildDeskClaimResponse(Claim claim) {
		Item item = claim.getItem();
		User claimant = claim.getClaimant();

		List<ItemAnswer> finderAnswers = itemAnswerRepository.findByItemIdWithTemplate(item.getId());
		Map<Long, String> claimantAnswers = new HashMap<>();
		for (ClaimAnswer ca : claimAnswerRepository.findByClaimIdInWithItemAnswer(List.of(claim.getId()))) {
			claimantAnswers.put(ca.getItemAnswer().getId(), ca.getAnswerText());
		}

		List<DeskClaimResponse.AnswerComparisonResponse> comparison = new ArrayList<>(finderAnswers.size());
		for (ItemAnswer fa : finderAnswers) {
			String questionText = fa.getTemplate() != null
					? fa.getTemplate().getQuestionText()
					: fa.getCustomQuestionText();
			comparison.add(new DeskClaimResponse.AnswerComparisonResponse(
					questionText,
					fa.getAnswerText(),
					claimantAnswers.get(fa.getId())));
		}

		return new DeskClaimResponse(
				claim.getId(),
				claim.getStatus(),
				claim.getCreatedAt(),
				new DeskClaimResponse.ClaimantSummary(
						claimant.getId(),
						claimant.getFullName(),
						claimant.getRegNo(),
						claimant.getEmail()),
				new DeskClaimResponse.ClaimItemSummary(
						item.getId(),
						item.getReferenceCode(),
						item.getCategory().getName(),
						item.getCategory().getRiskLevel(),
						item.getPlace().getName(),
						item.getFoundDate(),
						item.getPrivateDescription()),
				comparison);
	}

	private Long requireStaffDeskId(AuthUser staff) {
		if (staff.role() != Role.DESK_STAFF || staff.deskId() == null) {
			throw new ForbiddenActionException("Only assigned desk staff can perform this action");
		}
		return staff.deskId();
	}

	private void requireSameDesk(Long staffDeskId, Item item) {
		if (!item.getDesk().getId().equals(staffDeskId)) {
			throw new ForbiddenActionException("You can only review claims for your own desk");
		}
	}
}
